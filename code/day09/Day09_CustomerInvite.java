import java.util.*;
import java.util.regex.Pattern;

/** 3.3 Invite customers within 100 km of the Dublin office (a classic take-home exercise, done live). */
public class Day09_CustomerInvite {

    // >>> invite-model
    record Customer(long userId, String name, double latitude, double longitude) {}

    record GeoPoint(double latitude, double longitude) {}

    /** Result: invited customers sorted by user id, plus one message per skipped input line. */
    record InviteReport(List<Customer> invited, List<String> errors) {}

    static final GeoPoint DUBLIN_OFFICE = new GeoPoint(53.339428, -6.257664);
    static final double EARTH_RADIUS_KM = 6371.0;
    // <<< invite-model

    // >>> invite-parser
    /** Thrown for any line that is not a flat JSON object; carries the character offset. */
    static final class MalformedLineException extends RuntimeException {
        MalformedLineException(String message, int position) { super(message + " at offset " + position); }
    }

    /**
     * Minimal parser for ONE flat JSON object per line: {"k": "v", "n": 12, "b": true, "z": null}.
     * No nesting (not needed for this input); values are returned as raw strings (null for JSON null)
     * so the caller decides how to type them. Strict: rejects trailing commas, duplicate keys, garbage.
     */
    static final class FlatJsonParser {
        private final String s;
        private int i;

        private FlatJsonParser(String s) { this.s = s; }

        static Map<String, String> parse(String line) {
            if (line == null) throw new MalformedLineException("null line", 0);
            return new FlatJsonParser(line).object();
        }

        private Map<String, String> object() {
            Map<String, String> fields = new LinkedHashMap<>();
            skipWhitespace();
            expect('{');
            skipWhitespace();
            if (peek() == '}') {
                i++;
            } else {
                while (true) {
                    skipWhitespace();
                    String key = string();
                    skipWhitespace();
                    expect(':');
                    skipWhitespace();
                    String value = value();
                    if (fields.containsKey(key)) throw error("duplicate key \"" + key + "\"");
                    fields.put(key, value);
                    skipWhitespace();
                    char c = next();
                    if (c == '}') break;
                    if (c != ',') throw error("expected ',' or '}' but found '" + c + "'");
                }
            }
            skipWhitespace();
            if (i != s.length()) throw error("trailing characters");
            return fields;
        }

        private String value() {
            char c = peek();
            if (c == '"') return string();
            if (c == '-' || Character.isDigit(c)) return number();
            for (String literal : new String[] {"true", "false", "null"}) {
                if (s.startsWith(literal, i)) {
                    i += literal.length();
                    return literal.equals("null") ? null : literal;
                }
            }
            throw error("unexpected value start '" + c + "'");
        }

        private String number() {                          // JSON grammar: -?(0|[1-9]\d*)(\.\d+)?([eE][+-]?\d+)?
            int start = i;
            if (peek() == '-') i++;
            if (peek() == '0') i++;
            else if (Character.isDigit(peek())) while (Character.isDigit(peek())) i++;
            else throw error("digit expected");
            if (peek() == '.') {
                i++;
                if (!Character.isDigit(peek())) throw error("digit expected after '.'");
                while (Character.isDigit(peek())) i++;
            }
            if (peek() == 'e' || peek() == 'E') {
                i++;
                if (peek() == '+' || peek() == '-') i++;
                if (!Character.isDigit(peek())) throw error("digit expected in exponent");
                while (Character.isDigit(peek())) i++;
            }
            return s.substring(start, i);
        }

        private String string() {
            expect('"');
            StringBuilder sb = new StringBuilder();
            while (true) {
                char c = next();
                if (c == '"') return sb.toString();
                if (c < 0x20) throw error("control character in string");
                if (c != '\\') { sb.append(c); continue; }
                char e = next();
                switch (e) {
                    case '"', '\\', '/' -> sb.append(e);
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    case 'u' -> {
                        if (i + 4 > s.length()) throw error("truncated \\u escape");
                        try {
                            sb.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                        } catch (NumberFormatException ex) {
                            throw error("bad \\u escape");
                        }
                        i += 4;
                    }
                    default -> throw error("bad escape \\" + e);
                }
            }
        }

        private void skipWhitespace() {
            while (i < s.length() && (s.charAt(i) == ' ' || s.charAt(i) == '\t'
                    || s.charAt(i) == '\r' || s.charAt(i) == '\n')) i++;
        }

        private char peek() { return i < s.length() ? s.charAt(i) : '\0'; }

        private char next() {
            if (i >= s.length()) throw error("unexpected end of line");
            return s.charAt(i++);
        }

