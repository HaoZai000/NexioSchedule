#!/usr/bin/env bash
# Offline runner. See docs/hniu-academic-preview.md for the two cache paths.
set -euo pipefail
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
lib=${GRADLE_HOME:?}/lib
cp="${HNIU_TEST_CP:?}:$lib/*"
edu=androidApp/src/main/java/com/haooz/chedule/edu
tests=androidApp/src/test/java/com/haooz/chedule/edu
data=core/src/commonMain/kotlin/com/haooz/chedule/data
campus=ui-shared/src/commonMain/kotlin/com/haooz/chedule/ui/activities/campus
javac -proc:none --release 17 -cp "$HNIU_TEST_CP" -d "$out" "$edu"/Hniu*.java "$tests"/Hniu*.java

# Isolate unrelated theme translations and Course dependencies from the JVM tests.
{
    echo 'package com.haooz.chedule.data.model'
    echo 'object Course {'
    grep 'const val NOTE_MAX_LENGTH =' "$data/model/Course.kt"
    echo '}'
} > "$out/Course.kt"
cat > "$out/Labels.kt" <<'KT'
package com.haooz.chedule.i18n
object CampusStr {
    fun springSummer(year: Int) = year.toString()
    fun autumnWinter(year: Int) = year.toString()
}
object ChromeStr { fun dayTitle(vararg parts: Int) = parts.joinToString() }
KT
cat > "$out/Entry.kt" <<'KT'
package com.haooz.chedule.ui.activities.campus
import com.haooz.chedule.edu.HniuAcademicPreview as Preview
import kotlinx.datetime.LocalDate
fun main() {
    val request = Preview.Request("HNIU", "HNIU_01", Preview.Kind.EXAMS, "000001", "2026-2027-1")
    val rows = listOf(
        listOf("体育", "2026-12-13", "12:00", "13:00", "", "07"),
        listOf("数学", "2026-12-12", "09:00", "11:00", "A201", ""),
    )
    val result = Preview.parse(request, Preview.Page(Preview.Status.RESULTS, request, rows))
    val items = (result as Preview.Exams).items.mapIndexed { i, exam -> exam.previewItem(i) }
    val slots = examSchedule(items, LocalDate(2026, 12, 12), 540)
    check(slots.map { it.status } == listOf(ExamStatus.Ongoing, ExamStatus.Upcoming))
    check(slots.first().item.location == "A201")
    check(slots.last().item.location.isEmpty() && slots.last().item.exam?.seat == "07")
    println("Campus examSchedule preview PASS")
}
KT
java -cp "$lib/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -jvm-target 17 \
    -cp "$HNIU_TEST_CP:$(echo "$lib"/kotlin-stdlib-*.jar)" -d "$out" "$out"/*.kt \
    "$data"/model/{AgendaItem,AgendaRepeat,CampusTerm}.kt "$data/util/DateExt.kt" \
    "$campus/CampusSchedule.kt" "$edu"/Hniu{AcademicPreview,VisibleResults,QueryBoundary,EmptyCheck,GradeRound,ProfileCleanup}.kt "$tests"/Hniu{AcademicPreview,VisibleResults,QueryBoundary,EmptyCheck,GradeRound,ProfileCleanup}Test.kt
java -cp "$out:$cp" org.junit.runner.JUnitCore com.haooz.chedule.edu.{HniuRefreshPlanTest,HniuTimetableParserTest,HniuAcademicPreviewTest,HniuVisibleResultsTest,HniuQueryBoundaryTest,HniuEmptyCheckTest,HniuGradeRoundTest,HniuProfileCleanupTest}
java -cp "$out:$cp" com.haooz.chedule.ui.activities.campus.EntryKt

node tools/test-hniu-empty.cjs

# Optional Android API signature check, independent of the Gradle Android plugin.
if [[ -n "${ANDROID_JAR:-}" ]]; then
    java -cp "$lib/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -jvm-target 17 \
        -cp "$ANDROID_JAR:$(echo "$lib"/kotlin-stdlib-*.jar)" -d "$out/android" \
        "$edu"/HniuQuery{Boundary,Client}.kt "$edu/HniuEmptyCheck.kt" "$edu/HniuGradeRound.kt"
    if [[ -n "${WEBKIT_JAR:-}" ]]; then
        java -cp "$lib/*" org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -jvm-target 17 \
            -cp "$ANDROID_JAR:$WEBKIT_JAR:$(echo "$lib"/kotlin-stdlib-*.jar)" -d "$out/activity" \
            "$edu"/HniuQuery{Boundary,Client}.kt "$edu"/Hniu{EmptyCheck,GradeRound,GradeActivity,ProfileCleanup,ProfileRecovery}.kt
        echo "HNIU activity API compile PASS"
    fi
    echo "HNIU query client Android API compile PASS"
fi
