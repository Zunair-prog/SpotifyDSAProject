# Spotify Dataset — DSA Sorting & Searching Project

## Dataset inspection
- File: `data/spotify_tracks.csv`
- Records: **114,000** (header excluded)
- Columns: **21**
- Numeric integer sort/search column: **`popularity`**
- Other integer columns include `duration_ms`, `key`, `mode`, and `time_signature`.
- This is a Spotify tracks dataset, not an e-commerce dataset.

The supplied course brief requires six sorting algorithms, sorted CSV outputs, Binary Search, BST Search, timings, and a comparison report. This project implements those items.

## Requirements
- Java JDK 17 or later
- No external libraries required

## Run (Windows PowerShell)
Open PowerShell in the `SpotifyDSAProject` folder:

```powershell
javac -encoding UTF-8 -d out src\main\java\com\dsa\spotify\SpotifyDSAProject.java
java -cp out com.dsa.spotify.SpotifyDSAProject
```

On macOS/Linux, replace the compile command path separators with `/` if needed.

## Algorithms included
1. Bubble Sort
2. Selection Sort
3. Insertion Sort
4. Merge Sort
5. Quick Sort
6. Heap Sort
7. Binary Search (uses sorted Merge Sort data)
8. Binary Search Tree (BST) insertion and search

All algorithms sort complete CSV records by the integer `popularity` value, preserving the other columns.

## Important performance note
Bubble, Selection, and Insertion Sort have **O(n²)** time complexity. Running them on all 114,000 rows can take a very long time. To keep the first run practical, the program uses the first **3,000 records** for those three algorithms by default. Merge, Quick, and Heap Sort process all 114,000 records.

To increase the quadratic-sort sample, for example to 5,000 rows:

```powershell
java -cp out com.dsa.spotify.SpotifyDSAProject --quadratic-limit=5000
```

To run all three quadratic algorithms on the full dataset (may take a very long time):

```powershell
java -cp out com.dsa.spotify.SpotifyDSAProject --full-quadratic
```

The output CSV names indicate the algorithm. Check the console `rows=` value when recording results. Do not compare timings as if they used the same number of rows unless they did.

## Output
Generated files are written to `output/`:
- `bubble_sort.csv`
- `selection_sort.csv`
- `insertion_sort.csv`
- `merge_sort.csv`
- `quick_sort.csv`
- `heap_sort.csv`

The console prints execution times and search results. Search target is selected from the middle of the sorted Merge Sort result. Binary Search measures search time on the already-loaded sorted list. BST reports build time separately from search time.

## Project structure
```text
SpotifyDSAProject/
├── data/
│   └── spotify_tracks.csv
├── output/
├── src/main/java/com/dsa/spotify/
│   └── SpotifyDSAProject.java
└── README.md
```

## Report template
Record the actual timings from your own laptop; timings vary by CPU, Java version, and background processes.

| Algorithm | Rows sorted | Time (ms) |
|---|---:|---:|
| Bubble Sort | 3,000 (default) | Fill after run |
| Selection Sort | 3,000 (default) | Fill after run |
| Insertion Sort | 3,000 (default) | Fill after run |
| Merge Sort | 114,000 | Fill after run |
| Quick Sort | 114,000 | Fill after run |
| Heap Sort | 114,000 | Fill after run |

### Expected observations (theory, not measured results)
- Bubble, Selection, and Insertion Sort are O(n²), so they scale poorly on large inputs.
- Merge Sort and Heap Sort are O(n log n).
- Quick Sort is O(n log n) on average, but O(n²) in the worst case.
- Binary Search is O(log n) and requires sorted data.
- BST search is O(log n) on a reasonably balanced tree, but can be O(n) in the worst case. This implementation inserts dataset values in original order, so its actual shape depends on that order.

## Dataset verification
The CSV header contains 21 fields, including `popularity` as an integer column. The project loads the CSV directly and does not alter the original dataset.