        private void expect(char c) {
            if (peek() != c) throw error("expected '" + c + "'");
            i++;
        }

        private MalformedLineException error(String msg) { return new MalformedLineException(msg, i); }
    }
    // <<< invite-parser

    // >>> invite-core
    // Double.parseDouble would also accept "NaN", "Infinity", "0x1p3", "1d" - validate the shape first.
    private static final Pattern DECIMAL = Pattern.compile("-?\\d+(\\.\\d+)?([eE][+-]?\\d+)?");
    private static final Pattern INTEGER = Pattern.compile("-?\\d{1,18}");

    /** Maps parsed fields to a Customer; accepts numbers or numeric strings (the sample uses both). */
    static Customer toCustomer(Map<String, String> f) {
        long userId = Long.parseLong(require(f, "user_id", INTEGER));
        String name = f.get("name");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("missing name");
        double lat = Double.parseDouble(require(f, "latitude", DECIMAL));
        double lon = Double.parseDouble(require(f, "longitude", DECIMAL));
        if (lat < -90 || lat > 90) throw new IllegalArgumentException("latitude out of range: " + lat);
        if (lon < -180 || lon > 180) throw new IllegalArgumentException("longitude out of range: " + lon);
        return new Customer(userId, name, lat, lon);
    }

    private static String require(Map<String, String> fields, String key, Pattern shape) {
        String v = fields.get(key);
        if (v == null) throw new IllegalArgumentException("missing " + key);
        String t = v.strip();
        if (!shape.matcher(t).matches()) throw new IllegalArgumentException("bad " + key + ": \"" + v + "\"");
        return t;
    }

