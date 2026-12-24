// xcode: set sdk=iOS

import ActivityKit
import NexioShared
import OSLog
import UIKit
import UserNotifications

private let reminderLog = Logger(
    subsystem: "com.haooz.iosschedule",
    category: "course-reminder"
)

/// Native side of course reminders. Kotlin (`IosCourseNotifier`) resolves the schedule and hands over ready-to-fire `Notice`s; this enum registers them with `UNUserNotificationCenter` and owns the Live Activity lifecycle.
///
/// Notification building must live in Swift: the Kotlin/Native ObjC bindings don't export the `UNCalendarNotificationTrigger` factory methods, and `ActivityKit` is a pure-Swift framework cinterop cannot reach. Same injection pattern as `NativeToast`.
enum NativeCourseNotifier {

    // The shared screen saves the in-class switch and timing without calling reschedule().
    private static var lastNotices: [IosCourseNotifier.Notice] = []
    private static var lastSettings = (false, Int32(0), Int32(0))
    private static var islandSettings: (Bool, Int32, Int32) {
        let notifier = IosCourseNotifier.shared
        return (notifier.isLiveActivityEnabled(), notifier.getInClassTimingMode(), notifier.getInClassLeadMinutes())
    }

    static func install() {
        IosCourseNotifier.shared.install(
            write: { write(notices: $0) },
            cancelAll: { cancelAll() },
            requestAuthorization: { requestAuthorization() },
            refreshAuthorization: { refreshAuthorization() },
            sendTestNotification: { sendTestNotification() }
        )
        _ = NotificationCenter.default.addObserver(
            forName: UIApplication.willResignActiveNotification, object: nil, queue: .main
        ) { _ in
            guard !lastNotices.isEmpty, lastSettings != islandSettings else { return }
            let now = Date().timeIntervalSince1970
            write(notices: lastNotices.filter { Double($0.fireEpochMillis) / 1000 > now })
        }
    }

    // MARK: - Registration

    /// Serializes cancel/write end to end so a later snapshot can't miss the previous batch's adds (stale notices surviving) and a cancel can't snapshot ahead of an in-flight write (reminders firing after being turned off).
    private static let writeQueue = DispatchQueue(
        label: "com.haooz.iosschedule.course-reminder.write"
    )

    /// Runs `body` on `writeQueue` and blocks until its completion is signalled. The completion runs on the daemon queue (not `writeQueue`), so the wait can't deadlock; the timeout only guards a completion that never arrives.
    private static func serialized(_ body: @escaping (@escaping () -> Void) -> Void) {
        writeQueue.async {
            let done = DispatchSemaphore(value: 0)
            body { done.signal() }
            if done.wait(timeout: .now() + 10) == .timedOut {
                reminderLog.error("notification batch timed out; later writes may interleave")
            }
        }
    }

    private static func write(notices: [IosCourseNotifier.Notice]) {
        let requests = notices.map { notice -> UNNotificationRequest in
            let content = UNMutableNotificationContent()
            content.title = notice.title
            content.body = notice.body
            // Carries the resolved course so a tap can start the Live Activity without round-tripping back into Kotlin.
            content.userInfo = notice.userInfo
            content.sound = .default
            // repeats = false: each notice is a one-off, not a weekday rule; holiday and swap-day differences are already resolved on the Kotlin side.
            let trigger = UNCalendarNotificationTrigger(
                dateMatching: components(from: notice.fireEpochMillis),
                repeats: false
            )
            return UNNotificationRequest(
                identifier: notice.id,
                content: content,
                trigger: trigger
            )
        }

        func register(_ requests: [UNNotificationRequest], finish: @escaping () -> Void) {
            let center = UNUserNotificationCenter.current()
            center.getPendingNotificationRequests { pending in
                let ids = pending
                    .map(\.identifier)
                    .filter { Self.hasCourseReminderPrefix($0) }
                if !ids.isEmpty {
                    center.removePendingNotificationRequests(withIdentifiers: ids)
                }
                let additions = DispatchGroup()
                for request in requests {
                    additions.enter()
                    center.add(request) { error in
                        if let error {
                            reminderLog.error(
                                "add \(request.identifier) failed: \(error, privacy: .public)"
                            )
                        }
                        additions.leave()
                    }
                }
                // Do not use writeQueue here: serialized() is waiting on it.
                additions.notify(queue: .global()) {
                    center.getPendingNotificationRequests { registered in
                        let count = registered.filter {
                            Self.hasCourseReminderPrefix($0.identifier)
                        }.count
                        reminderLog.info("registered \(count) course notices (submitted \(requests.count))")
                        finish()
                    }
                }
            }
        }

        serialized { finish in
            Task { @MainActor in
                lastNotices = notices
                lastSettings = islandSettings
                // A scheduled activity already alerts at its start. Keep the local
                // notification for every other time, including failed requests.
                let covered = await NativeCourseLiveActivity.schedule(notices)
                register(requests.filter { !covered.contains($0.identifier) }, finish: finish)
            }
        }
    }

