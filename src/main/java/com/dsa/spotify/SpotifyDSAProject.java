package com.dsa.spotify;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * DSA project: six sorting algorithms + Binary Search + BST search.
 * Sort key: popularity (integer column in the supplied Spotify tracks dataset).
 */
public class SpotifyDSAProject {
    private static final String INPUT = "data/spotify_tracks.csv";
    private static final String OUTPUT = "output";
    // O(n^2) algorithms are deliberately capped by default to avoid an impractically
    // long run on 114,000 records. Pass --full-quadratic to override.
    private static final int DEFAULT_QUADRATIC_LIMIT = 3000;

    static class Track {
        String[] fields;
        int popularity;
        Track(String[] fields, int popularity) {
            this.fields = fields;
            this.popularity = popularity;
        }
    }

    interface Sorter { void sort(Track[] a); }

    public static void main(String[] args) throws Exception {
        boolean fullQuadratic = Arrays.asList(args).contains("--full-quadratic");
        int limit = DEFAULT_QUADRATIC_LIMIT;
        for (String arg : args) {
            if (arg.startsWith("--quadratic-limit=")) {
                limit = Integer.parseInt(arg.substring("--quadratic-limit=".length()));
            }
        }

        List<String[]> csv = readCsv(Paths.get(INPUT));
        if (csv.size() < 2) throw new IllegalStateException("CSV has no data rows.");
        String[] header = csv.get(0);
        int popularityIndex = indexOf(header, "popularity");
        if (popularityIndex < 0) throw new IllegalStateException("Required numeric column 'popularity' not found.");

        List<Track> all = new ArrayList<>();
        for (int i = 1; i < csv.size(); i++) {
            String[] row = csv.get(i);
            if (row.length <= popularityIndex) continue;
            try {
                all.add(new Track(row, Integer.parseInt(row[popularityIndex].trim())));
            } catch (NumberFormatException ignored) {
                // Skip rows with a missing/non-integer sort key.
            }
        }

        Files.createDirectories(Paths.get(OUTPUT));
        System.out.println("Dataset: " + INPUT);
        System.out.println("Rows loaded: " + all.size());
        System.out.println("Columns: " + header.length);
        System.out.println("Sort/search key: popularity (integer)");
        System.out.println();

        String[] names = {"Bubble Sort", "Selection Sort", "Insertion Sort",
                          "Merge Sort", "Quick Sort", "Heap Sort"};
        Sorter[] sorters = {
            SpotifyDSAProject::bubbleSort,
            SpotifyDSAProject::selectionSort,
            SpotifyDSAProject::insertionSort,
            SpotifyDSAProject::mergeSort,
            SpotifyDSAProject::quickSort,
            SpotifyDSAProject::heapSort
        };

        List<Track> searchData = null;
        for (int i = 0; i < sorters.length; i++) {
            boolean quadratic = i < 3;
            int count = (quadratic && !fullQuadratic) ? Math.min(limit, all.size()) : all.size();
            Track[] work = all.subList(0, count).toArray(new Track[0]);
            long start = System.nanoTime();
            sorters[i].sort(work);
            long elapsed = System.nanoTime() - start;
            writeCsv(Paths.get(OUTPUT, fileName(names[i])), header, work);
            System.out.printf(Locale.US, "%-16s %10.3f ms | rows=%d%s%n",
                    names[i] + ":", elapsed / 1_000_000.0, count,
                    (quadratic && !fullQuadratic) ? " (safe default sample)" : "");
            if (i == 3) searchData = Arrays.asList(work);
        }

        if (searchData == null) throw new IllegalStateException("Merge sort output unavailable.");
        int target = searchData.get(searchData.size() / 2).popularity;

        long bsStart = System.nanoTime();
        int binaryIndex = binarySearch(searchData, target);
        long bsTime = System.nanoTime() - bsStart;

        long bstBuildStart = System.nanoTime();
        BST bst = new BST();
        for (Track t : all) bst.insert(t.popularity);
        long bstBuildTime = System.nanoTime() - bstBuildStart;
        long bstSearchStart = System.nanoTime();
        boolean found = bst.search(target);
        long bstSearchTime = System.nanoTime() - bstSearchStart;

        System.out.println();
        System.out.println("Search target popularity: " + target);
        System.out.printf(Locale.US, "Binary Search: index=%d, found=%s, search time=%.3f ms%n",
                binaryIndex, binaryIndex >= 0, bsTime / 1_000_000.0);
        System.out.printf(Locale.US, "BST Search: found=%s, build time=%.3f ms, search time=%.3f ms%n",
                found, bstBuildTime / 1_000_000.0, bstSearchTime / 1_000_000.0);
        System.out.println("Sorted CSV files saved in: " + OUTPUT);
        System.out.println("Note: binary search uses the full Merge Sort output; BST is built from all loaded rows.");
    }

    private static int indexOf(String[] a, String value) {
        for (int i = 0; i < a.length; i++) if (a[i].trim().equalsIgnoreCase(value)) return i;
        return -1;
    }

