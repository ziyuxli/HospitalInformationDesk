# Hospital Information Desk

A JavaFX desktop application that provides an interactive indoor navigation and department query system for a multi-floor hospital.

## Features

- **Interactive floor map** — visualizes rooms, corridors, and facilities across 6 floors (B1, 1F–5F)
- **Department search** — search by name (Chinese or English) with O(log n) lookup via a Red-Black Tree
- **Shortest path navigation** — click any two departments to get the optimal walking route, computed by Dijkstra's algorithm through a realistic corridor graph
- **Multi-floor routing** — paths automatically route through elevators, escalators, or staircases between floors
- **Facility icons** — restrooms, elevators, escalators, staircases, emergency exits, and accessibility points are marked on every floor
- **Animated route highlight** — the computed path is drawn with a smooth animation on the canvas

## Screenshots

<table>
<tr>
<th>Floor Map (1F)</th>
<th>Same-floor Navigation</th>
</tr>

<tr>
<td><img src="visualization/f1.png" width="500"></td>
<td><img src="visualization/samefloor.png" width="500"></td>
</tr>

<tr>
<th>Multi-floor Navigation (3F)</th>
<th>Multi-floor Navigation (B1)</th>
</tr>

<tr>
<td><img src="visualization/multifloor_3f.png" width="500"></td>
<td><img src="visualization/multifloor_b1.png" width="500"></td>
</tr>
</table>

 

## Project Structure

```
HospitalInformationDesk/
├── src/
│   ├── HospitalInfoApp.java        # Main JavaFX application & UI
│   ├── HospitalDataInitializer.java # Department, room layout, and corridor graph data
│   ├── HospitalGraph.java          # Graph (adjacency list) + Dijkstra's algorithm
│   ├── RedBlackTree.java           # Red-Black Tree for O(log n) department lookup
│   ├── Department.java             # Department data model
│   └── FacilityNode.java           # Facility (elevator, restroom, etc.) data model
├── icon/                           # SVG & PNG icons for facilities
├── floorplan/                      # Reference floor plan HTML
├── out/                            # Compiled .class files
└── .vscode/launch.json             # VSCode launch configuration
```

## Data Structures & Algorithms

| Component | Implementation | Purpose |
|-----------|---------------|---------|
| Department index | Red-Black Tree | O(log n) insert and search by department ID |
| Floor graph | Adjacency list (`Map<String, Map<String, Integer>>`) | Weighted graph of corridor nodes |
| Pathfinding | Dijkstra's algorithm | Shortest path between any two rooms |
| Corridor rendering | Midpoint subdivision | Smoother path drawing on canvas |

## Floors & Departments

| Floor | Key Departments |
|-------|----------------|
| B1 | Radiology, CT, MRI, ER Surgery, Rehabilitation, GYN Treatment |
| 1F | Emergency, General Surgery, Orthopedics, Urology, Neurosurgery, Cardiovascular Surgery, Pharmacy, Registration |
| 2F | Neurology, Cardiology, Respiratory, Rheumatology, Hematology, Gastroenterology, Nephrology |
| 3F | GI Endoscopy, Ultrasound, Rehabilitation, Pain Management, ECG |
| 4F | Pediatrics, Gynecology, Obstetrics, Family Planning |
| 5F | ENT, Allergy, TCM, Acupuncture, GYN Endoscopy, VIP Clinic |

## Requirements

- Java 11+
- [JavaFX SDK 25.0.2](https://openjfx.io/) installed at `/usr/local/lib/javafx-sdk-25.0.2/`

## Running the Application

### Via VSCode

Open the project in VSCode with the Java Extension Pack installed, then use the **Run HospitalInfoApp** launch configuration (`.vscode/launch.json`).

### Via Command Line

```bash
# Compile
javac --module-path /usr/local/lib/javafx-sdk-25.0.2/lib \
      --add-modules javafx.controls,javafx.fxml \
      -d out src/*.java

# Run
java --module-path /usr/local/lib/javafx-sdk-25.0.2/lib \
     --add-modules javafx.controls,javafx.fxml \
     -cp out HospitalInfoApp
```

## Usage

1. Launch the application — the 1F floor map is shown by default.
2. Use the floor buttons at the top to switch between floors.
3. Click a room to select it as the **start** point (highlighted in green).
4. Click another room to select it as the **destination** (highlighted in red).
5. The shortest route is computed and animated on the map, with step-by-step directions shown in the side panel.
6. Use the search box to find a department by name and jump to its floor.


## License

This project is licensed under the MIT License - see the LICENSE file for details.