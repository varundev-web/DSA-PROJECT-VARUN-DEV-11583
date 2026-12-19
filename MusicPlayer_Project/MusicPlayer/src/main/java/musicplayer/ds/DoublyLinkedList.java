package musicplayer.ds;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Predicate;

/** Doubly linked list: O(1) insert/remove at both ends and at a known node, walks from the nearer end by index. */
public class DoublyLinkedList<T> implements Iterable<T> {

    public static final class Node<T> {
        private final T data;
        private Node<T> prev, next;
        private Node(T data) { this.data = data; }
        public T getData() { return data; }
        public Node<T> getNext() { return next; }
        public Node<T> getPrev() { return prev; }
    }

    private Node<T> head, tail;
    private int size;

    public Node<T> head() { return head; }
    public Node<T> tail() { return tail; }
    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }

    public void addFirst(T item) { insertAt(0, item); }
    public void addLast(T item) { insertAt(size, item); }

    public void insertAt(int index, T item) {
        if (index < 0 || index > size) throw new IndexOutOfBoundsException("index " + index + ", size " + size);
        Node<T> n = new Node<>(item);
        if (size == 0) { head = tail = n; }
        else if (index == 0) { n.next = head; head.prev = n; head = n; }
        else if (index == size) { n.prev = tail; tail.next = n; tail = n; }
        else {
            Node<T> after = nodeAt(index);
            n.prev = after.prev; n.next = after;
            after.prev.next = n; after.prev = n;
        }
        size++;
    }

    public Node<T> nodeAt(int index) {
        if (index < 0 || index >= size) throw new IndexOutOfBoundsException("index " + index + ", size " + size);
        Node<T> cur;
        if (index < size / 2) { cur = head; for (int i = 0; i < index; i++) cur = cur.next; }
        else { cur = tail; for (int i = size - 1; i > index; i--) cur = cur.prev; }
        return cur;
    }

    public T get(int index) { return nodeAt(index).data; }

    public T removeAt(int index) {
        Node<T> n = nodeAt(index);
        unlink(n);
        return n.data;
    }

    private void unlink(Node<T> n) {
        if (n.prev == null) head = n.next; else n.prev.next = n.next;
        if (n.next == null) tail = n.prev; else n.next.prev = n.prev;
        n.prev = n.next = null;
        size--;
    }

    /** Index of the first element matching, or -1. */
    public int indexOf(Predicate<? super T> match) {
        int i = 0;
        for (Node<T> n = head; n != null; n = n.next, i++) if (match.test(n.data)) return i;
        return -1;
    }

    /** Moves the element at {@code from} so that it ends up at index {@code to} of the final list. */
    public void move(int from, int to) {
        if (to < 0 || to >= size) throw new IndexOutOfBoundsException("target " + to + ", size " + size);
        if (from == to) { nodeAt(from); return; }
        T item = removeAt(from);
        insertAt(to, item);
    }

    public void reverse() {
        Node<T> cur = head;
        while (cur != null) {
            Node<T> next = cur.next;
            cur.next = cur.prev;
            cur.prev = next;
            cur = next;
        }
        Node<T> t = head; head = tail; tail = t;
    }

    public void clear() { head = tail = null; size = 0; }

    public List<T> toList() {
        List<T> out = new ArrayList<>(size);
        for (T t : this) out.add(t);
        return out;
    }

    @Override public Iterator<T> iterator() {
        return new Iterator<>() {
            Node<T> cur = head;
            public boolean hasNext() { return cur != null; }
            public T next() {
                if (cur == null) throw new NoSuchElementException();
                T d = cur.data; cur = cur.next; return d;
            }
        };
    }
}
