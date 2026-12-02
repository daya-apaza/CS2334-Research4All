import java.io.BufferedWriter;
import java.io.IOException;
import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class Experiments {

    private static final int[] SIZES = {10000, 50000, 100000, 300000, 500000};

    private static final int LOOKUPS = 100;
    private static final int CHANGES = 100;
    private static final int WARMUP_ROUNDS = 3;
    private static final int MEASURED_ROUNDS = 10;

    private static final String[] POSITIONS = {"BEGINNING", "MIDDLE", "END"};

    public static void main(String[] args) throws IOException {
        File output = new File("ArrayList_vs_LinkedList_results.csv");

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(output))) {
            writer.write("Implementation, Data type, Size, Operation, Measured runs, Operations per run, Mean nanos per operation");
            writer.newLine();

            for (int size : SIZES) {
                // Choose the same lookup positions for all lists of this size.
                int[] indices = new int[LOOKUPS];

                for (int i = 0; i < LOOKUPS; i++) {
                    indices[i] = (int) (Math.random() * size);
                }

                // Create the values for the Integer and String tests.
                ArrayList<Integer> numbers = new ArrayList<>();
                ArrayList<String> words = new ArrayList<>();

                for (int i = 0; i < size; i++) {
                    numbers.add(i);
                    words.add("item-" + i);
                }

                testType(writer, "Integer", numbers, -1, indices);
                testType(writer, "String", words, "inserted-item", indices);

                System.out.println("Done " + size);
            }
        }

        System.out.println("CSV saved to " + output.getAbsolutePath());
    }

    private static <T> void testType(
            BufferedWriter writer, String type,
            ArrayList<T> values, T insertedValue, int[] indices)
            throws IOException {

        int size = values.size();

        MyArrayList<T> myArray = new MyArrayList<>();
        for (int i = 0; i < size; i++) {
            myArray.add(i, values.get(i));
        }
        testList(writer, "MyArrayList", type, values, indices, insertedValue, myArray);

        SinglyLinkedList<T> myLinked = new SinglyLinkedList<>();

        for (int i = size - 1; i >= 0; i--) {
            myLinked.add(0, values.get(i));
        }
        testList(writer, "SinglyLinkedList", type, values, indices, insertedValue, myLinked);

        ArrayList<T> javaArray = new ArrayList<>(values);
        testList(writer, "java.util.ArrayList", type, values, indices, insertedValue, javaArray);

        LinkedList<T> javaLinked = new LinkedList<>(values);
        testList(writer, "java.util.LinkedList", type, values, indices, insertedValue, javaLinked);
    }

    private static <T> void testTraversal(BufferedWriter writer, String name, String type,
            List<T> values, Iterable<T> list) throws IOException {
        // Compute the expected traversal result outside the timed section.
        int expectedHash = 1;
        for (T value : values) {
            expectedHash = 31 * expectedHash + value.hashCode();
        }

        // I. Sequential access. The for-each loop uses the list's iterator.
        long totalNanos = 0;
        for (int round = 0; round < WARMUP_ROUNDS + MEASURED_ROUNDS; round++) {
            int hash = 1;
            long start = System.nanoTime();

            for (T value : list) {
                hash = 31 * hash + value.hashCode();
            }

            long elapsed = System.nanoTime() - start;
            if (hash != expectedHash) {
                throw new IOException(name + ": incorrect traversal");
            }
            if (round >= WARMUP_ROUNDS) {
                totalNanos += elapsed;
            }
        }
        writeResult(writer, name, type, values.size(), "Traversal", values.size(), totalNanos);
    }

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
                    insertAt[i] = growingSize;       // Append.
                    deleteAt[i] = shrinkingSize - 1; // Last valid index.
                    break;
            }
        }
    }

    private static <T> void testList(BufferedWriter writer, String name, String type,
            List<T> values, int[] indices, T insertedValue, MyArrayList<T> list) throws IOException {
        int size = values.size();
        int rounds = WARMUP_ROUNDS + MEASURED_ROUNDS;
        testTraversal(writer, name, type, values, list);

        // II. Random access. Save each result, then verify it after timing.
        Object[] found = new Object[indices.length];

        long totalNanos = 0;
        for (int round = 0; round < rounds; round++) {
            long start = System.nanoTime();

            for (int i = 0; i < indices.length; i++) {
                int index = indices[i];
                found[i] = list.get(index);
            }

            long elapsed = System.nanoTime() - start;
            for (int i = 0; i < indices.length; i++) {
                T expected = values.get(indices[i]);
                if (!expected.equals(found[i])) {
                    throw new IOException(name + ": incorrect lookup");
                }
            }
            if (round >= WARMUP_ROUNDS) {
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
                long start = System.nanoTime();

                for (int index : insertAt) {
                    list.add(index, insertedValue);
                }

                long elapsed = System.nanoTime() - start;

                // Undo in reverse order, outside the timer.
                for (int i = CHANGES - 1; i >= 0; i--) {
                    T removed = list.remove(insertAt[i]);
                    if (!insertedValue.equals(removed)) {
                        throw new IOException(name + ": incorrect insertion");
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
                    removedValues.set(i, list.remove(deleteAt[i]));
                }

                long elapsed = System.nanoTime() - start;

                // Restore the original values and order before the next run.
                for (int i = CHANGES - 1; i >= 0; i--) {
                    list.add(deleteAt[i], removedValues.get(i));
                }
                if (round >= WARMUP_ROUNDS) {
                    totalNanos += elapsed;
                }
            }
            writeResult(writer, name, type, size, "Delete " + position, CHANGES, totalNanos);
        }
    }

    private static <T> void testList(BufferedWriter writer, String name, String type,
            List<T> values, int[] indices, T insertedValue, SinglyLinkedList<T> list) throws IOException {
        int size = values.size();
        int rounds = WARMUP_ROUNDS + MEASURED_ROUNDS;
        testTraversal(writer, name, type, values, list);

        // II. Random access. Save each result, then verify it after timing.
        Object[] found = new Object[indices.length];

        long totalNanos = 0;
        for (int round = 0; round < rounds; round++) {
            long start = System.nanoTime();

            for (int i = 0; i < indices.length; i++) {
                int index = indices[i];
                found[i] = list.get(index);
            }

            long elapsed = System.nanoTime() - start;
            for (int i = 0; i < indices.length; i++) {
                T expected = values.get(indices[i]);
                if (!expected.equals(found[i])) {
                    throw new IOException(name + ": incorrect lookup");
                }
            }
            if (round >= WARMUP_ROUNDS) {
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
                long start = System.nanoTime();

                for (int index : insertAt) {
                    list.add(index, insertedValue);
                }

                long elapsed = System.nanoTime() - start;

                // Undo in reverse order, outside the timer.
                for (int i = CHANGES - 1; i >= 0; i--) {
                    T removed = list.remove(insertAt[i]);
                    if (!insertedValue.equals(removed)) {
                        throw new IOException(name + ": incorrect insertion");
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
                    removedValues.set(i, list.remove(deleteAt[i]));
                }

                long elapsed = System.nanoTime() - start;

                // Restore the original values and order before the next run.
                for (int i = CHANGES - 1; i >= 0; i--) {
                    list.add(deleteAt[i], removedValues.get(i));
                }
                if (round >= WARMUP_ROUNDS) {
                    totalNanos += elapsed;
                }
            }
            writeResult(writer, name, type, size, "Delete " + position, CHANGES, totalNanos);
        }
    }

    private static <T> void testList(BufferedWriter writer, String name, String type,
            List<T> values, int[] indices, T insertedValue, List<T> list) throws IOException {
        int size = values.size();
        int rounds = WARMUP_ROUNDS + MEASURED_ROUNDS;
        testTraversal(writer, name, type, values, list);

        // II. Random access. Save each result, then verify it after timing.
        Object[] found = new Object[indices.length];

        long totalNanos = 0;
        for (int round = 0; round < rounds; round++) {
            long start = System.nanoTime();

            for (int i = 0; i < indices.length; i++) {
                int index = indices[i];
                found[i] = list.get(index);
            }

            long elapsed = System.nanoTime() - start;
            for (int i = 0; i < indices.length; i++) {
                T expected = values.get(indices[i]);
                if (!expected.equals(found[i])) {
                    throw new IOException(name + ": incorrect lookup");
                }
            }
            if (round >= WARMUP_ROUNDS) {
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
                long start = System.nanoTime();

                for (int index : insertAt) {
                    list.add(index, insertedValue);
                }

                long elapsed = System.nanoTime() - start;

                // Undo in reverse order, outside the timer.
                for (int i = CHANGES - 1; i >= 0; i--) {
                    T removed = list.remove(insertAt[i]);
                    if (!insertedValue.equals(removed)) {
                        throw new IOException(name + ": incorrect insertion");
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
                    removedValues.set(i, list.remove(deleteAt[i]));
                }

                long elapsed = System.nanoTime() - start;

                // Restore the original values and order before the next run.
                for (int i = CHANGES - 1; i >= 0; i--) {
                    list.add(deleteAt[i], removedValues.get(i));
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

        writer.write(name + "," + type + "," + size + "," + operation + ","
                + MEASURED_ROUNDS + "," + operationsPerRun + "," + averageNanosPerOperation);
        writer.newLine();
    }
}