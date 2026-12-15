package com.haooz.chedule.edu;

import java.util.*;
import java.util.regex.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.*;

/** Parser for the HNIU_01 adapter's timetable only. See docs/hniu-auto-refresh.md. */
public final class HniuTimetableParser {
    private static final Pattern SECTIONS = Pattern.compile("\\[([^\\]]+)节\\]");
    private static final Pattern WEEK = Pattern.compile("(\\d{1,2})(?:\\s*[-－–—~～]\\s*(\\d{1,2}))?");
    private static final Pattern SEP = Pattern.compile("-{21,}");
    private HniuTimetableParser() {}

    public record Entry(String name, String teacher, String classroom, int day,
            int start, int end, List<Integer> weeks) {}

    // Provisional response contract. Never trust a search form's account field.
    public record Snapshot(String student, List<Entry> entries) {
        @Override public String toString() { return "HNIU snapshot"; }
    }

    public static Snapshot verified(String html, String term) {
        if (!html.toLowerCase(Locale.ROOT).trim().endsWith("</html>") ||
                !html.toLowerCase(Locale.ROOT).contains("</table>"))
            throw new IllegalArgumentException("Incomplete response");
        Document doc = Jsoup.parse(html);
        var tables = doc.select("#timetable");
        if (tables.size() != 1 || !tables.first().normalName().equals("table")
                || !tables.first().select("td table, td[rowspan], td[colspan]").isEmpty())
            throw new IllegalArgumentException("Unknown layout");
        var captions = doc.select("table#timetable > caption");
        if (captions.size() != 1 || !captions.first().children().isEmpty())
            throw new IllegalArgumentException("Missing identity");
        Matcher identity = Pattern.compile("学号[：:] *([0-9]{6,20}) +学期[：:] *([0-9-]+)")
                .matcher(captions.first().text());
        if (!identity.matches() || !identity.group(2).equals(term))
            throw new IllegalArgumentException("Unknown owner or term");
        return new Snapshot(identity.group(1), parseForTerm(html, term));
    }

    /** Never infer the response term from the request or from available option values. */
    public static List<Entry> parseForTerm(String html, String term) {
        Document doc = Jsoup.parse(html);
        Set<String> selected = new HashSet<>();
        for (Element field : doc.select("input[name=xnxq01id][type=hidden], input[name=xnxq01id][readonly], select[name=xnxq01id] option[selected], select#xnxq01id option[selected]")) {
            selected.add(field.attr("value").trim());
        }
        if (selected.size() != 1 || !selected.contains(term))
            throw new IllegalArgumentException("Response term not verified");
        return parse(doc);
    }

    public static List<Entry> parse(String html) {
        return parse(Jsoup.parse(html));
    }

