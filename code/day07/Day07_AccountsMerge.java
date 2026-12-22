import java.util.*;

public class Day07_AccountsMerge {

    // @@begin uf
    /**
     * LC 721. Each account = [name, email1, email2, ...].
     * Two accounts are the same person iff they share an email (transitively).
     * Output: one entry per person, [name, sorted unique emails...], in any order.
     * Union-Find over email ids: O(E * alpha(E)) to union + O(E log E) to sort, E = total emails.
     */
    static List<List<String>> accountsMerge(List<List<String>> accounts) {
        Map<String, Integer> emailId = new HashMap<>();
        List<String> emails = new ArrayList<>();
        Map<String, String> nameOf = new HashMap<>();
        for (List<String> account : accounts) {
            for (int i = 1; i < account.size(); i++) {
                String email = account.get(i);
                if (!emailId.containsKey(email)) {
                    emailId.put(email, emails.size());
                    emails.add(email);
                }
                nameOf.put(email, account.get(0));
            }
        }

        int[] parent = new int[emails.size()];
        int[] size = new int[emails.size()];
        for (int i = 0; i < parent.length; i++) {
            parent[i] = i;
            size[i] = 1;
        }
        for (List<String> account : accounts) {
            if (account.size() < 2) continue;                  // name only: nothing to merge on
            int first = emailId.get(account.get(1));
            for (int i = 2; i < account.size(); i++) {
                union(parent, size, first, emailId.get(account.get(i)));   // star, not all pairs
            }
        }

        Map<Integer, List<String>> groups = new HashMap<>();
        for (int id = 0; id < emails.size(); id++) {
            groups.computeIfAbsent(find(parent, id), k -> new ArrayList<>()).add(emails.get(id));
        }
        List<List<String>> result = new ArrayList<>();
        for (List<String> group : groups.values()) {
            Collections.sort(group);
            List<String> merged = new ArrayList<>(group.size() + 1);
            merged.add(nameOf.get(group.get(0)));
            merged.addAll(group);
            result.add(merged);
        }
        return result;
    }

    private static int find(int[] parent, int x) {
        while (parent[x] != x) {
            parent[x] = parent[parent[x]];
            x = parent[x];
        }
        return x;
    }

    private static void union(int[] parent, int[] size, int a, int b) {
        int ra = find(parent, a), rb = find(parent, b);
        if (ra == rb) return;
        if (size[ra] < size[rb]) {
            int t = ra;
            ra = rb;
            rb = t;
        }
        parent[rb] = ra;
        size[ra] += size[rb];
    }
    // @@end uf

    // @@begin dfs
    /** Alternative: build an email graph (star edges per account) and collect connected components. */
    static List<List<String>> accountsMergeDfs(List<List<String>> accounts) {
        Map<String, List<String>> graph = new HashMap<>();
        Map<String, String> nameOf = new HashMap<>();
        for (List<String> account : accounts) {
            if (account.size() < 2) continue;
            String first = account.get(1);
            graph.computeIfAbsent(first, k -> new ArrayList<>());
            for (int i = 1; i < account.size(); i++) {
                String email = account.get(i);
                nameOf.put(email, account.get(0));
                if (i > 1) {
                    graph.computeIfAbsent(email, k -> new ArrayList<>()).add(first);
                    graph.get(first).add(email);
                }
            }
        }
        Set<String> seen = new HashSet<>();
        List<List<String>> result = new ArrayList<>();
        for (String start : graph.keySet()) {
            if (!seen.add(start)) continue;
            List<String> component = new ArrayList<>();
            Deque<String> stack = new ArrayDeque<>();
            stack.push(start);
            while (!stack.isEmpty()) {                          // iterative: components can be huge
                String email = stack.pop();
                component.add(email);
                for (String next : graph.get(email)) {
                    if (seen.add(next)) stack.push(next);       // mark on push: each email pushed once
                }
            }
            Collections.sort(component);
            List<String> merged = new ArrayList<>();
            merged.add(nameOf.get(component.get(0)));
            merged.addAll(component);
            result.add(merged);
        }
        return result;
    }
    // @@end dfs

