// xcode: set sdk=iOS

import ActivityKit
import SwiftUI
import WidgetKit

@main
struct NexioCourseWidgetBundle: WidgetBundle {
    var body: some Widget {
        NexioTodayCourseWidget()
        NexioLockScreenCourseWidget()
        NexioCourseLiveActivityWidget()
    }
}

// MARK: - Nexio App Icon (Vector gradient card)

struct NexioAppIconView: View {
    var size: CGFloat = 34

    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: size * 0.24, style: .continuous)
                .fill(Color.white)

            ZStack {
                RoundedRectangle(cornerRadius: size * 0.16, style: .continuous)
                    .strokeBorder(
                        LinearGradient(
                            colors: [
                                Color(red: 1.0, green: 0.45, blue: 0.13),
                                Color(red: 0.91, green: 0.44, blue: 0.74),
                                Color(red: 0.37, green: 0.43, blue: 0.93)
                            ],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        ),
                        lineWidth: size * 0.08
                    )

                VStack(alignment: .leading, spacing: size * 0.06) {
                    RoundedRectangle(cornerRadius: 1)
                        .fill(
                            LinearGradient(
                                colors: [
                                    Color(red: 1.0, green: 0.45, blue: 0.13),
                                    Color(red: 0.91, green: 0.44, blue: 0.74)
                                ],
                                startPoint: .leading,
                                endPoint: .trailing
                            )
                        )
                        .frame(width: size * 0.40, height: size * 0.07)

                    RoundedRectangle(cornerRadius: 1)
                        .fill(Color(red: 0.37, green: 0.43, blue: 0.93))
                        .frame(width: size * 0.26, height: size * 0.07)
                }
            }
            .frame(width: size * 0.68, height: size * 0.56)
        }
        .frame(width: size, height: size)
    }
}

// MARK: - Live Activity Widget

struct NexioCourseLiveActivityWidget: Widget {
    var body: some WidgetConfiguration {
        ActivityConfiguration(for: NexioCourseActivityAttributes.self) { context in
            lockScreenView(context: context)
        } dynamicIsland: { context in
            DynamicIsland {
                DynamicIslandExpandedRegion(.leading) {
                    expandedLeadingView(context: context)
                }
                DynamicIslandExpandedRegion(.trailing) {
                    expandedTrailingView(context: context)
                }
                DynamicIslandExpandedRegion(.bottom) {
                    expandedBottomView(context: context)
                }
            } compactLeading: {
                compactLeadingView(context: context)
            } compactTrailing: {
                compactTrailingView(context: context)
            } minimal: {
                minimalView(context: context)
            }
        }
    }

    // MARK: - Lock screen / StandBy (Super Island Style)

    private func lockScreenView(
        context: ActivityViewContext<NexioCourseActivityAttributes>
    ) -> some View {
        VStack(spacing: 12) {
            // Top section: Course name & subtitle | App icon
            HStack(alignment: .top) {
                VStack(alignment: .leading, spacing: 3) {
                    Text(context.attributes.courseName)
                        .font(.system(size: 20, weight: .bold))
                        .foregroundStyle(.white)
                        .lineLimit(1)

                    HStack(spacing: 6) {
                        if !context.state.section.isEmpty {
                            Text(context.state.section)
                        }
                        if !context.state.section.isEmpty && !context.state.classroom.isEmpty {
                            Text("|")
                                .foregroundStyle(Color.secondary.opacity(0.6))
                        }
                        if !context.state.classroom.isEmpty {
                            Text(context.state.classroom)
                        }
                    }
                    .font(.system(size: 14))
                    .foregroundStyle(.secondary)
                }

                Spacer(minLength: 8)

                NexioAppIconView(size: 34)
            }

            // Divider
            Rectangle()
                .fill(Color.white.opacity(0.12))
                .frame(height: 0.5)

            // Bottom section: Countdown | Location
            HStack(alignment: .bottom) {
                VStack(alignment: .leading, spacing: 2) {
                    let display = countdownDisplay(context)
                    if let label = display.label {
                        Text(label)
                            .font(.system(size: 13))
                            .foregroundStyle(.secondary)
                    }

                    display.value
                        .font(.system(size: 22, weight: .bold, design: .rounded))
                        .monospacedDigit()
                        .contentTransition(.numericText(countsDown: true))
                        .multilineTextAlignment(.leading)
                        .foregroundStyle(.white)
                }
                .frame(minWidth: 84, alignment: .leading)

                Spacer(minLength: 16)

                VStack(alignment: .leading, spacing: 2) {
                    Text(AppL10n.tr("地点"))
                        .font(.system(size: 13))
                        .foregroundStyle(.secondary)

                    Text(context.state.classroom.isEmpty ? AppL10n.tr("未指定") : context.state.classroom)
                        .font(.system(size: 20, weight: .bold))
                        .foregroundStyle(.white)
                        .lineLimit(1)
                }

                Spacer()
            }
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 14)
        .activityBackgroundTint(Color(red: 0.08, green: 0.08, blue: 0.09))
    }