    private static func cancelAll() {
        serialized { finish in
            let center = UNUserNotificationCenter.current()
            center.getPendingNotificationRequests { requests in
                let ids = requests
                    .map(\.identifier)
                    .filter { Self.hasCourseReminderPrefix($0) }
                if !ids.isEmpty {
                    center.removePendingNotificationRequests(withIdentifiers: ids)
                }
                Task { @MainActor in
                    lastNotices = []
                    await NativeCourseLiveActivity.cancelCourses()
                    finish()
                }
            }
        }
    }

    private static func hasCourseReminderPrefix(_ id: String) -> Bool {
        id.hasPrefix(IosCourseNotifier.shared.ID_PREFIX_PRE_CLASS) ||
            id.hasPrefix(IosCourseNotifier.shared.ID_PREFIX_NEXT_DAY)
    }

    // MARK: - Authorization

    /// Kotlin's queued authorization callbacks reach Compose state and toasts, so hop to main: UNUserNotificationCenter completions run on the daemon's XPC queue.
    private static func reportAuthorization(granted: Bool) {
        DispatchQueue.main.async {
            if !granted { cancelAll() }
            IosCourseNotifier.shared.requestAuthorizationFromSwift(granted: granted)
        }
    }

    /// Launch-time seed of Kotlin's `authorized` cache, without showing the prompt.
    /// Reports `true` only — `false` is the default, and a stale `.notDetermined` answer must not clobber a grant that landed while this query was in flight.
    private static func refreshAuthorization() {
        UNUserNotificationCenter.current().getNotificationSettings { settings in
            switch settings.authorizationStatus {
            case .authorized, .provisional, .ephemeral:
                reportAuthorization(granted: true)
            default:
                break
            }
        }
    }

    private static func requestAuthorization() {
        let center = UNUserNotificationCenter.current()
        center.getNotificationSettings { settings in
            switch settings.authorizationStatus {
            case .authorized, .provisional, .ephemeral:
                reportAuthorization(granted: true)

            case .notDetermined:
                center.requestAuthorization(options: [.alert, .sound, .badge]) {
                    granted, _ in
                    // Kotlin flushes every callback queued by ensureAuthorization with this answer, so a reschedule() that ran before the prompt lands its notices here — no second trigger needed.
                    reportAuthorization(granted: granted)
                }

            case .denied:
                // Already denied: the system will not prompt again. Report false so the settings page takes its "open System Settings" branch.
                reportAuthorization(granted: false)

            @unknown default:
                reportAuthorization(granted: false)
            }
        }
    }

    // MARK: - Tap routing

    static func handleNotificationResponse(_ response: UNNotificationResponse) {
        route(userInfo: response.notification.request.content.userInfo)
    }

    static func handlePresented(userInfo: [AnyHashable: Any]) {
        route(userInfo: userInfo)
    }

