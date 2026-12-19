package musicplayer.ds;

import java.util.ArrayList;
import java.util.EmptyStackException;
import java.util.List;

/** LIFO stack on a growable array. Used for play history ("previous") and playlist undo. */
public class ArrayStack<T> {
    private Object[] items = new Object[8];
    private int size;

    public void push(T item) {
        if (size == items.length) items = java.util.Arrays.copyOf(items, size * 2);
        items[size++] = item;
    }

    @SuppressWarnings("unchecked")
    public T pop() {
        if (size == 0) throw new EmptyStackException();
        T item = (T) items[--size];
        items[size] = null;
        return item;
    }

    @SuppressWarnings("unchecked")
    public T peek() {
        if (size == 0) throw new EmptyStackException();
        return (T) items[size - 1];
    }

    public boolean isEmpty() { return size == 0; }
    public int size() { return size; }

    public void clear() {
        for (int i = 0; i < size; i++) items[i] = null;
        size = 0;
    }

    /** Elements from most recent to oldest, at most {@code limit}. */
    @SuppressWarnings("unchecked")
    public List<T> topFirst(int limit) {
        List<T> out = new ArrayList<>();
        for (int i = size - 1; i >= 0 && out.size() < limit; i--) out.add((T) items[i]);
        return out;
    }
}