    // ---------------------------------------------------------------- tests
    static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    static List<List<String>> normalize(List<List<String>> r) {
        List<List<String>> copy = new ArrayList<>(r);
        copy.sort(Comparator.comparing((List<String> a) -> a.get(1)));
        return copy;
    }

    /** Brute: repeatedly merge any two email sets that intersect until nothing changes. */
    static List<List<String>> brute(List<List<String>> accounts) {
        List<Set<String>> sets = new ArrayList<>();
        Map<String, String> nameOf = new HashMap<>();
        for (List<String> a : accounts) {
            if (a.size() < 2) continue;
            sets.add(new TreeSet<>(a.subList(1, a.size())));
            for (String e : a.subList(1, a.size())) nameOf.put(e, a.get(0));
        }
        boolean changed = true;
        while (changed) {
            changed = false;
            outer:
            for (int i = 0; i < sets.size(); i++) {
                for (int j = i + 1; j < sets.size(); j++) {
                    if (!Collections.disjoint(sets.get(i), sets.get(j))) {
                        sets.get(i).addAll(sets.remove(j));
                        changed = true;
                        break outer;
                    }
                }
            }
        }
        List<List<String>> out = new ArrayList<>();
        for (Set<String> s : sets) {
            List<String> row = new ArrayList<>();
            row.add(nameOf.get(s.iterator().next()));
            row.addAll(s);
            out.add(row);
        }
        return out;
    }

    public static void main(String[] args) {
        List<List<String>> accounts = List.of(
                List.of("John", "johnsmith@mail.com", "john_newyork@mail.com"),
                List.of("John", "johnsmith@mail.com", "john00@mail.com"),
                List.of("Mary", "mary@mail.com"),
                List.of("John", "johnnybravo@mail.com"));
        List<List<String>> expected = normalize(List.of(
                List.of("John", "john00@mail.com", "john_newyork@mail.com", "johnsmith@mail.com"),
                List.of("Mary", "mary@mail.com"),
                List.of("John", "johnnybravo@mail.com")));
        check(normalize(accountsMerge(accounts)).equals(expected), "LC ex1 uf");
        check(normalize(accountsMergeDfs(accounts)).equals(expected), "LC ex1 dfs");
        check(accountsMerge(List.of()).isEmpty() && accountsMergeDfs(List.of()).isEmpty(), "empty");
        List<List<String>> dup = List.of(List.of("A", "x@a", "x@a"), List.of("A", "x@a"));
        check(accountsMerge(dup).equals(List.of(List.of("A", "x@a"))), "duplicate emails collapse");
        check(accountsMergeDfs(dup).equals(List.of(List.of("A", "x@a"))), "duplicate emails collapse dfs");
        // Chain: a-b, b-c, c-d are separate rows but one person.
        List<List<String>> chain = List.of(List.of("P", "a", "b"), List.of("P", "c", "d"), List.of("P", "b", "c"));
        check(accountsMerge(chain).equals(List.of(List.of("P", "a", "b", "c", "d"))), "transitive merge");
        check(accountsMergeDfs(chain).equals(List.of(List.of("P", "a", "b", "c", "d"))), "transitive merge dfs");

        Random rnd = new Random(721);
        for (int iter = 0; iter < 3000; iter++) {
            int m = rnd.nextInt(8);
            List<List<String>> acc = new ArrayList<>();
            Map<String, String> owner = new HashMap<>();
            for (int i = 0; i < m; i++) {
                String name = "N" + rnd.nextInt(3);
                List<String> row = new ArrayList<>();
                row.add(name);
                int k = 1 + rnd.nextInt(3);
                for (int j = 0; j < k; j++) {
                    String email = "e" + rnd.nextInt(12);
                    // LC guarantee: an email belongs to one name. Enforce it in generated data.
                    String o = owner.putIfAbsent(email, name);
                    if (o == null || o.equals(name)) row.add(email);
                }
                if (row.size() > 1) acc.add(row);
            }
            List<List<String>> want = normalize(brute(acc));
            check(normalize(accountsMerge(acc)).equals(want), "random uf");
            check(normalize(accountsMergeDfs(acc)).equals(want), "random dfs");
        }
        System.out.println("Day07_AccountsMerge: ALL TESTS PASSED");
    }
}
