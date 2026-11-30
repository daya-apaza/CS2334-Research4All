import java.util.Iterator;
import java.util.NoSuchElementException;

public class MyArrayList<T> implements Iterable<T> {

    private Object[] elements = new Object[2];
    private int size = 0;

    public int size() {
        return size;
    }

    // Add a value at the end of the list.
    public void add(T value) {
        add(size, value);
    }

    // Insert a value at a specific index.
    public void add(int index, T value) {
        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException("Invalid index: " + index);
        }

        if (size == elements.length) {
            grow();
        }

        // Shift values to the right to make room at index.
        for (int i = size; i > index; i--) {
            elements[i] = elements[i - 1];
        }

        elements[index] = value;
        size++;
    }

    @SuppressWarnings("unchecked")
    public T get(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Invalid index: " + index);
        }

        return (T) elements[index];
    }

    // Remove and return the value at the given index.
    public T remove(int index) {
        T removedValue = get(index);

        // Shift the remaining values to the left to fill the gap.
        for (int i = index; i < size - 1; i++) {
            elements[i] = elements[i + 1];
        }

        size--;
        elements[size] = null;
        return removedValue;
    }

    private void grow() {
        Object[] larger = new Object[elements.length * 2];

        for (int i = 0; i < size; i++) {
            larger[i] = elements[i];
        }

        elements = larger;
    }

    @Override
    public Iterator<T> iterator() {
        return new Iterator<T>() {
            private int nextIndex = 0;

            @Override
            public boolean hasNext() {
                return nextIndex < size;
            }

            @Override
            public T next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }

                return get(nextIndex++);
            }
        };
    }
}