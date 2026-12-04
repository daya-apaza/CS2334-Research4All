import java.io.BufferedWriter;
import java.io.IOException;
import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class Experiments {

	// Initial number of elements in each list tested.
	private static final int[] SIZES = { 10000, 50000, 100000, 300000, 500000 };

	private static final int LOOKUPS = 100; // Retrieve elements at 100 random indices per round.
	private static final int CHANGES = 100; // Number of insertions or removals per round.
	private static final int PRACTICE_TRIALS = 3; // Number of practice trials before measuring performance.
	private static final int MEASURED_ROUNDS = 10; // Number of timed rounds used to calculate the average.

	private static final String[] POSITIONS = { "BEGINNING", "MIDDLE", "END" }; // Position for insertion and removal
	// test

	// Run experiments and saves results to CSV file
	public static void main(String[] args) throws IOException {
		File output = new File("ArrayList_vs_LinkedList_results.csv");

		try (BufferedWriter writer = new BufferedWriter(new FileWriter(output))) {
			writer.write(
					"Implementation,Data type,Size,Operation,Measured runs,Operations per run,Mean nanos per operation");
			writer.newLine();

			for (int size : SIZES) {
				// Choose the same random lookup positions for all lists of this size.
				int[] indices = new int[LOOKUPS];

				for (int i = 0; i < LOOKUPS; i++) {
					indices[i] = (int) (Math.random() * size);
				}

				// Create the values for the Integer and String tests.
				ArrayList<Integer> numbers = new ArrayList<>();
				ArrayList<String> words = new ArrayList<>();

				for (int i = 0; i < size; i++) {
					numbers.add(i); // Prepare integer input size up to 500k
					words.add("item-" + i); // Prepare string input size up to 500k
				}

				testType(writer, "Integer", numbers, -1, indices);
				testType(writer, "String", words, "inserted-item", indices);

				System.out.println("Done " + size); // Track finished test in each sample size
			}
		}

		System.out.println("CSV saved inside CS2334-Research4All repository");
	}

	/**
	 * Method: testType Fills all four list implementations with the same values in
	 * the same order and calls the {@code testList} method to measure the
	 * performance of each one.
	 * 
	 * @param <T>:           the type of element being tested, such as Integer or
	 *                       String
	 * 
	 * @param writer:        the writer used to save results to the CSV file
	 * 
	 * @param type:          the data type label written to the CSV file
	 * 
	 * @param values:        the initial values used to fill each list
	 * 
	 * @param insertedValue: the value added during insertion tests
	 * 
	 * @param indices:       the positions used for random lookups
	 *
	 * @throws IOException if writing the results fails or a correctness check fails
	 */
	private static <T> void testType(BufferedWriter writer, String type, ArrayList<T> values, T insertedValue,
			int[] indices) throws IOException {

		int size = values.size();

		// Test for custom ArrayList
		MyArrayList<T> myArray = new MyArrayList<>();
		for (int i = 0; i < size; i++) {
			myArray.add(i, values.get(i));
		}

		testCustomArrayList(writer, "MyArrayList", type, values, indices, insertedValue, myArray);

		// Test for custom LinkedList
		SinglyLinkedList<T> myLinked = new SinglyLinkedList<>();

		for (int i = size - 1; i >= 0; i--) {
			myLinked.add(0, values.get(i));
		}
		testCustomLinkedList(writer, "SinglyLinkedList", type, values, indices, insertedValue, myLinked);

		// Test for java API ArrayList
		ArrayList<T> javaArray = new ArrayList<>(values);
		testListAPI(writer, "java.util.ArrayList", type, values, indices, insertedValue, javaArray);

		// Test for java API LinkedList
		LinkedList<T> javaLinked = new LinkedList<>(values);
		testListAPI(writer, "java.util.LinkedList", type, values, indices, insertedValue, javaLinked);
	}

	/**
	 * Method: testTransversal Measures how long it takes to visit every element in
	 * the list and compute a hash from its values. Checks the hash after each round
	 * and writes the timing result to the CSV file using the {@code writeResult}.
	 *
	 * @param <T>:    the type of element in the list, such as Integer or String
	 * @param writer: the writer used to save the result to the CSV file
	 * @param name:   the name of the list implementation being tested
	 * @param type:   the data type label written to the CSV file
	 * @param values: the reference values in the expected order
	 * @param list:   the list to traverse
	 * @throws IOException if the hash differs from the expected hash or writing the
	 *                     result fails
	 */

	private static <T> void testTraversal(BufferedWriter writer, String name, String type, List<T> values,
			Iterable<T> list) throws IOException {
		// Compute the expected traversal result outside the timed section.
		int expectedHash = 1;
		for (T value : values) {
			expectedHash = 31 * expectedHash + value.hashCode();
		}

		// I. Sequential access. The for-each loop uses the list's iterator.
		double totalNanos = 0;
		for (int round = 0; round < PRACTICE_TRIALS + MEASURED_ROUNDS; round++) {
			int hash = 1;
			double start = System.nanoTime();

			for (T value : list) {
				hash = 31 * hash + value.hashCode();
			}

			double elapsed = System.nanoTime() - start;
			if (hash != expectedHash) {
				throw new IOException(name + ": incorrect traversal");
			}
			if (round >= PRACTICE_TRIALS) {
				totalNanos += elapsed;
			}
		}
		writeResult(writer, name, type, values.size(), "Traversal", values.size(), totalNanos);
	}

	/**
	 * Method: fillIndices Fills the insertAt and deleteAt arrays with the indices
	 * to use for each insertion and deletion. Each index accounts for the list size
	 * at that step.
	 * 
	 * @param size:     the number of elements in the list before the test begins
	 * @param position: where each change occurs: "BEGINNING", "MIDDLE", or "END"
	 * @param insertAt: the array that stores the index for each insertion
	 * @param deleteAt: the array that stores the index for each deletion
	 */

	private static void fillIndices(int size, String position, int[] insertAt, int[] deleteAt) {
		for (int i = 0; i < CHANGES; i++) {
			int growingSize = size + i;
			int shrinkingSize = size - i;

			switch (position) {
			case "BEGINNING":
				insertAt[i] = 0;
				deleteAt[i] = 0;
				break;
			case "MIDDLE":
				insertAt[i] = growingSize / 2;
				deleteAt[i] = shrinkingSize / 2;
				break;
			case "END":
				insertAt[i] = growingSize; // Append.
				deleteAt[i] = shrinkingSize - 1; // Last valid index.
				break;
			}
		}
	}

	/**
	 * METHOD: testCustomArrayList Measures traversal, random lookup, insertion, and
	 * deletion times for a MyArrayList. Calls the {@code testTraversal} method to
	 * time traversal. Tests insertions and deletions at the beginning, middle, and
	 * end of the list. Calls the {@code writeResult} method to save timing results
	 * from the measured rounds.
	 * 
	 * @param <T>:           the type of element stored in the list, such as Integer
	 *                       or String
	 * @param writer:        the writer used to save timing results to the CSV file
	 * @param name:          the name of the list implementation shown in the
	 *                       results
	 * @param type:          the element type label shown in the results
	 * @param values:        the original values in list order, used to check random
	 *                       lookups
	 * @param indices:       the positions used for random lookups
	 * @param insertedValue: the value added during insertion tests
	 * @param list:          the MyArrayList being tested, initially containing the
	 *                       same elements as values in the same order
	 * @throws IOException if writing the results fails or a correctness check fails
	 */
	private static <T> void testCustomArrayList(BufferedWriter writer, String name, String type, List<T> values,
			int[] indices, T insertedValue, MyArrayList<T> list) throws IOException {
		int size = values.size();
		int rounds = PRACTICE_TRIALS + MEASURED_ROUNDS;
		testTraversal(writer, name, type, values, list);

		// II. Random access. Save each result, then verify it after timing.
		Object[] found = new Object[indices.length];

		double totalNanos = 0;
		for (int round = 0; round < rounds; round++) {
			double start = System.nanoTime();

			for (int i = 0; i < indices.length; i++) {
				int index = indices[i];
				found[i] = list.get(index);
			}

			double elapsed = System.nanoTime() - start;
			for (int i = 0; i < indices.length; i++) {
				T expected = values.get(indices[i]);
				if (!expected.equals(found[i])) {
					throw new IOException(name + ": incorrect lookup");
				}
			}
			if (round >= PRACTICE_TRIALS) {
				totalNanos += elapsed;
			}
		}
		writeResult(writer, name, type, size, "Random lookup", indices.length, totalNanos);

		// III and IV. Each batch starts with exactly 'size' elements.
		for (String position : POSITIONS) {
			int[] insertAt = new int[CHANGES];
			int[] deleteAt = new int[CHANGES];

			fillIndices(size, position, insertAt, deleteAt);

			totalNanos = 0;
			for (int round = 0; round < rounds; round++) {
				double start = System.nanoTime();

				for (int index : insertAt) {
					list.add(index, insertedValue);
				}

				double elapsed = System.nanoTime() - start;

				// Undo in reverse order, outside the timer.
				for (int i = CHANGES - 1; i >= 0; i--) {
					T removed = list.remove(insertAt[i]);
					if (!insertedValue.equals(removed)) {
						throw new IOException(name + ": incorrect insertion");
					}
				}
				if (round >= PRACTICE_TRIALS) {
					totalNanos += elapsed;
				}
			}
			writeResult(writer, name, type, size, "Insert " + position, CHANGES, totalNanos);

			// Preallocate storage so saving removed values does not resize it.
			List<T> removedValues = new ArrayList<>(CHANGES);
			for (int i = 0; i < CHANGES; i++) {
				removedValues.add(null);
			}

			totalNanos = 0;
			for (int round = 0; round < rounds; round++) {
				double start = System.nanoTime();

				for (int i = 0; i < CHANGES; i++) {
					removedValues.set(i, list.remove(deleteAt[i]));
				}

				double elapsed = System.nanoTime() - start;

				// Restore the original values and order before the next run.
				for (int i = CHANGES - 1; i >= 0; i--) {
					list.add(deleteAt[i], removedValues.get(i));
				}
				if (round >= PRACTICE_TRIALS) {
					totalNanos += elapsed;
				}
			}
			writeResult(writer, name, type, size, "Delete " + position, CHANGES, totalNanos);
		}
	}

	/**
	 * METHOD: testCustomLinkedList Measures traversal, random lookup, insertion,
	 * and deletion times for a {@code SinglyLinkedList}. Calls the
	 * {@code testTraversal} method to time traversal and the {@code fillIndices}
	 * method to choose insertion and deletion indices at the beginning, middle, and
	 * end of the list. Uses {@code writeResult} to save timing results from the
	 * measured rounds.
	 *
	 * @param <T>:           the type of element stored in the list, such as Integer
	 *                       or String
	 * @param writer:        the writer used to save results to the CSV file
	 * @param name:          the name of the list implementation shown in the
	 *                       results
	 * @param type:          the element type label shown in the results
	 * @param values:        the original values in order, used to check lookup
	 *                       results
	 * @param indices:       the positions to read during the random lookup test
	 * @param insertedValue: the value added during each insertion
	 * @param list:          the SinglyLinkedTest to test, initially containing the
	 *                       same elements as {@code values} in the same order
	 * @throws IOException if writing the results fails or a correctness check fails
	 */
	private static <T> void testCustomLinkedList(BufferedWriter writer, String name, String type, List<T> values,
			int[] indices, T insertedValue, SinglyLinkedList<T> list) throws IOException {
		int size = values.size();
		int rounds = PRACTICE_TRIALS + MEASURED_ROUNDS;
		testTraversal(writer, name, type, values, list);

		// II. Random access. Save each result, then verify it after timing.
		Object[] found = new Object[indices.length];

		double totalNanos = 0;
		for (int round = 0; round < rounds; round++) {
			double start = System.nanoTime();

			for (int i = 0; i < indices.length; i++) {
				int index = indices[i];
				found[i] = list.get(index);
			}

			double elapsed = System.nanoTime() - start;
			for (int i = 0; i < indices.length; i++) {
				T expected = values.get(indices[i]);
				if (!expected.equals(found[i])) {
					throw new IOException(name + ": incorrect lookup");
				}
			}
			if (round >= PRACTICE_TRIALS) {
				totalNanos += elapsed;
			}
		}
		writeResult(writer, name, type, size, "Random lookup", indices.length, totalNanos);

		// III and IV. Each batch starts with exactly 'size' elements.
		for (String position : POSITIONS) {
			int[] insertAt = new int[CHANGES];
			int[] deleteAt = new int[CHANGES];

			fillIndices(size, position, insertAt, deleteAt);

			totalNanos = 0;
			for (int round = 0; round < rounds; round++) {
				double start = System.nanoTime();

				for (int index : insertAt) {
					list.add(index, insertedValue);
				}

				double elapsed = System.nanoTime() - start;

				// Undo in reverse order, outside the timer.
				for (int i = CHANGES - 1; i >= 0; i--) {
					T removed = list.remove(insertAt[i]);
					if (!insertedValue.equals(removed)) {
						throw new IOException(name + ": incorrect insertion");
					}
				}
				if (round >= PRACTICE_TRIALS) {
					totalNanos += elapsed;
				}
			}
			writeResult(writer, name, type, size, "Insert " + position, CHANGES, totalNanos);

			// Preallocate storage so saving removed values does not resize it.
			List<T> removedValues = new ArrayList<>(CHANGES);
			for (int i = 0; i < CHANGES; i++) {
				removedValues.add(null);
			}

			totalNanos = 0;
			for (int round = 0; round < rounds; round++) {
				double start = System.nanoTime();

				for (int i = 0; i < CHANGES; i++) {
					removedValues.set(i, list.remove(deleteAt[i]));
				}

				double elapsed = System.nanoTime() - start;

				// Restore the original values and order before the next run.
				for (int i = CHANGES - 1; i >= 0; i--) {
					list.add(deleteAt[i], removedValues.get(i));
				}
				if (round >= PRACTICE_TRIALS) {
					totalNanos += elapsed;
				}
			}
			writeResult(writer, name, type, size, "Delete " + position, CHANGES, totalNanos);
		}
	}

	/**
	 * METHOD: testListAPI Measures traversal, random lookup, insertion, and
	 * deletion times for a API Java {@code ArrayList} or {@code LinkedList}, one
	 * list per call. Calls {@code testTraversal} to measure traversal and
	 * {@code fillIndices} to calculate indices for insertions and deletions at the
	 * beginning, middle, and end of the list. After each timed batch of changes,
	 * the method restores the list to its original order. It calls
	 * {@code writeResult} to save timing results from the measured rounds to the
	 * CSV file.
	 *
	 * @param <T>:           the type of element stored in the list, such as Integer
	 *                       or String
	 * @param writer:        the writer used to save results to the CSV file
	 * @param name:          the list implementation label, such as "ArrayList" or
	 *                       "LinkedList"
	 * @param type:          the element type label written to the CSV file
	 * @param values:        the original values in order, used to check lookup
	 *                       results
	 * @param indices:       the positions to read during the random lookup test
	 * @param insertedValue: the value added during each insertion
	 * @param list:          the modifiable list to test, initially containing the
	 *                       same elements as {@code values} in the same order
	 * @throws IOException if writing a result fails or a correctness check fails
	 */

	private static <T> void testListAPI(BufferedWriter writer, String name, String type, List<T> values, int[] indices,
			T insertedValue, List<T> list) throws IOException {
		int size = values.size();
		int rounds = PRACTICE_TRIALS + MEASURED_ROUNDS;
		testTraversal(writer, name, type, values, list);

		// II. Random access. Save each result, then verify it after timing.
		List<T> found = new ArrayList<>();

		for (int i = 0; i < indices.length; i++) {
			found.add(null);
		}

		double totalNanos = 0;
		for (int round = 0; round < rounds; round++) {
			double start = System.nanoTime();

			for (int i = 0; i < indices.length; i++) {
				int index = indices[i];
				T value = list.get(index);
				found.set(i, value);
			}

			double elapsed = System.nanoTime() - start;
			for (int i = 0; i < indices.length; i++) {
				T expected = values.get(indices[i]);
				if (!expected.equals(found.get(i))) {
					throw new IOException(name + ": incorrect lookup");
				}
			}
			if (round >= PRACTICE_TRIALS) {
				totalNanos += elapsed;
			}
		}
		writeResult(writer, name, type, size, "Random lookup", indices.length, totalNanos);

		// III and IV. Each batch starts with exactly 'size' elements.
		for (String position : POSITIONS) {
			int[] insertAt = new int[CHANGES];
			int[] deleteAt = new int[CHANGES];

			fillIndices(size, position, insertAt, deleteAt);

			totalNanos = 0;
			for (int round = 0; round < rounds; round++) {
				double start = System.nanoTime();

				for (int index : insertAt) {
					list.add(index, insertedValue);
				}

				double elapsed = System.nanoTime() - start;

				// Undo in reverse order, outside the timer.
				for (int i = CHANGES - 1; i >= 0; i--) {
					T removed = list.remove(insertAt[i]);
					if (!insertedValue.equals(removed)) {
						throw new IOException(name + ": incorrect insertion");
					}
				}
				if (round >= PRACTICE_TRIALS) {
					totalNanos += elapsed;
				}
			}
			writeResult(writer, name, type, size, "Insert " + position, CHANGES, totalNanos);

			// Preallocate storage so saving removed values does not resize it.
			List<T> removedValues = new ArrayList<>(CHANGES);
			for (int i = 0; i < CHANGES; i++) {
				removedValues.add(null);
			}

			totalNanos = 0;
			for (int round = 0; round < rounds; round++) {
				double start = System.nanoTime();

				for (int i = 0; i < CHANGES; i++) {
					removedValues.set(i, list.remove(deleteAt[i]));
				}

				double elapsed = System.nanoTime() - start;

				// Restore the original values and order before the next run.
				for (int i = CHANGES - 1; i >= 0; i--) {
					list.add(deleteAt[i], removedValues.get(i));
				}
				if (round >= PRACTICE_TRIALS) {
					totalNanos += elapsed;
				}
			}
			writeResult(writer, name, type, size, "Delete " + position, CHANGES, totalNanos);
		}
	}

	/**
	 * METHOD: writeResult Calculates the average time per operation in nanoseconds
	 * across all measured rounds and writes the result as one row in the CSV file.
	 *
	 * @param writer:           the writer used to write the CSV row
	 * @param name:             the name of the list implementation tested
	 * @param type:             the element type label, such as "Integer" or
	 *                          "String"
	 * @param size:             the number of elements in the list at the start of
	 *                          the test
	 * @param operation:        the name of the operation tested, e.g. "Random
	 *                          lookup"
	 * @param operationsPerRun: the number of operations performed in one round
	 * @param totalNanos:       the total time in nanoseconds across all measures
	 *                          rounds
	 * @throws IOException if writing the row or its line break fails
	 */
	private static void writeResult(BufferedWriter writer, String name, String type, int size, String operation,
			int operationsPerRun, double totalNanos) throws IOException {

		int totalOperations = MEASURED_ROUNDS * operationsPerRun;
		double averageNanosPerOperation = (double) totalNanos / totalOperations;

		writer.write(name + "," + type + "," + size + "," + operation + "," + MEASURED_ROUNDS + "," + operationsPerRun
				+ "," + averageNanosPerOperation);
		writer.newLine();
	}
}