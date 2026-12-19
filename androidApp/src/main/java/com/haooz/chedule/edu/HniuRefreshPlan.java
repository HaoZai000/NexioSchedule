package com.haooz.chedule.edu;

import com.haooz.chedule.edu.HniuTimetableParser.Entry;
import java.util.*;

/** Conservative reconciliation: the background job never deletes a managed row. */
final class HniuRefreshPlan {
    private HniuRefreshPlan() {}

    record Match(Entry incoming, int previousIndex) {}

    /** Returns empty on a possibly incomplete snapshot or an ambiguous move. */
    static Optional<List<Match>> reconcile(List<Entry> previous, List<Entry> incoming) {
        if (incoming.isEmpty() || previous.size() > incoming.size()) return Optional.empty();
        Set<Entry> seen = new HashSet<>();
        Map<Entry, Integer> exact = new HashMap<>();
        for (int i = 0; i < previous.size(); i++) {
            if (exact.put(previous.get(i), i) != null) return Optional.empty();
        }
        Set<Integer> matched = new HashSet<>();
        List<Match> result = new ArrayList<>();
        List<Entry> unmatched = new ArrayList<>();
        for (Entry next : incoming) {
            if (!seen.add(next)) return Optional.empty();
            Integer index = exact.get(next);
            if (index != null) {
                matched.add(index);
                result.add(new Match(next, index));
            } else unmatched.add(next);
        }
        // A matching label is not a course key. Never mutate a stored row.
        if (matched.size() != previous.size()) return Optional.empty();
        for (Entry next : unmatched) result.add(new Match(next, -1));
        return Optional.of(result);
    }

    static boolean accepts(String registered, String expected, List<String> ids) {
        if (expected == null || expected.isEmpty()) return false;
        if (registered == null) return ids.isEmpty();
        if (!expected.equals(registered)) return false;
        boolean managed = false;
        for (String id : ids) {
            if (id.startsWith("hniu-refresh:")) {
                if (!id.startsWith(expected + ":")) return false;
                managed = true;
            }
        }
        return ids.isEmpty() || managed;
    }

    static String newId(String prefix) {
        // Course IDs are globally unique, independent of schedule names and course data.
        return prefix + UUID.randomUUID();
    }

}
