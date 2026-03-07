import javafx.animation.*;
import javafx.application.Application;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.canvas.*;
import javafx.scene.control.*;
import javafx.scene.effect.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.shape.*;
import javafx.scene.text.*;
import javafx.stage.*;
import javafx.util.Duration;
import java.io.File;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class HospitalInfoApp extends Application {

    private RedBlackTree rbt = new RedBlackTree();

    // Each dept room: [x, y, width, height]
    private Map<String, double[]> rooms = new LinkedHashMap<>();
    private Map<String, Point2D> roomDoors = new HashMap<>();
    private Map<String, String> roomDoorCorridorNode = new HashMap<>();
    // Which floor each dept belongs to
    private Map<String, String> deptFloor = new HashMap<>();
    // Corridor graph for realistic navigation
    private Map<String, Point2D> navNodePoints = new HashMap<>();
    private Map<String, String> navNodeFloor = new HashMap<>();
    private Map<String, Map<String, Integer>> navAdj = new HashMap<>();
    private Map<String, List<String[]>> floorCorridorSegments = new HashMap<>();
    private Map<String, List<FacilityNode>> facilitiesByFloor = new HashMap<>();

    private Map<String, Shape> roomShapes = new HashMap<>();
    private Map<String, StackPane> roomViews = new HashMap<>();

    private String currentFloor = "1F";
    private String selectedFrom = null, selectedTo = null, lastSelected = null;
    private List<String> currentNavPath = new ArrayList<>();

    private Pane mapPane;
    private Canvas edgeCanvas, bgCanvas;
    private Label statusLabel, clockLabel;
    private VBox deptInfoBox, pathInfoBox;
    private HBox fromRow, toRow;
    private ScrollPane mapScroll;

    // Language toggle (true = English, false = Chinese)
    private boolean isEnglish = true;
    // Stored label refs for language switching
    private Label headerTitleLabel;
    private Label sidebarHeaderLabel;
    private TextField searchField;
    private Label sysOnlineLabel;
    private Label secDeptInfoLbl, secNavLbl;
    private Button btnSetFrom, btnSetTo, btnGo, btnReset;
    private Button langToggleBtn;

    // Color palette — clinical teal/slate
    static final String BG        = "#03101e";
    static final String PANEL     = "#061525";
    static final String CARD      = "#091d30";
    static final String WALL      = "#0a2540";
    static final String CORRIDOR  = "#07192c";
    static final String TEAL      = "#00bcd4";
    static final String BLUE      = "#1e88e5";
    static final String GREEN     = "#00c853";
    static final String ORANGE    = "#ff6f00";
    static final String RED_C     = "#e53935";
    static final String YELLOW    = "#ffd600";
    static final String PINK      = "#e91e8c";
    static final String LAVENDER  = "#7c4dff";
    static final String TXT       = "#cce8f4";
    static final String TXT2      = "#4a8aaa";

    // category -> fill color (muted, room-like)
    private static final Map<String, String[]> CAT = Map.ofEntries(
        Map.entry("emergency", new String[]{"#3a0a0a", RED_C}),
        Map.entry("surgery",   new String[]{"#1a1a08", ORANGE}),
        Map.entry("internal",  new String[]{"#071830", BLUE}),
        Map.entry("imaging",   new String[]{"#1a1800", YELLOW}),
        Map.entry("pharmacy",  new String[]{"#001a08", GREEN}),
        Map.entry("women",     new String[]{"#1a0018", PINK}),
        Map.entry("children",  new String[]{"#001a10", "#69f0ae"}),
        Map.entry("facility",  new String[]{"#0d1520", TXT2}),
        Map.entry("restroom",  new String[]{"#071a1a", "#4dd0e1"}),
        Map.entry("other",     new String[]{"#0a1828", TEAL})
    );
    private static final Map<String, String> FACILITY_ICON = Map.of(
        "elevator", "../icon/elevator.png",
        "restroom", "../icon/restroom.png",
        "exit", "../icon/exit.png",
        "staircase", "../icon/staircase.png",
        "escalator", "../icon/escalator.png",
        "unaccessibility", "../icon/unaccessibility.png"
    );
    private static final double MAP_W = 900;
    private static final double MAP_H = 700;
    private static final double SCALE_X = 1.00;
    private static final double SCALE_Y = 1.00;
    private static final double OFFSET_X = 0;
    private static final double OFFSET_Y = 0;

    @Override
    public void start(Stage stage) {
        initData();

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color:" + BG + ";");
        root.setTop(buildHeader());
        root.setLeft(buildSidebar());
        root.setCenter(buildMapArea());
        root.setRight(buildInfoPanel());
        root.setBottom(buildStatusBar());

        Scene scene = new Scene(root, 1560, 920);
        scene.getStylesheets().add("data:text/css," + css());
        stage.setTitle("Hospital · Smart Hospital Navigation");
        stage.setScene(scene);
        stage.show();

        startClock();
        switchFloor("1F");
    }

    // ═══════════════════════════════════════════════════════════════
    //  DATA — rooms defined as [x, y, w, h]
    // ═══════════════════════════════════════════════════════════════
    private void initData() {
        HospitalDataInitializer.initAll(
            rbt,
            rooms,
            roomDoors,
            roomDoorCorridorNode,
            deptFloor,
            navNodePoints,
            navNodeFloor,
            navAdj,
            floorCorridorSegments,
            facilitiesByFloor,
            SCALE_X,
            SCALE_Y,
            OFFSET_X,
            OFFSET_Y
        );
    }

    private List<String> findNavPath(String source, String target) {
        if (!navAdj.containsKey(source) || !navAdj.containsKey(target)) return Collections.emptyList();

        Map<String, Integer> dist = new HashMap<>();
        Map<String, String> prev = new HashMap<>();
        Set<String> visited = new HashSet<>();
        PriorityQueue<String> pq = new PriorityQueue<>(Comparator.comparingInt(dist::get));

        for (String n : navAdj.keySet()) dist.put(n, Integer.MAX_VALUE);
        dist.put(source, 0);
        pq.add(source);

        while (!pq.isEmpty()) {
            String u = pq.poll();
            if (!visited.add(u)) continue;
            if (u.equals(target)) break;

            for (Map.Entry<String, Integer> e : navAdj.getOrDefault(u, Collections.emptyMap()).entrySet()) {
                String v = e.getKey();
                int nd = dist.get(u) + e.getValue();
                if (nd < dist.getOrDefault(v, Integer.MAX_VALUE)) {
                    dist.put(v, nd);
                    prev.put(v, u);
                    pq.add(v);
                }
            }
        }

        if (!source.equals(target) && !prev.containsKey(target)) return Collections.emptyList();
        LinkedList<String> path = new LinkedList<>();
        for (String at = target; at != null; at = prev.get(at)) {
            path.addFirst(at);
            if (at.equals(source)) break;
        }
        return path;
    }

    private int navPathDistance(List<String> path) {
        if (path == null || path.size() < 2) return 0;
        int total = 0;
        for (int i = 0; i < path.size() - 1; i++) {
            String a = path.get(i), b = path.get(i + 1);
            total += navAdj.getOrDefault(a, Collections.emptyMap()).getOrDefault(b, 0);
        }
        return total;
    }

    // ═══════════════════════════════════════════════════════════════
    //  HEADER
    // ═══════════════════════════════════════════════════════════════
    private Node buildHeader() {
        HBox bar = new HBox();
        bar.setPadding(new Insets(0, 28, 0, 22));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPrefHeight(64);
        bar.setStyle(
            "-fx-background-color:linear-gradient(to right,#03101e,#071f38,#03101e);" +
            "-fx-border-color:" + TEAL + "; -fx-border-width:0 0 1 0;"
        );

        VBox t = new VBox(1);
        headerTitleLabel = new Label(L("医院  门诊楼导航", "Outpatient Navigation"));
        headerTitleLabel.setStyle("-fx-font-family:'PingFang SC'; -fx-font-size:19px; -fx-font-weight:bold; -fx-text-fill:" + TXT + ";");
        Label su = new Label("THE FIRST AFFILIATED HOSPITAL OF XXX  ·  OUTPATIENT NAVIGATION");
        su.setStyle("-fx-font-size:9px; -fx-text-fill:" + TXT2 + "; -fx-letter-spacing:2px;");
        t.getChildren().addAll(headerTitleLabel, su);

        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);

        // Language toggle button
        langToggleBtn = new Button(isEnglish ? "中文" : "EN");
        langToggleBtn.setStyle(
            "-fx-background-color:#081828; -fx-text-fill:" + TEAL + "; -fx-font-size:13px; -fx-font-weight:bold;" +
            "-fx-background-radius:6; -fx-padding:6 14; -fx-border-color:" + TEAL + "55; -fx-border-radius:6; -fx-cursor:hand;"
        );
        langToggleBtn.setOnAction(e -> toggleLanguage());

        // Floor tabs
        HBox tabs = new HBox(4);
        tabs.setAlignment(Pos.CENTER);
        for (String f : new String[]{"B1","1F","2F","3F","4F","5F"}) {
            Button b = floorTabBtn(f, false);
            b.setId("ftab_" + f);
            b.setOnAction(e -> switchFloor(f));
            tabs.getChildren().add(b);
        }

        clockLabel = new Label("--:--:--");
        clockLabel.setStyle("-fx-font-family:'Courier New'; -fx-font-size:24px; -fx-font-weight:bold; -fx-text-fill:" + TEAL + ";");
        DropShadow ds = new DropShadow(); ds.setColor(Color.web(TEAL,0.6)); ds.setRadius(10);
        clockLabel.setEffect(ds);

        bar.getChildren().addAll(t, sp, langToggleBtn, g(12), tabs, g(28), clockLabel);
        return bar;
    }

    // ═══════════════════════════════════════════════════════════════
    //  SIDEBAR
    // ═══════════════════════════════════════════════════════════════
    private VBox sideList;

    private Node buildSidebar() {
        VBox panel = new VBox(0);
        panel.setPrefWidth(188);
        panel.setStyle("-fx-background-color:" + PANEL + "; -fx-border-color:#091e34; -fx-border-width:0 1 0 0;");

        sidebarHeaderLabel = new Label(L("科室列表", "Departments"));
        sidebarHeaderLabel.setPadding(new Insets(13,0,13,14));
        sidebarHeaderLabel.setMaxWidth(Double.MAX_VALUE);
        sidebarHeaderLabel.setStyle("-fx-font-size:12px; -fx-font-weight:bold; -fx-text-fill:" + TEAL + "; -fx-background-color:#05111e; -fx-letter-spacing:2px;");

        searchField = new TextField();
        searchField.setPromptText(L("搜索科室…", "Search dept..."));
        searchField.setStyle(
            "-fx-background-color:#08192c; -fx-text-fill:" + TXT + ";" +
            "-fx-prompt-text-fill:" + TXT2 + "; -fx-border-color:#0d3050;" +
            "-fx-border-radius:4; -fx-background-radius:4; -fx-font-size:12px; -fx-padding:6 10;");
        VBox sb = new VBox(searchField); sb.setPadding(new Insets(7));

        ScrollPane sc = new ScrollPane();
        sc.setFitToWidth(true);
        sc.setStyle("-fx-background:transparent;-fx-background-color:transparent;");
        sc.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        sideList = new VBox(3); sideList.setPadding(new Insets(4,5,4,5));
        sc.setContent(sideList);
        VBox.setVgrow(sc, Priority.ALWAYS);

        searchField.textProperty().addListener((o,ov,nv) -> buildSideList(nv));
        panel.getChildren().addAll(sidebarHeaderLabel, sb, sc);
        return panel;
    }

    private void buildSideList(String filter) {
        sideList.getChildren().clear();
        String fl = filter == null ? "" : filter.trim().toLowerCase();

        for (String flr : new String[]{"B1","1F","2F","3F","4F","5F"}) {
            List<HBox> rows = new ArrayList<>();
            for (String id : rooms.keySet()) {
                if (!flr.equals(deptFloor.get(id))) continue;
                Department d = rbt.search(id);
                if (d == null) continue;
                if ("restroom".equals(d.category)) continue;
                String dn = deptName(d);
                if (!fl.isEmpty() && !dn.toLowerCase().contains(fl) && !d.floor.contains(fl)) continue;

                String[] cc = CAT.getOrDefault(d.category, CAT.get("other"));
                HBox row = new HBox(8);
                row.setPadding(new Insets(7,8,7,8));
                row.setAlignment(Pos.CENTER_LEFT);
                row.setStyle("-fx-background-color:" + CARD + "; -fx-background-radius:5; -fx-cursor:hand;");

                Rectangle bar2 = new Rectangle(3, 24, Color.web(cc[1]));
                bar2.setArcWidth(3); bar2.setArcHeight(3);

                Label nm = new Label(dn);
                nm.setStyle("-fx-font-size:12px; -fx-text-fill:" + TXT + ";");
                Label fl2 = new Label(d.floor);
                fl2.setStyle("-fx-font-size:10px; -fx-text-fill:" + cc[1] + ";");

                VBox info = new VBox(1, nm, fl2);
                row.getChildren().addAll(bar2, info);
                row.setOnMouseEntered(e -> row.setStyle("-fx-background-color:#0e2840;-fx-background-radius:5;-fx-cursor:hand;"));
                row.setOnMouseExited(e -> row.setStyle("-fx-background-color:" + CARD + ";-fx-background-radius:5;-fx-cursor:hand;"));

                final String did = id;
                row.setOnMouseClicked(e -> {
                    if (!d.floor.equals(currentFloor)) switchFloor(d.floor);
                    selectDept(did);
                });
                rows.add(row);
            }
            if (!rows.isEmpty()) {
                Label flLbl = new Label(flr);
                flLbl.setStyle("-fx-font-size:10px; -fx-text-fill:" + TXT2 + "; -fx-padding:6 0 2 3;");
                sideList.getChildren().add(flLbl);
                sideList.getChildren().addAll(rows);
            }
        }
    }

    // ═══════════════════════════════════════════════════════════════
    //  MAP AREA — real floor plan rendering
    // ═══════════════════════════════════════════════════════════════
    private Node buildMapArea() {
        StackPane wrap = new StackPane();
        wrap.setStyle("-fx-background-color:" + BG + ";");
        wrap.setPadding(new Insets(12));
        wrap.setPrefSize(MAP_W, MAP_H);

        bgCanvas = new Canvas(MAP_W, MAP_H);
        edgeCanvas = new Canvas(MAP_W, MAP_H);
        mapPane = new Pane();
        mapPane.setPrefSize(MAP_W, MAP_H);

        // Floor label watermark
        Label wm = new Label();
        wm.setId("wm");
        wm.setStyle("-fx-font-size:200px; -fx-font-weight:bold; -fx-text-fill:rgba(0,188,212,0.03);");
        wm.setMouseTransparent(true);
        StackPane.setAlignment(wm, Pos.BOTTOM_LEFT);
        StackPane.setMargin(wm, new Insets(0, 0, 20, 50)); // 上 右 下 左

        wrap.getChildren().addAll(bgCanvas, edgeCanvas, mapPane, wm);

        mapScroll = new ScrollPane(wrap);
        mapScroll.setFitToWidth(false);
        mapScroll.setFitToHeight(false);
        mapScroll.setPannable(true);
        mapScroll.setStyle("-fx-background:#04111f; -fx-background-color:#04111f;");
        return mapScroll;
    }

    // ═══════════════════════════════════════════════════════════════
    //  SWITCH FLOOR
    // ═══════════════════════════════════════════════════════════════
    private void switchFloor(String floor) {
        currentFloor = floor;
        roomShapes.clear();
        roomViews.clear();
        mapPane.getChildren().clear();

        // Update tab styles
        Scene sc = mapPane.getScene();
        if (sc != null) {
            for (String f : new String[]{"B1","1F","2F","3F","4F","5F"}) {
                Node n = sc.lookup("#ftab_" + f);
                if (n instanceof Button b) b.setStyle(floorTabStyle(f.equals(floor)));
            }
            Node wm = sc.lookup("#wm");
            if (wm instanceof Label l) l.setText(floor);
        }

        drawFloorBackground(floor);
        drawCorridors(floor, currentNavPath);
        buildRooms(floor);
        buildFacilityIcons(floor);
        buildSideList(null);
        updateStatus(L("当前楼层: ", "Floor: ") + floor);
    }

    // Draw realistic floor shell and corridors (no decorative blocks/grid)
    private void drawFloorBackground(String floor) {
        GraphicsContext gc = bgCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, MAP_W, MAP_H);

        // Background
        gc.setFill(Color.web(BG));
        gc.fillRect(0, 0, MAP_W, MAP_H);

        drawHospitalSkeleton(gc, floor);

        // Legend
        drawLegend(gc);
    }

    private void drawHospitalSkeleton(GraphicsContext gc, String floor) {
        gc.setFill(Color.web("#071a2b"));
        gc.setStroke(Color.web(WALL));
        gc.setLineWidth(1.6);
        gc.fillRoundRect(36, 36, MAP_W - 72, MAP_H - 72, 20, 20);
        gc.strokeRoundRect(36, 36, MAP_W - 72, MAP_H - 72, 20, 20);

        // Build all navigable same-floor segments from navAdj (including door nodes, excluding cross-floor edges)
        Set<String> drawn = new HashSet<>();
        List<String[]> segments = new ArrayList<>();
        for (String a : navAdj.keySet()) {
            if (!floor.equals(navNodeFloor.get(a))) continue;
            for (String b : navAdj.get(a).keySet()) {
                if (!floor.equals(navNodeFloor.get(b))) continue;
                String key = a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a;
                if (drawn.add(key)) segments.add(new String[]{a, b});
            }
        }

        gc.setStroke(Color.web("#0a2034", 0.94));
        gc.setLineWidth(52);
        gc.setLineCap(StrokeLineCap.ROUND);
        for (String[] seg : segments) {
            Point2D a = navNodePoints.get(seg[0]);
            Point2D b = navNodePoints.get(seg[1]);
            if (a == null || b == null) continue;
            gc.strokeLine(a.getX(), a.getY(), b.getX(), b.getY());
        }

        gc.setStroke(Color.web("#1c4364"));
        gc.setLineWidth(2.2);
        for (String[] seg : segments) {
            Point2D a = navNodePoints.get(seg[0]);
            Point2D b = navNodePoints.get(seg[1]);
            if (a == null || b == null) continue;
            gc.strokeLine(a.getX(), a.getY(), b.getX(), b.getY());
        }

        if ("1F".equals(floor)) {
            drawEntrance1F(gc);
        }
    }

    private void drawEntrance1F(GraphicsContext gc) {
        double cx = MAP_W / 2.0 -120;   // x=450, center of building
        double doorW = 72;
        double wallY = MAP_H - 36; // bottom wall y = 664

        // Erase bottom wall to create door gap
        gc.setFill(Color.web(BG));
        gc.fillRect(cx - doorW / 2, wallY - 5, doorW, 14);

        // Fill gap interior with building color
        gc.setFill(Color.web("#071a2b"));
        gc.fillRect(cx - doorW / 2 + 2, wallY - 4, doorW - 4, 10);

        // Door jambs (left and right pillars)
        gc.setStroke(Color.web(TEAL));
        gc.setLineWidth(3.5);
        // Left jamb
        gc.strokeLine(cx - doorW / 2 - 1, wallY - 10, cx - doorW / 2 - 1, wallY + 4);
        // Right jamb
        gc.strokeLine(cx + doorW / 2 + 1, wallY - 10, cx + doorW / 2 + 1, wallY + 4);

        // Horizontal lintel bar above gap
        gc.setStroke(Color.web(TEAL, 0.6));
        gc.setLineWidth(1.5);
        gc.strokeLine(cx - doorW / 2 - 1, wallY - 10, cx + doorW / 2 + 1, wallY - 10);

        // Arrow pointing upward into the building
        double arrowTipY = wallY - 28;
        double arrowBaseY = wallY - 18;
        gc.setFill(Color.web(TEAL, 0.85));
        gc.fillPolygon(
            new double[]{cx - 8, cx + 8, cx},
            new double[]{arrowBaseY, arrowBaseY, arrowTipY},
            3
        );

        // "入口 / ENTRANCE" 
        gc.setFill(Color.web(TEAL));
        gc.setFont(Font.font("PingFang SC", FontWeight.BOLD, 12));
        gc.setTextAlign(javafx.scene.text.TextAlignment.CENTER);
        gc.fillText(L("入口", "ENTRANCE"), cx, wallY + 22);
        gc.setTextAlign(javafx.scene.text.TextAlignment.LEFT); 
    }

    private void drawLegend(GraphicsContext gc) {
        double lx = MAP_W - 202, ly = MAP_H - 193;
        gc.setFill(Color.web("#040e1c", 0.85));
        gc.fillRoundRect(lx-8, ly-8, 175, 165, 8, 8);
        gc.setStroke(Color.web(WALL)); gc.setLineWidth(1);
        gc.strokeRoundRect(lx-8, ly-8, 175, 165, 8, 8);

        gc.setFont(Font.font("PingFang SC", 10));
        gc.setFill(Color.web(TXT2)); gc.fillText(L("图例", "Legend"), lx+68, ly+5);

        String[][] legs = {
            {RED_C,     L("急诊",    "Emergency")},
            {ORANGE,    L("外科",    "Surgery")},
            {BLUE,      L("内科",    "Internal")},
            {YELLOW,    L("影像",    "Imaging")},
            {GREEN,     L("药房/采血","Pharmacy/Lab")},
            {PINK,      L("妇产科",  "OB/GYN")},
            {"#69f0ae", L("儿科",    "Pediatrics")},
            {TXT2,      L("设施/挂号","Facility/Reg.")},
        };
        for (int i = 0; i < legs.length; i++) {
            double ry = ly + 18 + i * 18;
            gc.setFill(Color.web(legs[i][0], 0.7));
            gc.fillRoundRect(lx, ry, 14, 12, 3, 3);
            gc.setFill(Color.web(TXT));
            gc.fillText(legs[i][1], lx + 20, ry + 10);
        }
    }

    // Draw route polyline by corridor graph path
    private void drawCorridors(String floor, List<String> path) {
        GraphicsContext gc = edgeCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, MAP_W, MAP_H);

        if (path == null || path.size() < 2) return;

        for (int i = 0; i < path.size() - 1; i++) {
            String aId = path.get(i), bId = path.get(i + 1);
            if (!floor.equals(navNodeFloor.get(aId)) || !floor.equals(navNodeFloor.get(bId))) continue;

            Point2D p1 = navNodePoints.get(aId);
            Point2D p2 = navNodePoints.get(bId);
            if (p1 == null || p2 == null) continue;

            gc.setStroke(Color.web(GREEN, 0.2));
            gc.setLineWidth(16);
            gc.strokeLine(p1.getX(), p1.getY(), p2.getX(), p2.getY());
            gc.setStroke(Color.web(GREEN, 0.92));
            gc.setLineWidth(3.2);
            gc.strokeLine(p1.getX(), p1.getY(), p2.getX(), p2.getY());

            if (i % 2 == 0 && p1.distance(p2) > 26) {
                drawArrow(gc, p1.getX(), p1.getY(), p2.getX(), p2.getY(), GREEN);
            }
        }

        drawRouteEndpoint(gc, floor, path.get(0), BLUE, L("起", "S"));
        drawRouteEndpoint(gc, floor, path.get(path.size() - 1), ORANGE, L("终", "E"));
    }

    private void drawRouteEndpoint(GraphicsContext gc, String floor, String nodeId, String color, String tag) {
        if (!floor.equals(navNodeFloor.get(nodeId))) return;
        Point2D p = navNodePoints.get(nodeId);
        if (p == null) return;

        gc.setFill(Color.web(color, 0.35));
        gc.fillOval(p.getX() - 10, p.getY() - 10, 20, 20);
        gc.setStroke(Color.web(color));
        gc.setLineWidth(2);
        gc.strokeOval(p.getX() - 10, p.getY() - 10, 20, 20);

        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("PingFang SC", FontWeight.BOLD, 10));
        gc.fillText(tag, p.getX() - 4, p.getY() + 3);
    }

    private void drawArrow(GraphicsContext gc, double x1, double y1, double x2, double y2, String col) {
        double mx = (x1+x2)/2, my = (y1+y2)/2;
        double angle = Math.atan2(y2-y1, x2-x1);
        double asz = 8;
        gc.setFill(Color.web(col));
        double ax1 = mx + asz*Math.cos(angle-0.4);
        double ay1 = my + asz*Math.sin(angle-0.4);
        double ax2 = mx + asz*Math.cos(angle+0.4);
        double ay2 = my + asz*Math.sin(angle+0.4);
        double ax3 = mx + asz*1.3*Math.cos(angle);
        double ay3 = my + asz*1.3*Math.sin(angle);
        gc.fillPolygon(new double[]{ax1,ax2,ax3}, new double[]{ay1,ay2,ay3}, 3);
    }

    // Build room rectangle nodes for the current floor
    private void buildRooms(String floor) {
        for (String id : rooms.keySet()) {
            if (!floor.equals(deptFloor.get(id))) continue;
            Department d = rbt.search(id);
            if (d == null) continue;

            double[] r = rooms.get(id);
            String[] cc = CAT.getOrDefault(d.category, CAT.get("other"));

            StackPane sp = new StackPane();
            sp.setLayoutX(r[0]); sp.setLayoutY(r[1]);
            sp.setPrefSize(r[2], r[3]);

            Shape roomShape = createRoomShape(id, r[2], r[3]);
            roomShape.setFill(Color.web(cc[0]));
            roomShape.setStroke(Color.web(cc[1], 0.7));
            roomShape.setStrokeWidth(1.5);

            // Room label — wrap text
            Text label = new Text(deptName(d));
            label.setFont(Font.font("PingFang SC", FontWeight.BOLD, r[2] > 120 ? 13 : 11));
            label.setFill(Color.web(TXT));
            label.setTextAlignment(TextAlignment.CENTER);
            label.setWrappingWidth(Math.max(52, r[2] - 10));

            // Floor sub-label
            Text flrLbl = new Text(d.floor);
            flrLbl.setFont(Font.font("Courier New", 9));
            flrLbl.setFill(Color.web(cc[1], 0.7));

            VBox content = new VBox(3, label, flrLbl);
            content.setAlignment(Pos.CENTER);
            content.setMaxWidth(r[2]-8);

            // Restroom: room rectangle is clickable background + icon widget provides visuals
            if ("restroom".equals(d.category)) {
                sp.getChildren().add(roomShape);
            } else {
                sp.getChildren().addAll(roomShape, content);
            }

            // Hover
            sp.setOnMouseEntered(e -> {
                roomShape.setFill(Color.web(cc[1], 0.22));
                roomShape.setStroke(Color.web(cc[1]));
                DropShadow ds2 = new DropShadow();
                ds2.setColor(Color.web(cc[1], 0.6)); ds2.setRadius(14); ds2.setSpread(0.1);
                roomShape.setEffect(ds2);
                sp.setScaleX(1.03); sp.setScaleY(1.03);
            });
            sp.setOnMouseExited(e -> {
                if (!id.equals(selectedFrom) && !id.equals(selectedTo)) {
                    roomShape.setFill(Color.web(cc[0]));
                    roomShape.setStroke(Color.web(cc[1], 0.7));
                    roomShape.setEffect(null);
                }
                sp.setScaleX(1); sp.setScaleY(1);
            });
            sp.setOnMouseClicked(ev -> selectDept(id));
            sp.setStyle("-fx-cursor:hand;");

            roomShapes.put(id, roomShape);
            roomViews.put(id, sp);
            mapPane.getChildren().add(sp);
        }
    }

    private Shape createRoomShape(String id, double w, double h) {
        Rectangle rect = new Rectangle(w, h);
        return rect;
    }


    private boolean isForkBranchRoom(String id) {
        String corridorNode = roomDoorCorridorNode.get(id);
        if (corridorNode == null) return false;
        return corridorNode.contains("_U") || corridorNode.contains("_D");
    }

    private void buildFacilityIcons(String floor) {
        List<FacilityNode> facilities = facilitiesByFloor.getOrDefault(floor, Collections.emptyList());
        for (FacilityNode f : facilities) {
            boolean isRoom = rooms.containsKey(f.id);

            // Icon box
            StackPane iconBox = new StackPane(facilityIcon(f.type));
            iconBox.setPrefSize(30, 30);
            iconBox.setMaxSize(30, 30);
            if (isRoom) {
                iconBox.setStyle("-fx-background-color:transparent;");
            } else {
                iconBox.setStyle(
                    "-fx-background-color:#061b2e; -fx-background-radius:4; " +
                    "-fx-border-color:#2d6f94; -fx-border-width:1.2; -fx-border-radius:4;"
                );
            }

            // Widget: icon on top, label below, center-aligned (all facility types)
            Label lbl = new Label(facilityName(f));
            lbl.setStyle(
                "-fx-font-size:9px; -fx-font-family:'PingFang SC'; -fx-font-weight:bold; " +
                "-fx-text-fill:#cce8f4; -fx-background-color:rgba(3,16,30,0.88); " +
                "-fx-background-radius:3; -fx-padding:1 4 1 4;"
            );
            lbl.setAlignment(Pos.CENTER);

            VBox widget = new VBox(2);
            widget.setAlignment(Pos.CENTER);
            widget.getChildren().addAll(iconBox, lbl);

            // Center widget at (f.x, f.y)
            widget.setLayoutX(f.x - 15);
            widget.setLayoutY(f.y - 15);

            if (isRoom) {
                widget.setMouseTransparent(true);
            } else {
                widget.setStyle("-fx-cursor:hand;");
                widget.setOnMouseClicked(e -> updateStatus(L("设施: ", "Facility: ") + facilityName(f) + " · " + f.floor));
            }

            mapPane.getChildren().add(widget);
        }
    }

    private Node facilityIcon(String type) {
        String fileName = FACILITY_ICON.get(type);
        if (fileName != null) {
            try {
                String uri = new File("icon/" + fileName).toURI().toString();
                Image img = new Image(uri, 72, 72, true, true, true);
                if (!img.isError()) {
                    ImageView iv = new ImageView(img);
                    iv.setFitWidth(30);
                    iv.setFitHeight(30);
                    iv.setPreserveRatio(true);
                    return iv;
                }
            } catch (Exception ignored) { }
        }
        Label fallback = new Label(facilityFallback(type));
        fallback.setStyle("-fx-text-fill:#8fd7ff; -fx-font-size:10px; -fx-font-weight:bold;");
        return fallback;
    }

    private String facilityFallback(String type) {
        return switch (type) {
            case "elevator" -> "E";
            case "restroom" -> "WC";
            case "exit" -> "EX";
            case "staircase" -> "ST";
            case "escalator" -> "ES";
            case "unaccessibility" -> "A";
            default -> "F";
        };
    }

    // ═══════════════════════════════════════════════════════════════
    //  RIGHT PANEL
    // ═══════════════════════════════════════════════════════════════
    private Node buildInfoPanel() {
        VBox panel = new VBox(11);
        panel.setPrefWidth(285);
        panel.setPadding(new Insets(15));
        panel.setStyle("-fx-background-color:" + PANEL + "; -fx-border-color:#091e34; -fx-border-width:0 0 0 1;");

        deptInfoBox = new VBox(9);
        deptInfoBox.setPadding(new Insets(13));
        deptInfoBox.setPrefHeight(165);
        deptInfoBox.setStyle(cardStyle());
        deptInfoBox.setAlignment(Pos.CENTER);
        deptInfoBox.getChildren().add(placeholder(L("点击地图上的\n科室查看信息", "Click a dept\non the map")));

        HBox mb = new HBox(7);
        btnSetFrom = actionBtn(L("设为起点", "Set Start"), BLUE);
        btnSetTo   = actionBtn(L("设为终点", "Set End"),   GREEN);
        mb.getChildren().addAll(btnSetFrom, btnSetTo);

        fromRow = chipRow(L("起点", "From"), "fv", BLUE);
        toRow   = chipRow(L("终点", "To"),   "tv", GREEN);

        btnGo = new Button(L("▶  开始导航", "▶  Navigate"));
        btnGo.setMaxWidth(Double.MAX_VALUE);
        btnGo.setStyle(navBtnStyle(false));
        btnGo.setOnMouseEntered(e -> btnGo.setStyle(navBtnStyle(true)));
        btnGo.setOnMouseExited(e -> btnGo.setStyle(navBtnStyle(false)));

        pathInfoBox = new VBox(5);
        pathInfoBox.setPadding(new Insets(12));
        pathInfoBox.setStyle(cardStyle2());
        VBox.setVgrow(pathInfoBox, Priority.ALWAYS);
        pathInfoBox.setAlignment(Pos.CENTER);
        pathInfoBox.getChildren().add(placeholder(L("设置起终点后\n点击开始导航", "Set from/to,\nthen navigate")));

        btnReset = new Button(L("↺  重置", "↺  Reset"));
        btnReset.setMaxWidth(Double.MAX_VALUE);
        btnReset.setStyle("-fx-background-color:#07121e; -fx-text-fill:" + TXT2 + "; -fx-font-size:12px; -fx-background-radius:6; -fx-padding:8; -fx-border-color:#142a40; -fx-border-radius:6; -fx-cursor:hand;");

        btnSetFrom.setOnAction(e -> { if (lastSelected!=null) { selectedFrom=lastSelected; updateChip(fromRow, selectedFrom); }});
        btnSetTo.setOnAction(e ->   { if (lastSelected!=null) { selectedTo  =lastSelected; updateChip(toRow,   selectedTo);   }});
        btnGo.setOnAction(e -> runNav());
        btnReset.setOnAction(e -> resetAll());

        secDeptInfoLbl = secTitle(L("科室信息", "Dept Info"));
        secNavLbl      = secTitle(L("路径导航", "Navigation"));

        panel.getChildren().addAll(
            secDeptInfoLbl, deptInfoBox,
            new Separator(),
            secNavLbl, mb, fromRow, toRow, btnGo,
            pathInfoBox, btnReset
        );
        return panel;
    }

    // ═══════════════════════════════════════════════════════════════
    //  SELECT / NAV / RESET
    // ═══════════════════════════════════════════════════════════════
    private void selectDept(String id) {
        lastSelected = id;
        Department d = rbt.search(id);
        if (d == null) return;

        deptInfoBox.getChildren().clear();
        deptInfoBox.setAlignment(Pos.TOP_LEFT);
        String[] cc = CAT.getOrDefault(d.category, CAT.get("other"));

        Label nm = new Label(deptName(d));
        nm.setStyle("-fx-font-size:18px; -fx-font-weight:bold; -fx-text-fill:" + TXT + ";");
        Label fl = new Label(d.floor);
        fl.setStyle("-fx-font-size:11px; -fx-text-fill:" + cc[1] + "; -fx-font-weight:bold;");

        deptInfoBox.getChildren().addAll(nm, fl,
            iRow(L("电话", "Tel"),   d.phone, cc[1]),
            iRow(L("楼层", "Floor"), d.floor, TEAL),
            iRow(L("编号", "ID"),    d.id,    TXT2)
        );

        resetRoomColors();
        Shape rect = roomShapes.get(id);
        if (rect != null) {
            rect.setFill(Color.web(cc[1], 0.28));
            rect.setStroke(Color.web(cc[1]));
            DropShadow ds = new DropShadow();
            ds.setColor(Color.web(cc[1],0.7)); ds.setRadius(16); ds.setSpread(0.15);
            rect.setEffect(ds);
        }
        updateStatus(L("已选: ", "Selected: ") + deptName(d) + "  " + d.floor);
    }

    private void runNav() {
        if (selectedFrom==null||selectedTo==null) { updateStatus(L("⚠ 请先设置起点和终点", "⚠ Set start and end first")); return; }
        if (selectedFrom.equals(selectedTo))       { updateStatus(L("⚠ 起点和终点不能相同", "⚠ Start and end must differ")); return; }

        currentNavPath = findNavPath("D_" + selectedFrom, "D_" + selectedTo);
        if (currentNavPath.size() < 2) { updateStatus(L("⚠ 无法找到走廊路径", "⚠ No path found")); return; }

        drawCorridors(currentFloor, currentNavPath);

        resetRoomColors();
        highlightEndpointRoom(selectedFrom, BLUE);
        highlightEndpointRoom(selectedTo, ORANGE);

        pathInfoBox.getChildren().clear();
        pathInfoBox.setAlignment(Pos.TOP_LEFT);

        HBox sum = new HBox(12);
        int dist = navPathDistance(currentNavPath);
        Label dl = new Label(L("走廊距离: ", "Distance: ") + dist + L(" 单位", " units"));
        dl.setStyle("-fx-font-size:12px; -fx-text-fill:" + GREEN + "; -fx-font-weight:bold;");
        sum.getChildren().add(dl);
        pathInfoBox.getChildren().addAll(sum, new Separator());

        Department fromDept = rbt.search(selectedFrom), toDept = rbt.search(selectedTo);
        List<String[]> transitions = extractFloorTransitions(currentNavPath);
        int step = 1;

        if (fromDept != null) {
            pathInfoBox.getChildren().add(pathStep(step++, BLUE, L("从 " + fromDept.name + " 出门，进入走廊",
                "Exit " + deptName(fromDept) + ", enter corridor")));
        }
        for (String[] tr : transitions) {
            String label = transferLabel(tr[2]);
            pathInfoBox.getChildren().add(pathStep(step++, YELLOW, L("经 " + tr[0] + " " + label + " 换乘至 " + tr[1],
                "Transfer via " + tr[0] + " " + label + " to " + tr[1])));
        }
        if (toDept != null) {
            pathInfoBox.getChildren().add(pathStep(step, ORANGE, L("沿走廊到达 " + toDept.name + " 门口",
                "Follow corridor to " + deptName(toDept))));
        }

        if (fromDept != null && toDept != null) {
            updateStatus("✓ " + deptName(fromDept) + " → " + deptName(toDept));
        } else {
            updateStatus(L("✓ 导航路径已生成", "✓ Route generated"));
        }
    }

    private void resetAll() {
        selectedFrom=selectedTo=lastSelected=null;
        currentNavPath.clear();
        drawCorridors(currentFloor, null);
        resetRoomColors();
        deptInfoBox.getChildren().clear(); deptInfoBox.setAlignment(Pos.CENTER);
        deptInfoBox.getChildren().add(placeholder(L("点击地图上的\n科室查看信息", "Click a dept\non the map")));
        pathInfoBox.getChildren().clear(); pathInfoBox.setAlignment(Pos.CENTER);
        pathInfoBox.getChildren().add(placeholder(L("设置起终点后\n点击开始导航", "Set from/to,\nthen navigate")));
        updateChip(fromRow, null); updateChip(toRow, null);
        updateStatus(L("已重置", "Reset"));
    }

    private void resetRoomColors() {
        for (Map.Entry<String, Shape> e : roomShapes.entrySet()) {
            Department d = rbt.search(e.getKey());
            String[] cc = d!=null ? CAT.getOrDefault(d.category, CAT.get("other")) : CAT.get("other");
            e.getValue().setFill(Color.web(cc[0]));
            e.getValue().setStroke(Color.web(cc[1], 0.7));
            e.getValue().setEffect(null);
        }
    }

    private void highlightEndpointRoom(String roomId, String color) {
        Shape rect = roomShapes.get(roomId);
        if (rect == null) return;
        rect.setFill(Color.web(color, 0.3));
        rect.setStroke(Color.web(color));
        DropShadow ds = new DropShadow();
        ds.setColor(Color.web(color, 0.6));
        ds.setRadius(14);
        rect.setEffect(ds);
    }

    /**
     * Returns a list of floor transitions in the nav path.
     * Each entry is String[]{fromFloor, toFloor, departureNodeId}.
     */
    private List<String[]> extractFloorTransitions(List<String> navPath) {
        List<String[]> transitions = new ArrayList<>();
        for (int i = 0; i < navPath.size() - 1; i++) {
            String a = navPath.get(i), b = navPath.get(i + 1);
            String fa = navNodeFloor.get(a), fb = navNodeFloor.get(b);
            if (fa != null && fb != null && !fa.equals(fb)) {
                transitions.add(new String[]{fa, fb, a});
            }
        }
        return transitions;
    }

    private String transferLabel(String nodeId) {
        if (nodeId == null) return L("换乘点", "Transfer");
        if (nodeId.startsWith("E_"))        return L("电梯厅", "Elevator");
        if (nodeId.contains("STAIR"))       return L("楼梯间", "Staircase");
        if (nodeId.contains("ESC"))         return L("扶梯", "Escalator");
        return L("换乘点", "Transfer");
    }

    private HBox pathStep(int idx, String color, String text) {
        HBox row = new HBox(8);
        row.setAlignment(Pos.CENTER_LEFT);
        Circle dot = new Circle(4, Color.web(color));
        Label lbl = new Label(idx + ".  " + text);
        lbl.setStyle("-fx-font-size:12px; -fx-text-fill:" + TXT + ";");
        row.getChildren().addAll(dot, lbl);
        return row;
    }

    // ═══════════════════════════════════════════════════════════════
    //  STATUS BAR
    // ═══════════════════════════════════════════════════════════════
    private Node buildStatusBar() {
        HBox bar = new HBox(12);
        bar.setPadding(new Insets(6, 18, 6, 18));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setStyle("-fx-background-color:#020c18; -fx-border-color:" + TEAL + "; -fx-border-width:1 0 0 0;");
        Circle dot = new Circle(4, Color.web(GREEN));
        DropShadow ds = new DropShadow(); ds.setColor(Color.web(GREEN,0.7)); ds.setRadius(8); dot.setEffect(ds);
        sysOnlineLabel = new Label(L("系统在线", "Online")); sysOnlineLabel.setStyle("-fx-font-size:11px; -fx-text-fill:" + GREEN + ";");
        statusLabel = new Label(L("欢迎使用医院智慧导航", "Welcome to Hospital Navigation"));
        statusLabel.setStyle("-fx-font-size:12px; -fx-text-fill:" + TXT2 + ";");
        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
        Label v = new Label("红黑树 + Dijkstra  v3.1");
        v.setStyle("-fx-font-size:10px; -fx-text-fill:#0d2a40;");
        bar.getChildren().addAll(dot, sysOnlineLabel, new Separator(), statusLabel, sp, v);
        return bar;
    }

    // ═══════════════════════════════════════════════════════════════
    //  HELPERS
    // ═══════════════════════════════════════════════════════════════
    private Label secTitle(String t) {
        Label l = new Label(t);
        l.setStyle("-fx-font-size:12px; -fx-font-weight:bold; -fx-text-fill:" + TEAL + "; -fx-letter-spacing:1px;");
        return l;
    }
    private HBox iRow(String k, String v, String col) {
        HBox r = new HBox(8); r.setAlignment(Pos.CENTER_LEFT);
        Label kl = new Label(k); kl.setStyle("-fx-font-size:11px; -fx-text-fill:" + TXT2 + "; -fx-min-width:35;");
        Label vl = new Label(v); vl.setStyle("-fx-font-size:12px; -fx-text-fill:" + col + "; -fx-font-weight:bold;");
        r.getChildren().addAll(kl, vl); return r;
    }
    private HBox chipRow(String label, String valId, String col) {
        HBox r = new HBox(8); r.setPadding(new Insets(7,11,7,11)); r.setAlignment(Pos.CENTER_LEFT);
        r.setStyle("-fx-background-color:" + CARD + "; -fx-background-radius:6; -fx-border-color:" + col + "33; -fx-border-radius:6; -fx-border-width:1;");
        Circle d = new Circle(4, Color.web(col));
        Label lbl = new Label(label + ": "); lbl.setStyle("-fx-font-size:12px; -fx-text-fill:" + TXT2 + ";");
        Label val = new Label(L("未选择", "Not set")); val.setId(valId);
        val.setStyle("-fx-font-size:12px; -fx-text-fill:" + col + "; -fx-font-weight:bold;");
        r.getChildren().addAll(d, lbl, val); return r;
    }
    private void updateChip(HBox row, String id) {
        for (Node n : row.getChildren()) {
            if (n instanceof Label l && l.getId() != null) {
                if (id == null) { l.setText(L("未选择", "Not set")); return; }
                Department d = rbt.search(id);
                l.setText(d != null ? deptName(d) + " (" + d.floor + ")" : L("未选择", "Not set"));
            }
        }
    }
    private Button actionBtn(String t, String col) {
        Button b = new Button(t); b.setMaxWidth(Double.MAX_VALUE); HBox.setHgrow(b, Priority.ALWAYS);
        b.setStyle("-fx-background-color:" + col + "22; -fx-text-fill:" + col + "; -fx-font-size:12px; -fx-background-radius:6; -fx-padding:7 10; -fx-border-color:" + col + "55; -fx-border-radius:6; -fx-cursor:hand;");
        return b;
    }
    private Button floorTabBtn(String t, boolean active) {
        Button b = new Button(t); b.setStyle(floorTabStyle(active)); return b;
    }
    private String floorTabStyle(boolean active) {
        return active
            ? "-fx-background-color:" + TEAL + "; -fx-text-fill:#03101e; -fx-font-size:13px; -fx-font-weight:bold; -fx-background-radius:6; -fx-padding:6 16; -fx-cursor:hand;"
            : "-fx-background-color:#081828; -fx-text-fill:" + TXT2 + "; -fx-font-size:13px; -fx-background-radius:6; -fx-padding:6 16; -fx-border-color:#0d3050; -fx-border-radius:6; -fx-cursor:hand;";
    }
    private String cardStyle() { return "-fx-background-color:" + CARD + "; -fx-background-radius:10; -fx-border-color:#0d2a4a; -fx-border-radius:10; -fx-border-width:1;"; }
    private String cardStyle2() { return "-fx-background-color:" + CARD + "; -fx-background-radius:10; -fx-border-color:#0a2a1a; -fx-border-radius:10; -fx-border-width:1;"; }
    private String navBtnStyle(boolean hover) {
        return (hover
            ? "-fx-background-color:linear-gradient(to right,#006e99,#00aadd);"
            : "-fx-background-color:linear-gradient(to right,#004f72,#0088bb);") +
            "-fx-text-fill:white; -fx-font-size:15px; -fx-font-weight:bold; -fx-background-radius:8; -fx-padding:13; -fx-cursor:hand;";
    }
    private Label placeholder(String t) {
        Label l = new Label(t); l.setStyle("-fx-text-fill:" + TXT2 + "; -fx-font-size:12px; -fx-text-alignment:center;");
        l.setAlignment(Pos.CENTER); l.setMaxWidth(Double.MAX_VALUE); return l;
    }
    private Node g(double w) { Region r = new Region(); r.setPrefWidth(w); return r; }
    private void updateStatus(String m) { if (statusLabel!=null) statusLabel.setText(m); }
    private void startClock() {
        Timeline t = new Timeline(new KeyFrame(Duration.seconds(1),
            e -> clockLabel.setText(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")))));
        t.setCycleCount(Animation.INDEFINITE); t.play();
        clockLabel.setText(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
    }
    private String css() {
        return ".separator{-fx-background-color:#091e34;}" +
               ".scroll-bar{-fx-background-color:transparent;}" +
               ".scroll-bar .thumb{-fx-background-color:#142a44;-fx-background-radius:4;}" +
               ".scroll-bar .track{-fx-background-color:transparent;}" +
               ".scroll-bar .increment-button,.scroll-bar .decrement-button{-fx-background-color:transparent;-fx-padding:0;}";
    }

    // ═══════════════════════════════════════════════════════════════
    //  LANGUAGE SUPPORT
    // ═══════════════════════════════════════════════════════════════
    /** Returns zh or en depending on the current language mode. */
    private String L(String zh, String en) { return isEnglish ? en : zh; }

    /** Returns the department name in the current language. */
    private String deptName(Department d) { return (isEnglish && d.nameEn != null && !d.nameEn.isEmpty()) ? d.nameEn : d.name; }

    /** Returns the facility display name in the current language. */
    private String facilityName(FacilityNode f) {
        if (!isEnglish) return f.name;
        return switch (f.type) {
            case "elevator"        -> f.floor + " Elevator";
            case "restroom"        -> "Restroom";
            case "staircase"       -> "Staircase";
            case "exit"            -> "Exit";
            case "escalator"       -> "Escalator";
            case "unaccessibility" -> "Accessible";
            default                -> f.name;
        };
    }

    private void toggleLanguage() {
        isEnglish = !isEnglish;
        applyLanguage();
    }

    private void applyLanguage() {
        // Toggle button label shows the OPPOSITE language (what you'll switch to)
        langToggleBtn.setText(isEnglish ? "中文" : "EN");

        // Header
        headerTitleLabel.setText(L("医院  门诊楼导航", "Hospital Navigation"));

        // Sidebar
        sidebarHeaderLabel.setText(L("科室列表", "Departments"));
        searchField.setPromptText(L("搜索科室…", "Search dept..."));

        // Right panel section titles
        secDeptInfoLbl.setText(L("科室信息", "Dept Info"));
        secNavLbl.setText(L("路径导航", "Navigation"));

        // Buttons
        btnSetFrom.setText(L("设为起点", "Set Start"));
        btnSetTo.setText(L("设为终点", "Set End"));
        btnGo.setText(L("▶  开始导航", "▶  Navigate"));
        btnReset.setText(L("↺  重置", "↺  Reset"));

        // Chip row labels (the "起点:" / "终点:" prefix labels)
        updateChipLabel(fromRow, L("起点", "From"));
        updateChipLabel(toRow,   L("终点", "To"));

        // Reset chip value labels to correct language
        updateChip(fromRow, selectedFrom);
        updateChip(toRow,   selectedTo);

        // Status bar
        sysOnlineLabel.setText(L("系统在线", "Online"));

        // Rebuild map (rooms, legend, corridors) with the new language
        switchFloor(currentFloor);

        // Refresh dept info box if a dept is selected
        if (lastSelected != null) {
            selectDept(lastSelected);
        }

        // Refresh path info if navigation is active
        if (currentNavPath != null && currentNavPath.size() >= 2) {
            runNav();
        }

        updateStatus(L("语言已切换为中文", "Language switched to English"));
    }

    /** Updates the prefix label (the one without an ID) inside a chipRow HBox. */
    private void updateChipLabel(HBox row, String labelText) {
        for (Node n : row.getChildren()) {
            if (n instanceof Label l && l.getId() == null) {
                l.setText(labelText + ": ");
                return;
            }
        }
    }

    public static void main(String[] args) { launch(args); }
}
