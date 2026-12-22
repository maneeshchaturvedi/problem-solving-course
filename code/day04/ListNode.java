// <snippet ListNode>
/** Singly linked list node used by every linked-list problem in this chapter (same shape as LeetCode's). */
final class ListNode {
    int val;
    ListNode next;

    ListNode(int val) {
        this.val = val;
    }

    ListNode(int val, ListNode next) {
        this.val = val;
        this.next = next;
    }
}
// </snippet>
