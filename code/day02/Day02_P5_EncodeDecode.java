import java.util.*;

/** Exercise 6: Encode and Decode Strings (LeetCode 271) -- length-prefixed framing. */
public class Day02_P5_EncodeDecode {

    // @begin solution
    /** Each string becomes "<length>#<payload>". The payload may contain '#' or digits: length decides. */
    static String encode(List<String> strs) {
        StringBuilder out = new StringBuilder();
        for (String s : strs) {
            out.append(s.length()).append('#').append(s);
        }
        return out.toString();
    }

    static List<String> decode(String encoded) {
        List<String> strs = new ArrayList<>();
        int i = 0;
        while (i < encoded.length()) {
            int hash = encoded.indexOf('#', i);            // first '#' after i ends the length header
            int length = Integer.parseInt(encoded, i, hash, 10);
            int start = hash + 1;
            strs.add(encoded.substring(start, start + length));
            i = start + length;                            // jump over the payload without scanning it
        }
        return strs;
    }
    // @end

    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    public static void main(String[] args) {
        // Sample input/output of Exercise 6: every row asserted exactly.
        List<List<String>> inputs = List.of(List.of("ab", "c"), List.of("lint", "code", "love", "you"), List.of(),
                                            List.of(""), List.of("3#abc", "#"));
        List<String> wires = List.of("2#ab1#c", "4#lint4#code4#love3#you", "", "0#", "5#3#abc1##");
        for (int r = 0; r < inputs.size(); r++) {
            check(encode(inputs.get(r)).equals(wires.get(r)), "table row " + (r + 1) + " encode");
            check(decode(wires.get(r)).equals(inputs.get(r)), "table row " + (r + 1) + " decode");
        }

        List<String> ex = List.of("lint", "code", "love", "you");
        check(decode(encode(ex)).equals(ex), "LC example");
        check(encode(List.of("ab", "c")).equals("2#ab1#c"), "format");
        check(decode(encode(List.of())).equals(List.of()), "empty list");
        check(decode(encode(List.of(""))).equals(List.of("")), "one empty string");
        check(decode(encode(List.of("", "", ""))).equals(List.of("", "", "")), "several empty strings");
        List<String> tricky = List.of("3#abc", "#", "12#", "😀 café", "a".repeat(1000));
        check(decode(encode(tricky)).equals(tricky), "delimiters and digits inside payload");
        String alphabet = "ab#1 9é";
        Random rnd = new Random(14);
        for (int iter = 0; iter < 20000; iter++) {
            int n = rnd.nextInt(6);
            List<String> msgs = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                StringBuilder sb = new StringBuilder();
                int len = rnd.nextInt(14);
                for (int j = 0; j < len; j++) sb.append(alphabet.charAt(rnd.nextInt(alphabet.length())));
                msgs.add(sb.toString());
            }
            check(decode(encode(msgs)).equals(msgs), "random round trip " + msgs);
        }
        System.out.println("PASS Day02_P5_EncodeDecode (" + checks + " checks)");
    }
}
