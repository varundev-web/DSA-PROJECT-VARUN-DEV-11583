package musicplayer.ds;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Binary search tree ordered by a comparator. Traversals are iterative (built on ArrayStack) so a badly
 * shaped tree cannot overflow the call stack, and rebalance() rebuilds a perfectly balanced tree from the
 * sorted order whenever the library notices the tree has become too deep.
 */
public class BinarySearchTree<T> {

    private static final class Node<T> {
        T data;
        Node<T> left, right;
        Node(T data) { this.data = data; }
    }

    private final Comparator<? super T> cmp;
    private Node<T> root;
    private int size;
    private int lastInsertDepth;

    public BinarySearchTree(Comparator<? super T> cmp) { this.cmp = cmp; }

    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }
    public int lastInsertDepth() { return lastInsertDepth; }

    /** Returns false (and changes nothing) if an equal element is already stored. */
    public boolean insert(T item) {
        if (root == null) { root = new Node<>(item); size = 1; lastInsertDepth = 1; return true; }
        Node<T> cur = root;
        int depth = 1;
        while (true) {
            int c = cmp.compare(item, cur.data);
            if (c == 0) return false;
            depth++;
            if (c < 0) {
                if (cur.left == null) { cur.left = new Node<>(item); break; }
                cur = cur.left;
            } else {
                if (cur.right == null) { cur.right = new Node<>(item); break; }
                cur = cur.right;
            }
        }
        size++;
        lastInsertDepth = depth;
        return true;
    }

    public T find(T probe) {
        Node<T> cur = root;
        while (cur != null) {
            int c = cmp.compare(probe, cur.data);
            if (c == 0) return cur.data;
            cur = c < 0 ? cur.left : cur.right;
        }
        return null;
    }

    public boolean contains(T probe) { return find(probe) != null; }

    public T min() { Node<T> n = root; if (n == null) return null; while (n.left != null) n = n.left; return n.data; }
    public T max() { Node<T> n = root; if (n == null) return null; while (n.right != null) n = n.right; return n.data; }

    public boolean remove(T probe) {
        int before = size;
        root = remove(root, probe);
        return size < before;
    }

    private Node<T> remove(Node<T> n, T probe) {
        if (n == null) return null;
        int c = cmp.compare(probe, n.data);
        if (c < 0) n.left = remove(n.left, probe);
        else if (c > 0) n.right = remove(n.right, probe);
        else {
            size--;
            if (n.left == null) return n.right;          // 0 or 1 child
            if (n.right == null) return n.left;
            Node<T> successor = n.right;                  // 2 children: replace with in-order successor
            while (successor.left != null) successor = successor.left;
            successor.right = removeMin(n.right);
            successor.left = n.left;
            return successor;
        }
        return n;
    }

    private Node<T> removeMin(Node<T> n) {
        if (n.left == null) return n.right;
        n.left = removeMin(n.left);
        return n;
    }

    /** All elements in sorted order. */
    public List<T> inOrder() {
        List<T> out = new ArrayList<>(size);
        ArrayStack<Node<T>> stack = new ArrayStack<>();
        Node<T> cur = root;
        while (cur != null || !stack.isEmpty()) {
            while (cur != null) { stack.push(cur); cur = cur.left; }
            Node<T> n = stack.pop();
            out.add(n.data);
            cur = n.right;
        }
        return out;
    }

    /** Elements with lo <= x <= hi in sorted order; subtrees outside the range are skipped. */
    public List<T> range(T lo, T hi) {
        List<T> out = new ArrayList<>();
        ArrayStack<Node<T>> stack = new ArrayStack<>();
        Node<T> cur = root;
        while (cur != null || !stack.isEmpty()) {
            while (cur != null) {
                if (cmp.compare(cur.data, lo) >= 0) { stack.push(cur); cur = cur.left; }
                else cur = cur.right;
            }
            if (stack.isEmpty()) break;
            Node<T> n = stack.pop();
            if (cmp.compare(n.data, hi) > 0) break;
            out.add(n.data);
            cur = n.right;
        }
        return out;
    }

    public int height() {
        if (root == null) return 0;
        int levels = 0;
        ArrayDeque<Node<T>> level = new ArrayDeque<>();
        level.add(root);
        while (!level.isEmpty()) {
            levels++;
            for (int i = level.size(); i > 0; i--) {
                Node<T> n = level.poll();
                if (n.left != null) level.add(n.left);
                if (n.right != null) level.add(n.right);
            }
        }
        return levels;
    }

    /** Rebuilds the tree with minimum height from its sorted contents. */
    public void rebalance() {
        List<T> sorted = inOrder();
        root = build(sorted, 0, sorted.size() - 1);
    }

    private Node<T> build(List<T> list, int lo, int hi) {
        if (lo > hi) return null;
        int mid = (lo + hi) >>> 1;
        Node<T> n = new Node<>(list.get(mid));
        n.left = build(list, lo, mid - 1);
        n.right = build(list, mid + 1, hi);
        return n;
    }
}
