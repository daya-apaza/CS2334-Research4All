import java.util.Iterator;
import java.util.NoSuchElementException;

//type parameter
public class MyArrayList<E> implements Iterable<E> {

	// type parameter as type
	private E[] elements;
	private int size;

	// Constructor
	@SuppressWarnings("unchecked")
	MyArrayList() {
		// cast to a generic type
		elements = (E[]) new Object[1];
		size = 0;
	}

	// return the number of elements in the list
	public int size() {
		return size;
	}

	// return element at position index
	public E get(int index) {
		if (index < 0 || index >= size)
			throw new ArrayIndexOutOfBoundsException(index);

		else
			return elements[index];
	}

	// replece element at position index with newElement
	public E set(int index, E newValue) {
		if (index < 0 || index >= size)
			throw new ArrayIndexOutOfBoundsException(index);
		E oldvalue = elements[index]; // save old
		elements[index] = newValue;
		return oldvalue;
	}

	// add object to the end of the list, return true
	public boolean add(E obj) {
		growIfFull();
		elements[size] = obj;
		size++;
		return true;
	}

	// Helper method to double the length of values
	@SuppressWarnings("unchecked")
	private void growIfFull() {
		if (size == elements.length) {
			E[] bigger = (E[]) new Object[size * 2];
			for (int i = 0; i < elements.length; i++) {
				bigger[i] = elements[i];
			}
			elements = bigger;
		}
	}

	// Insert obj at position index
	public void add(int index, E obj) {
		if (index < 0 || index > size)
			throw new ArrayIndexOutOfBoundsException(index);
		growIfFull();
		for (int from = size - 1; from >= index; from--) {
			elements[from + 1] = elements[from];
		}
		elements[index] = obj;
		size++;
	}
	
	//add remove method
	public E remove(int index) {
	    if (index < 0 || index >= size) {
	        throw new IndexOutOfBoundsException("Index: " + index);
	    }

	    E removed = elements[index];

	    for (int i = index; i < size - 1; i++) {
	        elements[i] = elements[i + 1];
	    }

	    size--;
	    elements[size] = null;

	    return removed;
	}

	// Iterator method
	@Override
	public Iterator<E> iterator() {
		return new Iterator<E>() {
			private int index = 0;

			@Override
			public boolean hasNext() {
				return index < size;
			}

			@Override
			public E next() {
				if (!hasNext()) {
					throw new NoSuchElementException();
				}
				return elements[index++];
			}
		};
	}
}