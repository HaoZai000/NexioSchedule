package com.haooz.chedule.edu;

import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class HniuRefreshPlanTest {
    private static HniuTimetableParser.Entry e(String name, String room, int day) {
        return new HniuTimetableParser.Entry(name, "张老师", room, day, 1, 2, List.of(1, 2, 3));
    }

    @Test public void independentImportsReceiveDifferentGlobalIds() {
        String prefix = "hniu-refresh:2026-2027-1:";
        String a = HniuRefreshPlan.newId(prefix);
        String b = HniuRefreshPlan.newId(prefix);
        assertTrue(a.startsWith(prefix));
        assertTrue(b.startsWith(prefix));
        assertNotEquals(a, b);
    }

    @Test public void refusesGuessedMove() {
        assertTrue(HniuRefreshPlan.reconcile(List.of(e("Python","A",1)),
                List.of(e("Python","B",4), e("Git","C",2))).isEmpty());
    }

    @Test public void shrinkingWeeksCannotHideBehindAnAddition() {
        var old = new HniuTimetableParser.Entry("Math","Z","A",1,1,2,List.of(1,2,3,4));
        var cut = new HniuTimetableParser.Entry("Math","Z","A",1,1,2,List.of(1));
        assertTrue(HniuRefreshPlan.reconcile(List.of(old),List.of(cut)).isEmpty());
        assertTrue(HniuRefreshPlan.reconcile(List.of(old),List.of(cut,e("Git","C",2))).isEmpty());
    }

    @Test public void rejectsDisjointWeeks() {
        var old = new HniuTimetableParser.Entry("Math","Z","A",1,1,2,List.of(1,2,3,4));
        var other = new HniuTimetableParser.Entry("Math","Z","B",5,7,8,List.of(12,13));
        assertTrue(HniuRefreshPlan.reconcile(List.of(old),List.of(other)).isEmpty());
    }

    @Test public void exactReplayAndNewCourse() {
        var a = e("Math","A",1);
        var b = e("Git","C",2);
        var plan = HniuRefreshPlan.reconcile(List.of(a),List.of(a,b)).orElseThrow();
        assertEquals(0,plan.get(0).previousIndex());
        assertEquals(-1,plan.get(1).previousIndex());
        assertFalse(HniuRefreshPlan.reconcile(List.of(a,b),List.of(b,a)).orElseThrow()
                .stream().anyMatch(m -> m.previousIndex() < 0));
    }

    @Test public void bindingSurvivesPauseAndRejectsDifferentOwnerOrTerm() {
        String a = "hniu-refresh:2026-2027-1:v3:A";
        var ids = List.of(a+":uuid", "manual");
        assertTrue(HniuRefreshPlan.accepts(null,a,List.of()));
        assertTrue(HniuRefreshPlan.accepts(a,a,ids));
        assertFalse(HniuRefreshPlan.accepts(a,a+"B",ids));
        assertFalse(HniuRefreshPlan.accepts(a,a.replace("-1:", "-2:"),ids));
        assertFalse(HniuRefreshPlan.accepts(null,a,ids));
        assertFalse(HniuRefreshPlan.accepts(a,a,List.of("hniu-refresh:2026-2027-1:legacy")));
        assertFalse(HniuRefreshPlan.accepts(a,a,List.of("manual")));
    }

    @Test public void missingCourseRefusesSnapshotEvenWhenAnotherCourseWasAdded() {
        var prev = List.of(e("Python", "A101", 1), e("Git", "C303", 2));
        assertTrue(HniuRefreshPlan.reconcile(prev, List.of(prev.get(0))).isEmpty());
        assertTrue(HniuRefreshPlan.reconcile(prev, List.of(prev.get(0), e("数据库", "B202", 4))).isEmpty());
    }

    @Test public void ambiguousMovesDoNotOverwriteAnything() {
        var prev = List.of(e("Python", "A101", 1), e("Python", "C303", 2));
        var next = List.of(prev.get(0), e("Python", "B202", 4));
        assertTrue(HniuRefreshPlan.reconcile(prev, next).isEmpty());
    }
}
