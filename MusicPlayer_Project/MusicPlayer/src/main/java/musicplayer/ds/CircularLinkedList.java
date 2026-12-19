package musicplayer.ds;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Circular singly linked list with a movable cursor. The last node points back to the first, so
 * advance() never runs off the end - exactly what "repeat all" and "shuffle" playback need.
 */
public class CircularLinkedList<T> {

    private static final class Node<T> {
        final T data;
        Node<T> next;
        Node(T data) { this.data = data; }
    }

    private Node<T> tail;      // tail.next is the first node
    private Node<T> cursor;
    private int size;

    public void add(T item) {
        Node<T> n = new Node<>(item);
        if (tail == null) { n.next = n; tail = n; cursor = n; }
        else { n.next = tail.next; tail.next = n; tail = n; }
        size++;
    }

    public int size() { return size; }
    public boolean isEmpty() { return size == 0; }

    public T current() { return cursor == null ? null : cursor.data; }

    /** Moves to the next element (wrapping around) and returns it. */
    public T advance() {
        if (cursor == null) throw new IllegalStateException("ring is empty");
        cursor = cursor.next;
        return cursor.data;
    }

    /** Moves the cursor to the first element matching, searching one full lap. */
    public boolean rotateTo(Predicate<? super T> match) {
        if (cursor == null) return false;
        Node<T> n = cursor;
        for (int i = 0; i < size; i++, n = n.next) {
            if (match.test(n.data)) { cursor = n; return true; }
        }
        return false;
    }

    /** One full lap starting at the cursor. */
    public List<T> toList() {
        List<T> out = new ArrayList<>(size);
        Node<T> n = cursor;
        for (int i = 0; i < size; i++, n = n.next) out.add(n.data);
        return out;
    }
}