    // CSV reader supporting quoted fields and escaped quotes.
    static List<String[]> readCsv(Path path) throws IOException {
        List<String[]> rows = new ArrayList<>();
        try (BufferedReader br = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = br.readLine()) != null) rows.add(parseCsvLine(line));
        }
        return rows;
    }

    static String[] parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cell.append('"'); i++;
                } else quoted = !quoted;
            } else if (c == ',' && !quoted) {
                values.add(cell.toString()); cell.setLength(0);
            } else cell.append(c);
        }
        values.add(cell.toString());
        return values.toArray(new String[0]);
    }

    static void writeCsv(Path path, String[] header, Track[] rows) throws IOException {
        try (BufferedWriter bw = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            writeCsvRow(bw, header);
            for (Track t : rows) writeCsvRow(bw, t.fields);
        }
    }

    static void writeCsvRow(BufferedWriter bw, String[] row) throws IOException {
        for (int i = 0; i < row.length; i++) {
            if (i > 0) bw.write(',');
            String s = row[i] == null ? "" : row[i];
            if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
                bw.write('"'); bw.write(s.replace("\"", "\"\"")); bw.write('"');
            } else bw.write(s);
        }
        bw.newLine();
    }

    static boolean less(Track a, Track b) { return a.popularity < b.popularity; }

    static void bubbleSort(Track[] a) {
        for (int i = 0; i < a.length - 1; i++) {
            boolean changed = false;
            for (int j = 0; j < a.length - i - 1; j++) {
                if (a[j].popularity > a[j + 1].popularity) {
                    Track t = a[j]; a[j] = a[j + 1]; a[j + 1] = t; changed = true;
                }
            }
            if (!changed) break;
        }
    }

    static void selectionSort(Track[] a) {
        for (int i = 0; i < a.length - 1; i++) {
            int min = i;
            for (int j = i + 1; j < a.length; j++)
                if (less(a[j], a[min])) min = j;
            Track t = a[i]; a[i] = a[min]; a[min] = t;
        }
    }

    static void insertionSort(Track[] a) {
        for (int i = 1; i < a.length; i++) {
            Track key = a[i]; int j = i - 1;
            while (j >= 0 && a[j].popularity > key.popularity) {
                a[j + 1] = a[j]; j--;
            }
            a[j + 1] = key;
        }
    }

    static void mergeSort(Track[] a) {
        Track[] temp = new Track[a.length];
        mergeSort(a, temp, 0, a.length - 1);
    }
    static void mergeSort(Track[] a, Track[] temp, int left, int right) {
        if (left >= right) return;
        int mid = left + (right - left) / 2;
        mergeSort(a, temp, left, mid);
        mergeSort(a, temp, mid + 1, right);
        int i = left, j = mid + 1, k = left;
        while (i <= mid && j <= right)
            temp[k++] = a[i].popularity <= a[j].popularity ? a[i++] : a[j++];
        while (i <= mid) temp[k++] = a[i++];
        while (j <= right) temp[k++] = a[j++];
        for (i = left; i <= right; i++) a[i] = temp[i];
    }

    static void quickSort(Track[] a) { quickSort(a, 0, a.length - 1); }
    static void quickSort(Track[] a, int low, int high) {
        if (low >= high) return;
        int i = low, j = high;
        int pivot = a[low + (high - low) / 2].popularity;
        while (i <= j) {
            while (a[i].popularity < pivot) i++;
            while (a[j].popularity > pivot) j--;
            if (i <= j) {
                Track t = a[i]; a[i] = a[j]; a[j] = t; i++; j--;
            }
        }
        if (low < j) quickSort(a, low, j);
        if (i < high) quickSort(a, i, high);
    }

    static void heapSort(Track[] a) {
        int n = a.length;
        for (int i = n / 2 - 1; i >= 0; i--) heapify(a, n, i);
        for (int i = n - 1; i > 0; i--) {
            Track t = a[0]; a[0] = a[i]; a[i] = t;
            heapify(a, i, 0);
        }
    }
    static void heapify(Track[] a, int n, int root) {
        int largest = root, left = 2 * root + 1, right = 2 * root + 2;
        if (left < n && a[left].popularity > a[largest].popularity) largest = left;
        if (right < n && a[right].popularity > a[largest].popularity) largest = right;
        if (largest != root) {
            Track t = a[root]; a[root] = a[largest]; a[largest] = t;
            heapify(a, n, largest);
        }
    }

    static int binarySearch(List<Track> a, int target) {
        int low = 0, high = a.size() - 1;
        while (low <= high) {
            int mid = low + (high - low) / 2;
            int value = a.get(mid).popularity;
            if (value == target) return mid;
            if (value < target) low = mid + 1; else high = mid - 1;
        }
        return -1;
    }

    static class BST {
        static class Node { int key; Node left, right; Node(int key) { this.key = key; } }
        Node root;
        void insert(int key) { root = insert(root, key); }
        Node insert(Node node, int key) {
            if (node == null) return new Node(key);
            if (key < node.key) node.left = insert(node.left, key);
            else if (key > node.key) node.right = insert(node.right, key);
            return node; // Duplicate popularity values are stored once.
        }
        boolean search(int key) {
            Node current = root;
            while (current != null) {
                if (key == current.key) return true;
                current = key < current.key ? current.left : current.right;
            }
            return false;
        }
    }

    static String fileName(String name) {
        return name.toLowerCase(Locale.ROOT).replace(' ', '_') + ".csv";
    }
}