    // MARK: - Compact Dynamic Island

    @ViewBuilder
    private func compactLeadingView(
        context: ActivityViewContext<NexioCourseActivityAttributes>
    ) -> some View {
        let mode = context.state.leftMode
        slotView(mode: mode == 2 && showsEndTime(context) ? 0 : mode, isLeading: true, context: context)
    }

    @ViewBuilder
    private func compactTrailingView(
        context: ActivityViewContext<NexioCourseActivityAttributes>
    ) -> some View {
        if hasEnded(context) {
            Text(AppL10n.tr("已下课")).font(.system(size: 12, weight: .semibold))
        } else if showsEndTime(context) {
            Text(endTimeSummary(context))
                .font(.system(size: 12, weight: .semibold))
                .monospacedDigit()
                .lineLimit(1)
                .minimumScaleFactor(0.8)
        } else if isInClass(context) && context.state.inClassRightMode == 0 {
            HStack(spacing: 3) {
                Circle()
                    .fill(Color.green)
                    .frame(width: 6, height: 6)
                Text(AppL10n.tr("上课中"))
                    .font(.system(size: 12, weight: .semibold))
                    .foregroundStyle(.green)
            }
            .fixedSize(horizontal: true, vertical: false)
        } else {
            slotView(mode: isInClass(context) ? 2 : context.state.rightMode, isLeading: false, context: context)
        }
    }

    /// Slot text without icons to maximize horizontal space in compact pills.
    @ViewBuilder
    private func slotView(
        mode: Int,
        isLeading: Bool,
        context: ActivityViewContext<NexioCourseActivityAttributes>
    ) -> some View {
        switch mode {
        case 1:
            // Classroom location
            let room = context.state.classroom.isEmpty
                ? context.attributes.courseName
                : context.state.classroom
            Text(room)
                .font(.system(size: 13, weight: .semibold))
                .lineLimit(1)
                .fixedSize(horizontal: true, vertical: false)
        case 2:
            // Timer text requires an explicit width.
            Text(
                timerInterval: countdownRange(context: context),
                countsDown: true
            )
            .monospacedDigit()
            .contentTransition(.numericText(countsDown: true))
            .font(.system(size: 13, weight: .semibold))
            .foregroundStyle(isInClass(context) ? Color.green : Color.orange)
            .multilineTextAlignment(isLeading ? .leading : .trailing)
            .frame(
                width: timerWidth(context: context, compact: true),
                alignment: isLeading ? .leading : .trailing
            )
        default:
            // Course Name
            Text(context.attributes.courseName)
                .font(.system(size: 13, weight: .semibold))
                .lineLimit(1)
                .fixedSize(horizontal: true, vertical: false)
        }
    }

    // MARK: - Minimal Dynamic Island (Circular Countdown)

    @ViewBuilder
    private func minimalView(
        context: ActivityViewContext<NexioCourseActivityAttributes>
    ) -> some View {
        if hasEnded(context) {
            Image(systemName: "checkmark.circle")
        } else if showsEndTime(context) {
            Image(systemName: "clock")
                .accessibilityLabel(Text(endTimeSummary(context)))
        } else {
            ProgressView(
                timerInterval: countdownRange(context: context),
                countsDown: true
            )
            .progressViewStyle(.circular)
            .tint(isInClass(context) ? Color.green : Color.orange)
        }
    }

    // MARK: - Expanded Dynamic Island (Super Island Optimized)

    private func expandedLeadingView(
        context: ActivityViewContext<NexioCourseActivityAttributes>
    ) -> some View {
        NexioAppIconView(size: 30)
            .padding(.leading, 2)
    }

