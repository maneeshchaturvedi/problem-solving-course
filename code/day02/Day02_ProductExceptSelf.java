import java.util.*;

/** Problem 5: Product of Array Except Self (LeetCode 238). */
public class Day02_ProductExceptSelf {

    // @begin solution
    /**
     * answer[i] = product of all nums except nums[i], without division (zeros make division unsafe).
     * Pass 1 writes prefix products into answer; pass 2 multiplies in a running suffix product.
     * O(n) time, O(1) extra space besides the output. Assumes each true product fits in an int (LeetCode guarantee).
     */
    static int[] productExceptSelf(int[] nums) {
        int n = nums.length;
        int[] answer = new int[n];
        if (n == 0) {
            return answer;
        }
        answer[0] = 1;
        for (int i = 1; i < n; i++) {
            answer[i] = answer[i - 1] * nums[i - 1];    // product of nums[0..i-1]
        }
        int suffix = 1;                                    // product of nums[i+1..n-1]
        for (int i = n - 1; i >= 0; i--) {
            answer[i] *= suffix;
            suffix *= nums[i];
        }
        return answer;
    }
    // @end

    // ---------------------------------------------------------------- tests
    static int checks = 0;
    static void check(boolean cond, String msg) {
        checks++;
        if (!cond) throw new AssertionError(msg);
    }

    static int[] brute(int[] a) {
        int[] out = new int[a.length];
        for (int i = 0; i < a.length; i++) {
            int p = 1;
            for (int j = 0; j < a.length; j++) if (j != i) p *= a[j];
            out[i] = p;
        }
        return out;
    }

    public static void main(String[] args) {
        // Sample input/output of Problem 5: every row asserted exactly.
        check(Arrays.equals(productExceptSelf(new int[] {1, 2, 3, 4}), new int[] {24, 12, 8, 6}), "table row 1");
        check(Arrays.equals(productExceptSelf(new int[] {-1, 1, 0, -3, 3}), new int[] {0, 0, 9, 0, 0}), "table row 2");
        check(Arrays.equals(productExceptSelf(new int[] {0, 0, 5}), new int[] {0, 0, 0}), "table row 3");
        check(Arrays.equals(productExceptSelf(new int[] {7}), new int[] {1}), "table row 4");
        check(productExceptSelf(new int[] {}).length == 0, "table row 5");

        check(Arrays.equals(productExceptSelf(new int[] {1, 2, 3, 4}), new int[] {24, 12, 8, 6}), "LC example 1");
        check(Arrays.equals(productExceptSelf(new int[] {-1, 1, 0, -3, 3}), new int[] {0, 0, 9, 0, 0}), "LC example 2");
        check(Arrays.equals(productExceptSelf(new int[] {0, 0, 5}), new int[] {0, 0, 0}), "two zeros");
        check(Arrays.equals(productExceptSelf(new int[] {7}), new int[] {1}), "single: empty product");
        check(productExceptSelf(new int[] {}).length == 0, "empty");
        check(Arrays.equals(productExceptSelf(new int[] {2, 3}), new int[] {3, 2}), "pair");

        Random rnd = new Random(8);
        for (int iter = 0; iter < 20000; iter++) {
            int n = rnd.nextInt(10);
            int[] a = new int[n];
            for (int i = 0; i < n; i++) a[i] = rnd.nextInt(9) - 4;
            check(Arrays.equals(productExceptSelf(a), brute(a)), "random " + Arrays.toString(a));
        }
        System.out.println("PASS Day02_ProductExceptSelf (" + checks + " checks)");
    }
}