    /** Great-circle distance, haversine form. asin(min(1, .)) guards rounding just above 1 near antipodes. */
    static double haversineKm(GeoPoint a, GeoPoint b) {
        double phi1 = Math.toRadians(a.latitude()), phi2 = Math.toRadians(b.latitude());
        double dPhi = phi2 - phi1;
        double dLambda = Math.toRadians(b.longitude() - a.longitude());
        double sinHalfPhi = Math.sin(dPhi / 2), sinHalfLambda = Math.sin(dLambda / 2);
        double h = sinHalfPhi * sinHalfPhi + Math.cos(phi1) * Math.cos(phi2) * sinHalfLambda * sinHalfLambda;
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.min(1.0, Math.sqrt(h)));
    }

    /** One pass over the lines: parse, validate, filter by distance; bad lines are reported, not fatal. */
    static InviteReport invite(List<String> lines, GeoPoint office, double maxKm) {
        List<Customer> invited = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        Set<Long> seenIds = new HashSet<>();
        for (int n = 0; n < lines.size(); n++) {
            String line = lines.get(n);
            if (line == null || line.isBlank()) continue;           // blank lines are not errors
            Customer c;
            try {
                c = toCustomer(FlatJsonParser.parse(line));
            } catch (RuntimeException e) {                          // MalformedLine / IllegalArgument / NumberFormat
                errors.add("line " + (n + 1) + ": " + e.getMessage());
                continue;
            }
            if (!seenIds.add(c.userId())) {                         // assumption: first occurrence wins
                errors.add("line " + (n + 1) + ": duplicate user_id " + c.userId());
                continue;
            }
            GeoPoint home = new GeoPoint(c.latitude(), c.longitude());
            if (haversineKm(office, home) <= maxKm) invited.add(c);
        }
        invited.sort(Comparator.comparingLong(Customer::userId));
        return new InviteReport(invited, errors);
    }

    static List<String> format(List<Customer> customers) {
        List<String> out = new ArrayList<>();
        for (Customer c : customers) out.add(c.userId() + " " + c.name());
        return out;
    }
    // <<< invite-core

    // ===================== test harness (omitted from the notes) =====================

    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static void near(double actual, double expected, double tol, String msg) {
        check(Math.abs(actual - expected) <= tol, msg + ": " + actual + " vs " + expected);
    }

    static double lawOfCosinesKm(GeoPoint a, GeoPoint b) {
        double p1 = Math.toRadians(a.latitude()), p2 = Math.toRadians(b.latitude());
        double dl = Math.toRadians(b.longitude() - a.longitude());
        double c = Math.sin(p1) * Math.sin(p2) + Math.cos(p1) * Math.cos(p2) * Math.cos(dl);
        return EARTH_RADIUS_KM * Math.acos(Math.max(-1, Math.min(1, c)));
    }

    static void testParser() {
        Map<String, String> m = FlatJsonParser.parse(
                "{\"latitude\": \"52.986375\", \"user_id\": 12, \"name\": \"Christina McArdle\", \"longitude\": \"-6.043701\"}");
        check(m.equals(Map.of("latitude", "52.986375", "user_id", "12", "name", "Christina McArdle",
                "longitude", "-6.043701")), "sample " + m);
        check(FlatJsonParser.parse("  {  }  ").isEmpty(), "empty object");
        check(FlatJsonParser.parse("{\"a\":\"x\\\"y\\\\z\\u00e9\"}").get("a").equals("x\"y\\z\u00e9"), "escapes");
        check(FlatJsonParser.parse("{\"n\":-1.5e3,\"b\":true,\"z\":null}").get("n").equals("-1.5e3"), "number");
        check(FlatJsonParser.parse("{\"z\":null}").containsKey("z")
                && FlatJsonParser.parse("{\"z\":null}").get("z") == null, "null");
        String[] bad = {
            "", "{", "}", "{\"a\":1,}", "{\"a\" 1}", "{\"a\":1} x", "{a:1}", "{\"a\":01}", "{\"a\":1.}",
            "{\"a\":\"unterminated}", "{\"a\":1,\"a\":2}", "{\"a\":tru}", "{\"a\":\"\\q\"}", "{\"a\":\"\\u12\"}",
            "[1,2]", "{\"a\":-}", "{\"a\":1e}", "{\"a\":\"tab\there\"}"
        };
        for (String b : bad) {
            boolean threw = false;
            try { FlatJsonParser.parse(b); } catch (MalformedLineException e) { threw = true; }
            check(threw, "should reject: " + b);
        }
    }

    static void testDistance() {
        near(haversineKm(DUBLIN_OFFICE, new GeoPoint(52.986375, -6.043701)), 41.76872550083618, 1e-9, "christina");
        near(haversineKm(DUBLIN_OFFICE, new GeoPoint(51.92893, -10.27699)), 313.2556337814158, 1e-9, "cork");
        near(haversineKm(DUBLIN_OFFICE, DUBLIN_OFFICE), 0.0, 0.0, "zero");
        near(haversineKm(new GeoPoint(0, 0), new GeoPoint(0, 180)), Math.PI * EARTH_RADIUS_KM, 1e-6, "antipodal");
        near(haversineKm(new GeoPoint(0, 0), new GeoPoint(1, 0)), 111.19492664455873, 1e-9, "1 degree");
        near(haversineKm(new GeoPoint(0, 179.5), new GeoPoint(0, -179.5)), 111.19492664455873, 1e-9, "antimeridian");
        near(haversineKm(new GeoPoint(90, 0), new GeoPoint(90, 123)), 0.0, 1e-9, "pole");
        Random rnd = new Random(42);
        for (int t = 0; t < 20000; t++) {
            GeoPoint a = new GeoPoint(rnd.nextDouble() * 180 - 90, rnd.nextDouble() * 360 - 180);
            GeoPoint b = new GeoPoint(rnd.nextDouble() * 180 - 90, rnd.nextDouble() * 360 - 180);
            double d = haversineKm(a, b);
            check(d >= 0 && d <= Math.PI * EARTH_RADIUS_KM + 1e-9, "range");
            near(d, haversineKm(b, a), 1e-9, "symmetry");
            if (d > 10 && d < 19000) near(d, lawOfCosinesKm(a, b), 1e-6, "law of cosines");
        }
    }

    static void testInvite() {
        List<String> lines = List.of(
            "{\"latitude\": \"52.986375\", \"user_id\": 12, \"name\": \"Christina McArdle\", \"longitude\": \"-6.043701\"}",
            "{\"latitude\": \"51.92893\", \"user_id\": 1, \"name\": \"Alice Cahill\", \"longitude\": \"-10.27699\"}",
            "{\"latitude\": \"53.2451022\", \"user_id\": 4, \"name\": \"Ian Kehoe\", \"longitude\": \"-6.238335\"}",
            "",
            "{\"latitude\": \"54.0894797\", \"user_id\": 8, \"name\": \"Eoin Ahearn\", \"longitude\": \"-6.18671\"}",
            "{\"latitude\": 54.238659, \"user_id\": 30, \"name\": \"Just Inside\", \"longitude\": -6.257664}",
            "{\"latitude\": \"54.238840\", \"user_id\": 31, \"name\": \"Just Outside\", \"longitude\": \"-6.257664\"}",
            "{\"latitude\": \"53.521111\", \"user_id\": 3, \"name\": \"Galway Person\", \"longitude\": \"-9.831111\"}",
            "not json at all",
            "{\"latitude\": \"53.1\", \"user_id\": 40, \"longitude\": \"-6.2\"}",
            "{\"latitude\": \"NaN\", \"user_id\": 41, \"name\": \"X\", \"longitude\": \"-6.2\"}",
            "{\"latitude\": \"95\", \"user_id\": 42, \"name\": \"X\", \"longitude\": \"-6.2\"}",
            "{\"latitude\": \"53.3\", \"user_id\": 12.5, \"name\": \"X\", \"longitude\": \"-6.2\"}",
            "{\"latitude\": \"53.3\", \"user_id\": 4, \"name\": \"Dup\", \"longitude\": \"-6.2\"}",
            "   {\"user_id\":5,\"name\":\"Nora \\\"Dempsey\\\"\",\"latitude\":\"53.339428\",\"longitude\":\"-6.257664\"}   "
        );
        InviteReport r = invite(lines, DUBLIN_OFFICE, 100.0);
        check(format(r.invited()).equals(List.of(
                "4 Ian Kehoe", "5 Nora \"Dempsey\"", "8 Eoin Ahearn", "12 Christina McArdle", "30 Just Inside")),
                "invited " + format(r.invited()));
        check(r.errors().size() == 6, "errors " + r.errors());
        check(r.errors().get(0).startsWith("line 9:"), "line numbers are 1-based " + r.errors().get(0));
        check(r.errors().get(5).contains("duplicate user_id 4"), "dup " + r.errors());
        check(invite(List.of(), DUBLIN_OFFICE, 100).invited().isEmpty(), "empty input");
    }

    /** The input lines and the exact output of the "Examples" table in section 3.3. */
    static void docExamples() {
        List<String> lines = List.of(
            "{\"latitude\": \"52.986375\", \"user_id\": 12, \"name\": \"Christina McArdle\", \"longitude\": \"-6.043701\"}",
            "{\"latitude\": \"51.92893\", \"user_id\": 1, \"name\": \"Alice Cahill\", \"longitude\": \"-10.27699\"}",
            "",
            "{\"latitude\": 54.238659, \"user_id\": 30, \"name\": \"Just Inside\", \"longitude\": -6.257664}",
            "{\"latitude\": \"54.238840\", \"user_id\": 31, \"name\": \"Just Outside\", \"longitude\": \"-6.257664\"}",
            "not json at all",
            "{\"latitude\": \"53.1\", \"user_id\": 40, \"longitude\": \"-6.2\"}",
            "{\"latitude\": \"NaN\", \"user_id\": 41, \"name\": \"X\", \"longitude\": \"-6.2\"}",
            "{\"latitude\": \"53.2451022\", \"user_id\": 4, \"name\": \"Ian Kehoe\", \"longitude\": \"-6.238335\"}",
            "{\"latitude\": \"53.3\", \"user_id\": 12, \"name\": \"Dup\", \"longitude\": \"-6.2\"}",
            "{\"user_id\": 5, \"name\": \"Nora \\\"Dempsey\\\"\", \"latitude\": \"53.339428\", \"longitude\": \"-6.257664\",}"
        );
        // Distances quoted in the table (km, to 2 dp).
        near(haversineKm(DUBLIN_OFFICE, new GeoPoint(52.986375, -6.043701)), 41.77, 0.005, "ex d1");
        near(haversineKm(DUBLIN_OFFICE, new GeoPoint(51.92893, -10.27699)), 313.26, 0.005, "ex d2");
        near(haversineKm(DUBLIN_OFFICE, new GeoPoint(54.238659, -6.257664)), 99.99, 0.005, "ex d4");
        near(haversineKm(DUBLIN_OFFICE, new GeoPoint(54.238840, -6.257664)), 100.01, 0.005, "ex d5");
        near(haversineKm(DUBLIN_OFFICE, new GeoPoint(53.2451022, -6.238335)), 10.57, 0.005, "ex d9");
        InviteReport r = invite(lines, DUBLIN_OFFICE, 100.0);
        check(format(r.invited()).equals(List.of("4 Ian Kehoe", "12 Christina McArdle", "30 Just Inside")),
                "ex invited " + format(r.invited()));
        check(r.errors().equals(List.of(
                "line 6: expected '{' at offset 0",
                "line 7: missing name",
                "line 8: bad latitude: \"NaN\"",
                "line 10: duplicate user_id 12",
                "line 11: expected '\"' at offset 93")), "ex errors " + r.errors());
        InviteReport none = invite(List.of("", "   "), DUBLIN_OFFICE, 100.0);
        check(none.invited().isEmpty() && none.errors().isEmpty(), "ex blank-only input");
    }

    public static void main(String[] args) {
        docExamples();
        testParser();
        testDistance();
        testInvite();
        System.out.println("Day09_CustomerInvite: all tests passed");
    }
}