    private static func route(userInfo: [AnyHashable: Any]) {
        var strings: [String: String] = [:]
        for pair in userInfo {
            if let key = pair.key as? String, let value = pair.value as? String {
                strings[key] = value
            }
        }
        guard let action = strings[IosCourseNotifier.shared.KEY_ACTION] else { return }

        switch action {
        case IosCourseNotifier.shared.ACTION_OPEN_COURSE_LIVE:
            // Island switch off -> the host opens the app as usual, no activity.
            guard IosCourseNotifier.shared.isLiveActivityEnabled(),
                let courseId = strings[IosCourseNotifier.shared.KEY_COURSE_ID],
                let courseName = strings[IosCourseNotifier.shared.KEY_COURSE_NAME]
            else { return }

            let startMillis: Int64
            if let epoch = strings[IosCourseNotifier.shared.KEY_START_EPOCH].flatMap(Int64.init) {
                startMillis = epoch
            } else if let epoch = strings[IosCourseNotifier.shared.KEY_START_TIME].flatMap(Int64.init) {
                startMillis = epoch
            } else {
                return
            }

            let endMillis: Int64
            if let epoch = strings[IosCourseNotifier.shared.KEY_END_EPOCH].flatMap(Int64.init) {
                endMillis = epoch
            } else if let epoch = strings[IosCourseNotifier.shared.KEY_END_TIME].flatMap(Int64.init) {
                endMillis = epoch
            } else {
                endMillis = startMillis + 45 * 60 * 1000
            }

            IosCourseLiveActivity.shared.startFromCourse(
                courseId: courseId,
                courseName: courseName,
                classroom: strings[IosCourseNotifier.shared.KEY_CLASSROOM] ?? "",
                section: strings[IosCourseNotifier.shared.KEY_SECTION] ?? "",
                startEpochMillis: startMillis,
                endEpochMillis: endMillis
            )

        default:
            // ACTION_OPEN_APP: the host opens the app on its own.
            break
        }
    }

    // MARK: - Test Notification

    private static func sendTestNotification() {
        let center = UNUserNotificationCenter.current()
        let content = UNMutableNotificationContent()
        content.title = AppL10n.tr("大学英语Ⅱ｜10分钟后上课")
        content.body = AppL10n.tr("第3~4节｜博A201")
        content.sound = .default
        let now = Date().timeIntervalSince1970
        let startMillis = Int64((now + 70) * 1000)
        let endMillis = Int64((now + 190) * 1000)
        content.userInfo = [
            IosCourseNotifier.shared.KEY_ACTION: IosCourseNotifier.shared.ACTION_OPEN_COURSE_LIVE,
            IosCourseNotifier.shared.KEY_COURSE_ID: "test_live_course",
            IosCourseNotifier.shared.KEY_COURSE_NAME: AppL10n.tr("大学英语Ⅱ"),
            IosCourseNotifier.shared.KEY_CLASSROOM: AppL10n.tr("博A201"),
            IosCourseNotifier.shared.KEY_SECTION: AppL10n.tr("第3~4节"),
            IosCourseNotifier.shared.KEY_START_TIME: "08:00",
            IosCourseNotifier.shared.KEY_END_TIME: "08:45",
            IosCourseNotifier.shared.KEY_START_EPOCH: "\(startMillis)",
            IosCourseNotifier.shared.KEY_END_EPOCH: "\(endMillis)",
            IosCourseNotifier.shared.KEY_FIRE_EPOCH: "\(Int64(now * 1000))"
        ]
        let trigger = UNTimeIntervalNotificationTrigger(timeInterval: 1, repeats: false)
        let request = UNNotificationRequest(
            identifier: "nexio.test_notification",
            content: content,
            trigger: trigger
        )
        center.add(request) { error in
            if let error {
                reminderLog.error("test notification failed: \(error, privacy: .public)")
            }
        }
    }

    // MARK: - Helpers

    /// Split via the current calendar rather than handing the raw timestamp to the trigger, which drifts by an hour across DST and timezone changes.
    private static func components(from epochMillis: Int64) -> DateComponents {
        let date = Date(timeIntervalSince1970: Double(epochMillis) / 1000.0)
        return Calendar.current.dateComponents(
            [.year, .month, .day, .hour, .minute],
            from: date
        )
    }
}

/// Course Live Activity, the iOS counterpart of Android's super island.
///
/// Reserve upcoming classes while foregrounded. iOS starts them at the requested time.
enum NativeCourseLiveActivity {
    private typealias CourseActivity = Activity<NexioCourseActivityAttributes>