    private static List<Entry> parse(Document doc) {
        Element table = doc.getElementById("timetable");
        if (table == null) throw new IllegalArgumentException("Missing timetable");
        List<Entry> result = new ArrayList<>();
        for (Element row : table.select("tr")) {
            List<Element> cells = new ArrayList<>();
            for (Element cell : row.children()) if (cell.normalName().equals("td")) cells.add(cell);
            if (cells.isEmpty()) {
                if (!row.select("div.kbcontent, font[title]").isEmpty())
                    throw new IllegalArgumentException("Unexpected class header");
                continue;
            }
            if (cells.size() != 7) {

                throw new IllegalArgumentException("Incomplete timetable row");
            }
            for (int i = 0; i < cells.size(); i++) {
                Element cell = cells.get(i);
                var detailsBlocks = cell.select("div.kbcontent");
                if (detailsBlocks.size() > 1) throw new IllegalArgumentException("Ambiguous class cell");
                Element details = detailsBlocks.first();
                if (details != null && !cell.text().equals(details.text()))
                    throw new IllegalArgumentException("Unparsed cell text");
                if (details == null) {
                    if (!cell.text().trim().isEmpty() || !cell.select("font[title]").isEmpty())
                        throw new IllegalArgumentException("Missing class details container");
                    continue;
                }
                if (i >= 7 && !details.text().trim().isEmpty()) throw new IllegalArgumentException("Invalid day");
                for (String block : SEP.split(details.html())) {
                    Element content = Jsoup.parseBodyFragment(block).body();
                    if (content.text().trim().isEmpty()) continue;
                    String name = "";
                    for (Node node : content.childNodes()) {
                        if (node instanceof TextNode text && !text.text().trim().isEmpty()) {
                            name = text.text().trim();
                            break;
                        }
                    }
                    if (content.select("font[title=周次(节次)]").size() != 1 ||
                            content.select("font[title=教师]").size() != 1 ||
                            content.select("font[title=教室]").size() != 1 ||
                            value(content, "教师").isEmpty() || value(content, "教室").isEmpty())
                        throw new IllegalArgumentException("Incomplete course");
                    String time = value(content, "周次(节次)");
                    Matcher sections = SECTIONS.matcher(time);
                    if (name.isEmpty() || !sections.find() || sections.end() != time.length()
                            || time.indexOf('[') != sections.start()
                            || !sections.group(1).matches("[0-9]{1,2}(?:[-－][0-9]{1,2})?")) throw new IllegalArgumentException("Unknown class format");
                    Matcher numbers = Pattern.compile("\\d+").matcher(sections.group(1));
                    int start = 99, end = 0;
                    while (numbers.find()) {
                        int n = Integer.parseInt(numbers.group());
                        if (n < end) throw new IllegalArgumentException("Reversed range");
                        start = Math.min(start, n);
                        end = Math.max(end, n);
                    }
                    if (start < 1 || end < start || end > 12) throw new IllegalArgumentException("Invalid section");
                    result.add(new Entry(name, value(content, "教师"), value(content, "教室"),
                            i + 1, start, end, weeks(time)));
                }
            }
        }
        if (result.isEmpty()) throw new IllegalArgumentException("Empty timetable");
        result.sort(Comparator.comparingInt(Entry::day).thenComparing(Entry::name)
                .thenComparing(Entry::teacher).thenComparing(Entry::classroom)
                .thenComparing(e -> e.weeks().toString()).thenComparingInt(Entry::start));
        List<Entry> merged = new ArrayList<>();
        for (Entry next : result) {
            if (!merged.isEmpty()) {
                Entry prev = merged.get(merged.size() - 1);
                if (prev.day() == next.day() && prev.name().equals(next.name())
                        && prev.teacher().equals(next.teacher()) && prev.classroom().equals(next.classroom())
                        && prev.weeks().equals(next.weeks()) && next.start() <= prev.end() + 1) {
                    merged.set(merged.size()-1, new Entry(prev.name(), prev.teacher(), prev.classroom(),
                            prev.day(), prev.start(), Math.max(prev.end(), next.end()), prev.weeks()));
                    continue;
                }
            }
            merged.add(next);
        }
        return Collections.unmodifiableList(merged);
    }

    private static String value(Element element, String title) {
        for (Element field : element.select("font[title]"))
            if (field.attr("title").equals(title)) return field.text().trim();
        return "";
    }

    private static List<Integer> weeks(String value) {
        String prefix = value.split("\\[", 2)[0].replace('（', '(').replace('）', ')').replace('，', ',');
        boolean odd = prefix.contains("单"), even = prefix.contains("双");
        if (odd && even) throw new IllegalArgumentException("Mixed week parity");
        prefix = prefix.replaceAll("[\\s()周单双]", "");
        TreeSet<Integer> results = new TreeSet<>();
        for (String part : prefix.split(",", -1)) {
            Matcher match = WEEK.matcher(part);
            if (!match.matches()) throw new IllegalArgumentException("Unknown week format");
            int first = Integer.parseInt(match.group(1));
            int last = match.group(2) == null ? first : Integer.parseInt(match.group(2));
            if (first < 1 || first > last || last > 30) throw new IllegalArgumentException("Invalid week");
            for (int n = first; n <= last; n++)
                if ((!odd || n % 2 == 1) && (!even || n % 2 == 0)) results.add(n);
        }
        if (results.isEmpty()) throw new IllegalArgumentException("No valid weeks");
        return Collections.unmodifiableList(new ArrayList<>(results));
    }
}
