import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;
import java.util.function.IntFunction;

public class Experiments {

    private static final int[] SIZES = {10000, 50000, 100000, 300000, 500000};

    private static final int LOOKUPS = 100;
    private static final int CHANGES = 100;
    private static final int WARMUP_ROUNDS = 3;
    private static final int MEASURED_ROUNDS = 10;

    private enum Position {
    	BEGINNING, MIDDLE, END
    }

    @FunctionalInterface
    private interface IndexedAdd<T> {
        void add(int index, T value);
    }

    public static void main(String[] args) throws IOException {
        Path output = Paths.get("ArrayList_vs_LinkedList_results.csv").toAbsolutePath();

        try (BufferedWriter writer = Files.newBufferedWriter(output, StandardCharsets.UTF_8)) {
            writer.write("Implementation, Data type, Size, Operation, Measured runs, Operations per run, Mean nanos per operation");
            writer.newLine();

            for (int size : SIZES) {
                // Choose the same lookup positions for all lists of this size.
                Random random = new Random(42);
                int[] indices = new int[LOOKUPS];

                for (int i = 0; i < LOOKUPS; i++) {
                    indices[i] = random.nextInt(size);
                }

                // Create the values for the Integer and String tests.
                ArrayList<Integer> numbers = new ArrayList<>();
                ArrayList<String> words = new ArrayList<>();

                for (int i = 0; i < size; i++) {
                    numbers.add(i);
                    words.add("item-" + i);
                }

                testType(writer, size, "Integer", numbers, -1, indices);
                testType(writer, size, "String", words, "inserted-item", indices);

                writer.flush();
                System.out.println("Done " + size);
            }
        }

        System.out.println("Results CVS at " + output);
    }

    private static <T> void testType(
            BufferedWriter writer, int size, String type,
            ArrayList<T> value, T insertedValue, int[] indices)
            throws IOException {

        // Generate the data before timing. Each list gets the same values.
        List<T> values = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            values.add(value.get(i));
        }

        MyArrayList<T> myArray = new MyArrayList<>();
        for (int i = 0; i < size; i++) {
            myArray.add(i, values.get(i));
        }
        benchmark(writer, "MyArrayList", type, values, indices, insertedValue, myArray, myArray::get, myArray::add, myArray::remove);

        SinglyLinkedList<T> myLinked = new SinglyLinkedList<>();

        for (int i = size - 1; i >= 0; i--) {
            myLinked.add(0, values.get(i));
        }
        benchmark(writer, "SinglyLinkedList", type, values, indices, insertedValue, myLinked, myLinked::get, myLinked::add, myLinked::remove);

        ArrayList<T> javaArray = new ArrayList<>(values);
        benchmark(writer, "java.util.ArrayList", type, values, indices, insertedValue, javaArray, javaArray::get, javaArray::add, javaArray::remove);

        LinkedList<T> javaLinked = new LinkedList<>(values);
        benchmark(writer, "java.util.LinkedList", type, values, indices, insertedValue, javaLinked, javaLinked::get, javaLinked::add, javaLinked::remove);
    }

    private static <T> void benchmark(
            BufferedWriter writer, String name, String type, List<T> values,
            int[] indices, T insertedValue, Iterable<T> list, IntFunction<T> get,
            IndexedAdd<T> add, IntFunction<T> remove) throws IOException {

        int size = values.size();

        // Compute the expected traversal result outside the timed section.
        int expectedHash = 1;
        for (T value : values) {
            expectedHash = 31 * expectedHash + value.hashCode();
        }
        int rounds = WARMUP_ROUNDS + MEASURED_ROUNDS;

        // I. Sequential access. The for-each loop uses the list's iterator.
        long totalNanos = 0;
        for (int round = 0; round < rounds; round++) {
            int hash = 1;
            long start = System.nanoTime();

            for (T value : list) {
                hash = 31 * hash + value.hashCode();
            }

            long elapsed = System.nanoTime() - start;
            if (hash != expectedHash) {
                throw new AssertionError(name + ": incorrect traversal");
            }
            if (round >= WARMUP_ROUNDS) {
                totalNanos += elapsed;
            }
        }
        writeResult(writer, name, type, size, "Traversal", size, totalNanos);

        // II. Random access. Save each result, then verify it after timing.
        Object[] found = new Object[indices.length];

        totalNanos = 0;
        for (int round = 0; round < rounds; round++) {
           long start = System.nanoTime();

            for (int i = 0; i < indices.length; i++) {
                found[i] = get.apply(indices[i]);
            }

            long elapsed = System.nanoTime() - start;
            for (int i = 0; i < indices.length; i++) {
                if (!Objects.equals(found[i], values.get(indices[i]))) {
                    throw new AssertionError(name + ": incorrect lookup");
                }
            }
            if (round >= WARMUP_ROUNDS) {
                totalNanos += elapsed;
            }
        }
        writeResult(writer, name, type, size, "Random lookup", indices.length, totalNanos);

        // III and IV. Each batch starts with exactly 'size' elements.
        for (Position position : Position.values()) {
            int[] insertAt = new int[CHANGES];
            int[] deleteAt = new int[CHANGES];

            for (int i = 0; i < CHANGES; i++) {
                int growingSize = size + i;
                int shrinkingSize = size - i;

                switch (position) {
                    case BEGINNING:
                        insertAt[i] = 0;
                        deleteAt[i] = 0;
                        break;
                    case MIDDLE:
                        insertAt[i] = growingSize / 2;
                        deleteAt[i] = shrinkingSize / 2;
                        break;
                    case END:
                        insertAt[i] = growingSize;       // Append.
                        deleteAt[i] = shrinkingSize - 1; // Last valid index.
                        break;
                }
            }

            totalNanos = 0;
            for (int round = 0; round < rounds; round++) {
                long start = System.nanoTime();

                for (int index : insertAt) {
                    add.add(index, insertedValue);
                }

                long elapsed = System.nanoTime() - start;

                // Undo in reverse order, outside the timer.
                for (int i = CHANGES - 1; i >= 0; i--) {
                    T removed = remove.apply(insertAt[i]);
                    if (!Objects.equals(removed, insertedValue)) {
                        throw new AssertionError(name + ": incorrect insertion");
                    }
                }
                if (round >= WARMUP_ROUNDS) {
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
                long start = System.nanoTime();

                for (int i = 0; i < CHANGES; i++) {
                    removedValues.set(i, remove.apply(deleteAt[i]));
                }

                long elapsed = System.nanoTime() - start;

                // Restore the original values and order before the next run.
                for (int i = CHANGES - 1; i >= 0; i--) {
                    add.add(deleteAt[i], removedValues.get(i));
                }
                if (round >= WARMUP_ROUNDS) {
                    totalNanos += elapsed;
                }
            }
            writeResult(writer, name, type, size, "Delete " + position, CHANGES, totalNanos);
        }
    }

    private static void writeResult(BufferedWriter writer, String name, String type, int size,
            String operation, int operationsPerRun, long totalNanos) throws IOException {

    	int totalOperations = MEASURED_ROUNDS * operationsPerRun;
    	double averageNanosPerOperation = (double) totalNanos / totalOperations;

        writer.write(String.format(Locale.ROOT, "%s,%s,%d,%s,%d,%d,%.3f",
                name, type, size, operation, MEASURED_ROUNDS,
                operationsPerRun, averageNanosPerOperation));
        writer.newLine();
    }
}