    @MainActor
    private static func cancel(_ activity: CourseActivity) async {
        let id = activity.id
        guard ending.insert(id).inserted else { return }
        dismissalTimers.removeValue(forKey: id)?.cancel()
        if current?.id == id { current = nil }
        // Keep the execution assertion until ActivityKit receives the end request.
        beginBackgroundTask(for: id)
        await activity.end(nil, dismissalPolicy: .immediate)
        endBackgroundTask(for: id)
        ending.remove(id)
    }

    @MainActor
    static func cancelCourses() async {
        for activity in CourseActivity.activities where activity.attributes.courseId != "test_live_course" {
            await cancel(activity)
        }
    }

    // In "before end" mode keep the ordinary pre-class notification and
    // reserve the island for the selected final minutes.
    private static func islandStart(fire: Double, start: Double, end: Double, lead: Int?) -> Double {
        guard let lead else { return fire }
        return max(start, end - Double(lead) * 60)
    }

    @MainActor
    static func schedule(_ notices: [IosCourseNotifier.Notice]) async -> Set<String> {
        let notifier = IosCourseNotifier.shared
        let repo = CoreCourseRepository.companion.getInstance()
        guard notifier.isLiveActivityEnabled(), repo.getPreClassReminder(),
              ActivityAuthorizationInfo().areActivitiesEnabled else {
            await cancelCourses()
            return []
        }
        let now = Date().timeIntervalSince1970
        let lead = notifier.getInClassTimingMode() == 1 ? Int(notifier.getInClassLeadMinutes()) : nil
        let preClassLead = Double(repo.getPreClassReminderMinutes()) * 60
        let left = Int(IosCourseLiveActivity.shared.getLeftMode())
        let right = Int(IosCourseLiveActivity.shared.getRightMode())
        let inClassRight = Int(IosCourseLiveActivity.shared.getInClassRightMode())
        var covered = Set<String>()
        struct Plan {
            let notice: IosCourseNotifier.Notice
            let trigger: Double
            let attributes: NexioCourseActivityAttributes
            let content: ActivityContent<NexioCourseActivityAttributes.ContentState>
            var sameTime: Bool { trigger == Double(notice.fireEpochMillis) / 1000 }
        }
        var plans = [Plan]()
        for notice in notices {
            let info = notice.userInfo
            guard info[notifier.KEY_ACTION] == notifier.ACTION_OPEN_COURSE_LIVE,
                  let id = info[notifier.KEY_COURSE_ID], let name = info[notifier.KEY_COURSE_NAME],
                  let startMillis = info[notifier.KEY_START_EPOCH].flatMap(Int64.init),
                  let endMillis = info[notifier.KEY_END_EPOCH].flatMap(Int64.init),
                  endMillis > startMillis else { continue }
            let start = Double(startMillis) / 1000
            let end = Double(endMillis) / 1000
            let fire = Double(notice.fireEpochMillis) / 1000
            let trigger = islandStart(fire: fire, start: start, end: end, lead: lead)
            guard trigger > now, trigger < end else { continue }
            let attributes = NexioCourseActivityAttributes(courseId: id, courseName: name, startEpochSeconds: start)
            let state = NexioCourseActivityAttributes.ContentState(
                endEpochSeconds: end, classroom: info[notifier.KEY_CLASSROOM] ?? "",
                section: info[notifier.KEY_SECTION] ?? "", isInClass: trigger >= start,
                leftMode: left, rightMode: right, inClassRightMode: inClassRight
            )
            // Prefer the latest class if the app was suspended at the previous bell.
            let content = ActivityContent(
                state: state, staleDate: Date(timeIntervalSince1970: state.isInClass ? end : start),
                relevanceScore: trigger
            )
            plans.append(Plan(notice: notice, trigger: trigger, attributes: attributes, content: content))
        }

        for activity in CourseActivity.activities where activity.attributes.courseId != "test_live_course" {
            let attributes = activity.attributes
            let end = activity.content.state.endEpochSeconds
            if end <= now {
                await cancel(activity)
                continue
            }
            if let index = plans.firstIndex(where: {
                $0.attributes.courseId == attributes.courseId &&
                $0.attributes.startEpochSeconds == attributes.startEpochSeconds &&
                $0.attributes.courseName == attributes.courseName &&
                $0.content.state == activity.content.state &&
                $0.trigger == activity.content.relevanceScore
            }) {
                let plan = plans.remove(at: index)
                if plan.sameTime { covered.insert(plan.notice.id) }
            } else if activity.activityState == .pending {
                // Kotlin omits elapsed pre-class notices, even when the island starts later.
                let waitingForEnd = lead != nil && activity.content.state.isInClass &&
                    attributes.startEpochSeconds - preClassLead <= now
                if !waitingForEnd {
                    await cancel(activity)
                    continue
                }
            }
            await scheduleAutoDismiss(for: activity)
        }

        for plan in plans.sorted(by: { $0.trigger < $1.trigger }) {
            let title = plan.sameTime ? plan.notice.title : plan.attributes.courseName
            let body = plan.sameTime ? plan.notice.body : AppL10n.tr("距离下课")
            do {
                let activity = try CourseActivity.request(
                    attributes: plan.attributes, content: plan.content, style: .standard,
                    alertConfiguration: AlertConfiguration(title: "\(title)", body: "\(body)", sound: .default),
                    start: Date(timeIntervalSince1970: plan.trigger)
                )
                await scheduleAutoDismiss(for: activity)
                if plan.sameTime { covered.insert(plan.notice.id) }
            } catch {
                reminderLog.warning("Course activity scheduling failed: \(error, privacy: .public)")
                // The system counts pending activities toward its quota.
                break
            }
        }
        return covered
    }