    private func expandedTrailingView(
        context: ActivityViewContext<NexioCourseActivityAttributes>
    ) -> some View {
        VStack(alignment: .trailing, spacing: 2) {
            let display = countdownDisplay(context)
            display.value
                .font(.system(size: 20, weight: .bold, design: .rounded))
                .monospacedDigit()
                .contentTransition(.numericText(countsDown: true))
                .multilineTextAlignment(.trailing)
                .frame(width: showsEndTime(context) ? nil : timerWidth(context: context, compact: false), alignment: .trailing)
                .foregroundStyle(.white)

            if let label = display.label {
                Text(label)
                    .font(.system(size: 11, weight: .medium))
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.trailing)
                    .frame(maxWidth: .infinity, alignment: .trailing)
            }
        }
        .frame(maxWidth: .infinity, alignment: .trailing)
        .padding(.trailing, 4)
    }

    /// Full-width area beneath the hardware camera cutout styled like Super Island.
    private func expandedBottomView(
        context: ActivityViewContext<NexioCourseActivityAttributes>
    ) -> some View {
        VStack(alignment: .leading, spacing: 5) {
            Text(context.attributes.courseName)
                .font(.system(size: 18, weight: .bold))
                .foregroundStyle(.white)
                .lineLimit(1)

            HStack(spacing: 6) {
                if !context.state.section.isEmpty {
                    Text(context.state.section)
                }
                if !context.state.section.isEmpty && !context.state.classroom.isEmpty {
                    Text("|")
                        .foregroundStyle(Color.secondary.opacity(0.6))
                }
                if !context.state.classroom.isEmpty {
                    Text(context.state.classroom)
                }
            }
            .font(.system(size: 13))
            .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, 2)
        .padding(.top, 2)
    }

    // MARK: - Helpers

    // Pre-class activities become stale at the opening bell. ActivityKit can
    // refresh this view then even if the host app is suspended.
    private func isInClass(_ context: ActivityViewContext<NexioCourseActivityAttributes>) -> Bool {
        context.state.isInClass || context.isStale ||
            Date().timeIntervalSince1970 >= context.attributes.startEpochSeconds
    }

    // WidgetKit can prepare the stale presentation before the bell. Its meaning
    // depends on whether the host last sent a pre-class or an in-class countdown.
    private func hasEnded(_ context: ActivityViewContext<NexioCourseActivityAttributes>) -> Bool {
        let end = context.state.endEpochSeconds
        return Date().timeIntervalSince1970 >= end ||
            (context.isStale && (context.state.isInClass || context.attributes.startEpochSeconds >= end))
    }

    // A stale pre-class snapshot has no second refresh scheduled for the final bell.
    // Resume the countdown when the app supplies an in-class state with its own stale date.
    private func showsEndTime(_ context: ActivityViewContext<NexioCourseActivityAttributes>) -> Bool {
        hasEnded(context) || (!context.state.isInClass && isInClass(context))
    }

    private func endTimeSummary(_ context: ActivityViewContext<NexioCourseActivityAttributes>) -> String {
        let end = Date(timeIntervalSince1970: context.state.endEpochSeconds)
        let time = end.formatted(date: .omitted, time: .shortened)
        return AppL10n.tr("%s下课").replacingOccurrences(of: "%s", with: time)
    }

    private func countdownDisplay(
        _ context: ActivityViewContext<NexioCourseActivityAttributes>
    ) -> (label: String?, value: Text) {
        if hasEnded(context) {
            return (nil, Text(AppL10n.tr("已下课")))
        }
        if showsEndTime(context) {
            let end = Date(timeIntervalSince1970: context.state.endEpochSeconds)
            return (AppL10n.tr("结束"), Text(end, style: .time))
        }
        let label = isInClass(context) ? AppL10n.tr("距离下课") : AppL10n.tr("即将上课")
        return (label, Text(timerInterval: countdownRange(context: context), countsDown: true))
    }

    private func timerWidth(
        context: ActivityViewContext<NexioCourseActivityAttributes>,
        compact: Bool
    ) -> CGFloat {
        let target = isInClass(context)
            ? context.state.endEpochSeconds
            : context.attributes.startEpochSeconds
        let includesHours = target - Date().timeIntervalSince1970 >= 3600
        return compact ? (includesHours ? 62 : 42) : (includesHours ? 96 : 68)
    }

    private func countdownRange(
        context: ActivityViewContext<NexioCourseActivityAttributes>
    ) -> ClosedRange<Date> {
        let now = Date()
        let start = Date(timeIntervalSince1970: context.attributes.startEpochSeconds)
        let end = Date(timeIntervalSince1970: context.state.endEpochSeconds)
        if !isInClass(context) && start > now {
            return now...start
        } else {
            return min(start, end)...end
        }
    }
}
