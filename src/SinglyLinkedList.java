import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Objects;

public class SinglyLinkedList<E> implements Iterable<E> {

    private Node first;
    private int size;

    // Each node stores one element and a reference to the next node.
    private class Node {
        private E data;
        private Node next;

        private Node(E obj) {
        	data = obj;
        	next = null;
        }

        private Node(E obj, Node nextRef) {
            data = obj;
            next = nextRef;
        }
    }

    public SinglyLinkedList() {
        first = null;
        size = 0;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    private void addFirst(E obj) {
        // The new node points to the old first node.
        first = new Node(obj, first);
        size++;
    }

    private E removeFirst() {
        if (first == null) {
            throw new NoSuchElementException();
        }

        E obj = first.data;
        first = first.next;
        size--;
        return obj;
    }

    // Add at the end, as on slide 37.
    public void add(E obj) {
        if (first == null) {
            addFirst(obj);
            return;
        }

        Node current = first;
        while (current.next != null) {
            current = current.next;
        }

        current.next = new Node(obj);
        size++;
    }

    // Walk from the first node to the node at index.
    private Node nodeAt(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException();
        }

        Node current = first;
        for (int i = 0; i < index; i++) {
            current = current.next;
        }
        return current;
    }

    public void add(int index, E obj) {
        if (index < 0 || index > size) {
            throw new IndexOutOfBoundsException();
        }

        if (index == 0) {
            addFirst(obj);
            return;
        }

        Node nodeBefore = nodeAt(index - 1);
        Node newNode = new Node(obj);
        newNode.next = nodeBefore.next;
        nodeBefore.next = newNode;
        size++;
    }

    public E remove(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException();
        }

        if (index == 0) {
            return removeFirst();
        }

        Node nodeBefore = nodeAt(index - 1);
        Node nodeToRemove = nodeBefore.next;
        nodeBefore.next = nodeToRemove.next;
        size--;
        return nodeToRemove.data;
    }

    public E get(int index) {
        return nodeAt(index).data;
    }

    public E set(int index, E obj) {
        Node current = nodeAt(index);
        E oldData = current.data;
        current.data = obj;
        return oldData;
    }

    public boolean contains(Object obj) {
        Node current = first;
        while (current != null) {
            if (Objects.equals(current.data, obj)) {
                return true;
            }
            current = current.next;
        }
        return false;
    }

    @Override
    public String toString() {
        StringBuilder result = new StringBuilder();
        Node current = first;

        while (current != null) {
            result.append(current.data).append(" => ");
            current = current.next;
        }

        return result.append("null").toString();
    }
    
    @Override
    public Iterator<E> iterator() {
        return new Iterator<E>() {
            private Node current = first;

            @Override
            public boolean hasNext() {
                return current != null;
            }

            @Override
            public E next() {
                if (!hasNext()) {
                    throw new NoSuchElementException();
                }

                E value = current.data;
                current = current.next;
                return value;
            }
        };
    }
}