    /// Only the immediate (tap or test) activity is owned by this path.
    private static var current: Activity<NexioCourseActivityAttributes>?

    private static var dismissalTimers: [String: DispatchWorkItem] = [:]
    private static var ending = Set<String>()
    private static var backgroundTasks: [String: UIBackgroundTaskIdentifier] = [:]

    private static func beginBackgroundTask(for id: String) {
        guard backgroundTasks[id] == nil else { return }
        let task = UIApplication.shared.beginBackgroundTask(withName: "NexioLiveActivityAutoDismiss") {
            endBackgroundTask(for: id)
        }
        if task != .invalid { backgroundTasks[id] = task }
    }

    private static func endBackgroundTask(for id: String) {
        if let task = backgroundTasks.removeValue(forKey: id) {
            UIApplication.shared.endBackgroundTask(task)
        }
    }

    // Wall-clock deadlines survive device sleep, but cannot wake a suspended app.
    // Recheck the actual bell time on each callback and on returning to the foreground.
    @MainActor
    private static func scheduleAutoDismiss(for activity: CourseActivity) async {
        let id = activity.id
        guard !ending.contains(id) else { return }
        dismissalTimers.removeValue(forKey: id)?.cancel()
        guard activity.activityState != .ended, activity.activityState != .dismissed else {
            endBackgroundTask(for: id)
            if current?.id == id { current = nil }
            return
        }
        let now = Date().timeIntervalSince1970
        let start = activity.attributes.startEpochSeconds
        var state = activity.content.state
        let end = state.endEpochSeconds
        guard now < end else {
            await cancel(activity)
            return
        }

        let nextBell = !state.isInClass && now < start ? min(start, end) : end
        let item = DispatchWorkItem {
            dismissalTimers[id] = nil
            Task { @MainActor in
                guard !ending.contains(id) else { return }
                guard let live = CourseActivity.activities.first(where: { $0.id == id }) else {
                    endBackgroundTask(for: id)
                    if current?.id == id { current = nil }
                    return
                }
                await scheduleAutoDismiss(for: live)
            }
        }
        dismissalTimers[id] = item
        DispatchQueue.main.asyncAfter(wallDeadline: .now() + (nextBell - now), execute: item)

        // The pre-class stale date signals the opening bell. Give the in-class
        // presentation its own stale date so it can retire the timer at the final bell.
        if !state.isInClass, now >= start, activity.activityState != .pending {
            state.isInClass = true
            await activity.update(ActivityContent(
                state: state, staleDate: Date(timeIntervalSince1970: end),
                relevanceScore: activity.content.relevanceScore
            ))
        }
    }

