package com.haooz.chedule.edu;

import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class HniuTimetableParserTest {
    private static String block(String name, String time, String place) {
        return name + "<br><font title='教师'>张老师</font><br><font title='周次(节次)'>"
                + time + "</font><br><font title='教室'>" + place + "</font>";
    }
    private static String table(String first, String second) {
        return "<table id='timetable'><tr><th>表头</th></tr><tr><td><div class='kbcontent' style='display:none'>"
                + first + "</div></td><td><div class='kbcontent' style='display:none'>"
                + second + "</div></td><td></td><td></td><td></td><td></td><td></td></tr></table>";
    }

    @Test public void mergesAdjacentPeriodsAndRemovesDuplicates() {
        String one = block("Python", "1-3(周)[01-02节]", "A101");
        String two = block("Python", "1-3(周)[03-04节]", "A101");
        var courses = HniuTimetableParser.parse(table(one + "---------------------" + one
                + "----------------------" + two, ""));
        assertEquals(1, courses.size());
        assertEquals(4, courses.get(0).end());
        assertEquals(List.of(1, 2, 3), courses.get(0).weeks());
    }

    @Test public void movedClassChangesDayAndRoom() {
        var before = HniuTimetableParser.parse(table(block("Python", "1-7(单周)[01-02节]", "A101"), "")).get(0);
        var after = HniuTimetableParser.parse(table("", block("Python", "1-7(单周)[01-02节]", "B201"))).get(0);
        assertEquals(1, before.day());
        assertEquals(2, after.day());
        assertEquals("B201", after.classroom());
        assertEquals(List.of(1, 3, 5, 7), after.weeks());
    }

    @Test public void rejectsLoginPageAndEmptyResult() {
        assertThrows(IllegalArgumentException.class, () -> HniuTimetableParser.parse("<form>请登录</form>"));
        assertThrows(IllegalArgumentException.class, () -> HniuTimetableParser.parse(table("", "")));
    }

    @Test public void refusesPartiallyMalformedTimetable() {
        assertThrows(IllegalArgumentException.class, () -> HniuTimetableParser.parse(
                table(block("Python", "1(周)[01-02节]", "A101"), block("数据库", "格式已变更", "B201"))));
    }
    @Test public void refusesShortDataRowEvenWithAnotherValidRow() {
        String good = table(block("Python", "1(周)[01-02节]", "A101"), "");
        String bad = good.replace("</table>", "<tr><td>意外截断的数据</td></tr></table>");
        assertThrows(IllegalArgumentException.class, () -> HniuTimetableParser.parse(bad));
    }

    @Test public void readsClassContainerEvenWhenCssChanges() {
        String html = table(block("Python", "1(周)[01-02节]", "A101"), "")
                .replace("style='display:none'", "hidden");
        assertEquals(1, HniuTimetableParser.parse(html).size());
    }

    @Test public void refusesMissingOrConflictingSelectedTerm() {
        String html = table(block("Python", "1(周)[01-02节]", "A101"), "");
        String requested = "2026-2027-1";
        assertThrows(IllegalArgumentException.class, () -> HniuTimetableParser.parseForTerm(html, requested));
        assertThrows(IllegalArgumentException.class, () -> HniuTimetableParser.parseForTerm(
                "<select name='xnxq01id'><option value='2026-2027-1'>请求</option>"
                + "<option selected value='2025-2026-2'>实际</option></select>" + html, requested));
        assertEquals(1, HniuTimetableParser.parseForTerm(
                "<input type='hidden' name='xnxq01id' value='2026-2027-1'>" + html, requested).size());
    }
    @Test public void requiresUnambiguousCaptionAndForm() {
        String term = "2026-2027-1";
        String caption = "<caption>学号：00123456 学期：" + term + "</caption>";
        String html = "<html><body><input type=hidden name=xnxq01id value=" + term + ">"
                + table(block("Math","1-4(周)[01-02节]","A"),"").replace("<tr><th>",caption+"<tr><th>")
                + "</body></html>";
        assertEquals("00123456", HniuTimetableParser.verified(html,term).student());
        for (String bad : List.of(html.replace(caption,""),html.replace(caption,caption+caption),
                html.replace("学期："+term,"学期：2025-2026-2"),html.replace("</html>",""),
                html.replace("<td></td>","<td>未知</td>"),html.replace("01-02","02-01"))) {
            assertThrows(IllegalArgumentException.class, () -> HniuTimetableParser.verified(bad,term));
        }
    }
}