    static func install() {
        _ = NotificationCenter.default.addObserver(
            forName: UIApplication.didBecomeActiveNotification, object: nil, queue: .main
        ) { _ in
            // Independent of notification authorization and the rolling schedule.
            Task { @MainActor in
                for activity in CourseActivity.activities {
                    await scheduleAutoDismiss(for: activity)
                }
            }
        }
        _ = NotificationCenter.default.addObserver(
            forName: UIApplication.willResignActiveNotification, object: nil, queue: .main
        ) { _ in
            // Only request brief extra runtime when leaving just before a bell.
            let now = Date().timeIntervalSince1970
            for activity in CourseActivity.activities {
                let remaining = activity.content.state.endEpochSeconds - now
                if remaining > 0 && remaining <= 30 { beginBackgroundTask(for: activity.id) }
            }
        }
        IosCourseLiveActivity.shared.install(
            startOrUpdate: { courseId, courseName, classroom, section, start, end, leftMode, rightMode, inClassRightMode in
                startOrUpdate(
                    courseId: courseId as String,
                    courseName: courseName as String,
                    classroom: classroom as String,
                    section: section as String,
                    startEpochMillis: start.int64Value,
                    endEpochMillis: end.int64Value,
                    leftMode: Int(leftMode.int32Value),
                    rightMode: Int(rightMode.int32Value),
                    inClassRightMode: Int(inClassRightMode.int32Value)
                )
            },
            end: { endCurrent() }
        )
    }

    private static func startOrUpdate(
        courseId: String,
        courseName: String,
        classroom: String,
        section: String,
        startEpochMillis: Int64,
        endEpochMillis: Int64,
        leftMode: Int = 0,
        rightMode: Int = 2,
        inClassRightMode: Int = 1
    ) {
        // ActivityKit calls must be on the main thread.
        DispatchQueue.main.async {
            let startSeconds = Double(startEpochMillis) / 1000.0
            let endSeconds = Double(endEpochMillis) / 1000.0
            let now = Date().timeIntervalSince1970

            let targetSeconds = (now < startSeconds) ? startSeconds : endSeconds

            guard endSeconds > now else { return }
            // A tap or foreground delivery must not duplicate a scheduled occurrence.
            if CourseActivity.activities.contains(where: {
                $0.id != current?.id && $0.attributes.courseId == courseId &&
                $0.attributes.startEpochSeconds == startSeconds
            }) { return }

            let attributes = NexioCourseActivityAttributes(
                courseId: courseId,
                courseName: courseName,
                startEpochSeconds: startSeconds
            )
            let state = NexioCourseActivityAttributes.ContentState(
                endEpochSeconds: endSeconds,
                classroom: classroom,
                section: section,
                isInClass: now >= startSeconds,
                leftMode: leftMode,
                rightMode: rightMode,
                inClassRightMode: inClassRightMode
            )

            if let current, current.attributes.courseId == courseId,
               current.attributes.startEpochSeconds == startSeconds {
                // Same course: update in place. Restarting replays the entry animation.
                Task {
                    await current.update(
                        ActivityContent(
                            state: state,
                            staleDate: Date(timeIntervalSince1970: targetSeconds)
                        )
                    )
                    await scheduleAutoDismiss(for: current)
                }
                return
            }

            if current != nil {
                Task {
                    await endCurrentAndClear()
                    await startActivity(
                        attributes: attributes,
                        state: state,
                        targetSeconds: targetSeconds
                    )
                }
            } else {
                Task {
                    await startActivity(
                        attributes: attributes,
                        state: state,
                        targetSeconds: targetSeconds
                    )
                }
            }
        }
    }

    @MainActor
    private static func startActivity(
        attributes: NexioCourseActivityAttributes,
        state: NexioCourseActivityAttributes.ContentState,
        targetSeconds: Double
    ) async {
        do {
            current = try Activity.request(
                attributes: attributes,
                content: ActivityContent(
                    state: state,
                    staleDate: Date(timeIntervalSince1970: targetSeconds)
                ),
                pushType: nil
            )
            if let current {
                await scheduleAutoDismiss(for: current)
            }
        } catch {
            reminderLog.warning("request failed: \(error, privacy: .public)")
        }
    }

    private static func endCurrent() {
        Task { @MainActor in await endCurrentAndClear() }
    }

    @MainActor
    private static func endCurrentAndClear() async {
        if let current { await cancel(current) }
    }
}
