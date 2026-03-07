import javafx.geometry.Point2D;
import java.util.*;

public final class HospitalDataInitializer {
    private final RedBlackTree rbt;
    private final Map<String, double[]> rooms;
    private final Map<String, Point2D> roomDoors;
    private final Map<String, String> roomDoorCorridorNode;
    private final Map<String, String> deptFloor;
    private final Map<String, Point2D> navNodePoints;
    private final Map<String, String> navNodeFloor;
    private final Map<String, Map<String, Integer>> navAdj;
    private final Map<String, List<String[]>> floorCorridorSegments;
    private final Map<String, List<FacilityNode>> facilitiesByFloor;
    private final double scaleX, scaleY, offsetX, offsetY;

    private HospitalDataInitializer(
        RedBlackTree rbt,
        Map<String, double[]> rooms,
        Map<String, Point2D> roomDoors,
        Map<String, String> roomDoorCorridorNode,
        Map<String, String> deptFloor,
        Map<String, Point2D> navNodePoints,
        Map<String, String> navNodeFloor,
        Map<String, Map<String, Integer>> navAdj,
        Map<String, List<String[]>> floorCorridorSegments,
        Map<String, List<FacilityNode>> facilitiesByFloor,
        double scaleX, double scaleY, double offsetX, double offsetY
    ) {
        this.rbt = rbt;
        this.rooms = rooms;
        this.roomDoors = roomDoors;
        this.roomDoorCorridorNode = roomDoorCorridorNode;
        this.deptFloor = deptFloor;
        this.navNodePoints = navNodePoints;
        this.navNodeFloor = navNodeFloor;
        this.navAdj = navAdj;
        this.floorCorridorSegments = floorCorridorSegments;
        this.facilitiesByFloor = facilitiesByFloor;
        this.scaleX = scaleX;
        this.scaleY = scaleY;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
    }

    public static void initAll(
        RedBlackTree rbt,
        Map<String, double[]> rooms,
        Map<String, Point2D> roomDoors,
        Map<String, String> roomDoorCorridorNode,
        Map<String, String> deptFloor,
        Map<String, Point2D> navNodePoints,
        Map<String, String> navNodeFloor,
        Map<String, Map<String, Integer>> navAdj,
        Map<String, List<String[]>> floorCorridorSegments,
        Map<String, List<FacilityNode>> facilitiesByFloor,
        double scaleX, double scaleY, double offsetX, double offsetY
    ) {
        HospitalDataInitializer x = new HospitalDataInitializer(
            rbt, rooms, roomDoors, roomDoorCorridorNode, deptFloor,
            navNodePoints, navNodeFloor, navAdj, floorCorridorSegments, facilitiesByFloor,
            scaleX, scaleY, offsetX, offsetY
        );
        x.initDepartments();
        x.initRoomLayouts();
        x.initCorridorGraph();
        x.initFacilities();
    }

    private void initDepartments() {
        // {id, nameZh, nameEn, floor, phone, category}
        Object[][] depts = {
            {"B101","放射线室","Radiology","B1","0451-53652701","imaging"},
            {"B102","CT室","CT Room","B1","0451-53652702","imaging"},
            {"B103","核磁共振室","MRI Room","B1","0451-53652703","imaging"},
            {"B104","门急诊手术室","ER Surgery","B1","0451-53652704","surgery"},
            {"B105","康复医学科","Rehabilitation Med.","B1","0451-53652705","other"},
            {"B106","妇科治疗室","GYN Treatment","B1","0451-53652706","women"},
            {"F101","急诊科","Emergency Dept.","1F","0451-53652101","emergency"},
            {"F102","普外科","General Surgery","1F","0451-53652102","surgery"},
            {"F103","骨科","Orthopedics","1F","0451-53652103","surgery"},
            {"F104","泌尿外科","Urology","1F","0451-53652104","surgery"},
            {"F105","神经外科","Neurosurgery","1F","0451-53652105","surgery"},
            {"F106","心血管外科","Cardiovascular Surgery","1F","0451-53652106","surgery"},
            {"F107","中心药局","Central Pharmacy","1F","0451-53652107","pharmacy"},
            {"F108","挂号收费","Registration","1F","0451-53652108","facility"},
            {"F109","一站式服务","One-Stop Service","1F","0451-53652109","facility"},
            {"F110","出入院办理","Admission/Discharge","1F","0451-53652110","facility"},
            {"F201","神经内科","Neurology","2F","0451-53652201","internal"},
            {"F202","心血管内科","Cardiology","2F","0451-53652202","internal"},
            {"F203","呼吸内科","Respiratory Med.","2F","0451-53652203","internal"},
            {"F204","风湿免疫科","Rheumatology","2F","0451-53652204","internal"},
            {"F205","血液内科","Hematology","2F","0451-53652205","internal"},
            {"F206","消化内科","Gastroenterology","2F","0451-53652206","internal"},
            {"F207","肾内科","Nephrology","2F","0451-53652207","internal"},
            {"F208","采血室","Blood Collection","2F","0451-53652208","facility"},
            {"F209","挂号收费","Registration","2F","0451-53652209","facility"},
            {"F301","消化内镜室","GI Endoscopy","3F","0451-53652301","other"},
            {"F302","超声诊断区","Ultrasound","3F","0451-53652302","imaging"},
            {"F303","康复科","Rehabilitation","3F","0451-53652303","other"},
            {"F304","疼痛科","Pain Management","3F","0451-53652304","other"},
            {"F305","采血室","Blood Collection","3F","0451-53652305","facility"},
            {"F306","心电检查","ECG Room","3F","0451-53652306","imaging"},
            {"F307","挂号收费","Registration","3F","0451-53652307","facility"},
            {"F401","儿科","Pediatrics","4F","0451-53652401","children"},
            {"F402","妇科","Gynecology","4F","0451-53652402","women"},
            {"F403","产科","Obstetrics","4F","0451-53652403","women"},
            {"F404","计划生育","Family Planning","4F","0451-53652404","women"},
            {"F405","妇科超声","GYN Ultrasound","4F","0451-53652405","imaging"},
            {"F406","儿科采血","Pediatric Lab","4F","0451-53652406","facility"},
            {"F407","挂号收费","Registration","4F","0451-53652407","facility"},
            {"F501","耳鼻咽喉科","ENT","5F","0451-53652501","other"},
            {"F502","变态反应科","Allergy Dept.","5F","0451-53652502","other"},
            {"F503","中医科","TCM Dept.","5F","0451-53652503","other"},
            {"F504","针灸科","Acupuncture","5F","0451-53652504","other"},
            {"F505","妇科腔镜","GYN Endoscopy","5F","0451-53652505","women"},
            {"F506","特需门诊","VIP Clinic","5F","0451-53652506","other"},
            {"F507","门诊办公室","Hospital Office","5F","0451-53652507","facility"},
            {"FAC_B1_REST","卫生间","Restroom","B1","","restroom"},
            {"FAC_1F_REST","卫生间","Restroom","1F","","restroom"},
            {"FAC_2F_REST","卫生间","Restroom","2F","","restroom"},
            {"FAC_3F_REST","卫生间","Restroom","3F","","restroom"},
            {"FAC_4F_REST","卫生间","Restroom","4F","","restroom"},
            {"FAC_5F_REST","卫生间","Restroom","5F","","restroom"},
        };
        for (Object[] d : depts) {
            String id = (String)d[0];
            rbt.insert(id, new Department(id, (String)d[1], (String)d[2], (String)d[3], (String)d[4], (String)d[5]));
            deptFloor.put(id, (String)d[3]);
        }
    }

    private void initRoomLayouts() {
        initB1Rooms();
        init1FRooms();
        init2FRooms();
        init3FRooms();
        init4FRooms();
        init5FRooms();
    }

    private void initB1Rooms() {
        defineRoom("FAC_B1_REST","B1",52,250,62,31,82,280,"C_B1_1");
        defineRoom("B101","B1",70,110,74,107,145,192,"C_B1_U2");
        defineRoom("B102","B1",245,92,83,130,330,192,"C_B1_U2");
        defineRoom("B103","B1",445,106,190,86,540,192,"C_B1_U4");
        defineRoom("B104","B1",80,336,180,88,170,336,"C_B1_2");
        defineRoom("B105","B1",292,324,150,102,367,324,"C_B1_D3");
        defineRoom("B106","B1",468,340,200,84,568,340,"C_B1_4");
    }

    private void init1FRooms() {
        defineRoom("FAC_1F_REST","1F",44,256,62,31,74,286,"C_1F_1");
        defineRoom("F102","1F",58,112,128,86,122,198,"C_1F_1");
        defineRoom("F103","1F",202,98,74,122,277,192,"C_1F_U3");
        defineRoom("F104","1F",372,114,62,104,435,194,"C_1F_U3");
        defineRoom("F105","1F",520,96,148,96,594,192,"C_1F_U5");
        defineRoom("F106","1F",700,112,126,84,763,196,"C_1F_U7");
        defineRoom("F108","1F",62,338,69,99,133,338,"C_1F_D2");
        defineRoom("F109","1F",220,330,63,120,284,330,"C_1F_D2");
        defineRoom("F110","1F",370,342,140,74,443,342,"C_1F_D4");
        defineRoom("F107","1F",538,334,64,114,604,334,"C_1F_D6");
        defineRoom("F101","1F",694,326,66,127,761,326,"C_1F_D6");
    }

    private void init2FRooms() {
        defineRoom("FAC_2F_REST","2F",44,254,62,31,74,280,"C_2F_1");
        defineRoom("F203","2F",70,104,132,82,136,186,"C_2F_1");
        defineRoom("F204","2F",224,92,146,96,297,188,"C_2F_U2");
        defineRoom("F207","2F",386,108,59,104,446,188,"C_2F_U4");
        defineRoom("F201","2F",532,94,71,120,605,186,"C_2F_U4");
        defineRoom("F202","2F",700,110,126,82,763,192,"C_2F_U6");
        defineRoom("F205","2F",76,336,146,84,149,336,"C_2F_D1");
        defineRoom("F206","2F",248,330,64,122,314,330,"C_2F_D3");
        defineRoom("F209","2F",402,342,70,99,461,342,"C_2F_D3");
        defineRoom("F208","2F",552,334,136,86,620,334,"C_2F_D5");
    }

    private void init3FRooms() {
        defineRoom("FAC_3F_REST","3F",50,254,62,31,80,280,"C_3F_1");
        defineRoom("F301","3F",96,104,188,86,190,190,"C_3F_U2");
        defineRoom("F302","3F",308,88,164,100,390,188,"C_3F_3");
        defineRoom("F303","3F",492,102,150,86,567,188,"C_3F_U4");
        defineRoom("F306","3F",660,110,140,80,730,190,"C_3F_5");
        defineRoom("F304","3F",116,338,83,112,200,338,"C_3F_D2");
        defineRoom("F305","3F",314,344,74,96,389,344,"C_3F_D2");
        defineRoom("F307","3F",488,332,170,92,573,332,"C_3F_D4");
    }

    private void init4FRooms() {
        defineRoom("FAC_4F_REST","4F",44,256,62,31,74,282,"C_4F_1");
        defineRoom("F402","4F",96,104,160,84,176,188,"C_4F_1");
        defineRoom("F404","4F",276,90,146,100,349,190,"C_4F_U2");
        defineRoom("F403","4F",444,106,168,82,528,188,"C_4F_U4");
        defineRoom("F405","4F",634,94,160,94,714,188,"C_4F_U5");
        defineRoom("F401","4F",92,336,180,88,182,336,"C_4F_D2");
        defineRoom("F406","4F",300,344,138,74,369,344,"C_4F_D3");
        defineRoom("F407","4F",462,330,186,96,555,330,"C_4F_D4");
    }

    private void init5FRooms() {
        defineRoom("FAC_5F_REST","5F",44,256,62,31,74,282,"C_5F_1");
        defineRoom("F501","5F",92,106,184,84,184,190,"C_5F_1");
        defineRoom("F502","5F",304,90,142,100,375,190,"C_5F_U2");
        defineRoom("F503","5F",468,108,140,82,538,190,"C_5F_U3");
        defineRoom("F504","5F",636,94,176,94,724,188,"C_5F_U5");
        defineRoom("F505","5F",104,336,170,88,189,336,"C_5F_D1");
        defineRoom("F507","5F",304,342,146,76,377,342,"C_5F_D3");
        defineRoom("F506","5F",476,330,198,96,575,330,"C_5F_D4");
    }

    private void defineRoom(String id, String floor, double x, double y, double w, double h,
                            double doorX, double doorY, String corridorNodeId) {
        rooms.put(id, new double[]{sx(x), sy(y), sw(w), sh(h)});
        roomDoors.put(id, new Point2D(sx(doorX), sy(doorY)));
        roomDoorCorridorNode.put(id, corridorNodeId);
    }

    private void initCorridorGraph() {
        navNodePoints.clear();
        navNodeFloor.clear();
        navAdj.clear();
        floorCorridorSegments.clear();

        initB1Graph();
        init1FGraph();
        init2FGraph();
        init3FGraph();
        init4FGraph();
        init5FGraph();

        subdivideCorridors();

        connectNav("E_B1","E_1F",6, false);
        connectNav("E_1F","E_2F",6, false);
        connectNav("E_2F","E_3F",6, false);
        connectNav("E_3F","E_4F",6, false);
        connectNav("E_4F","E_5F",6, false);

        for (String deptId : rooms.keySet()) {
            String floor = deptFloor.get(deptId);
            String corridorNode = roomDoorCorridorNode.get(deptId);
            Point2D corridorPt = navNodePoints.get(corridorNode);
            double[] roomRect = rooms.get(deptId);
            if (floor == null || corridorNode == null || corridorPt == null || roomRect == null) continue;

            Point2D door = deriveDoorPoint(roomRect, corridorPt);
            roomDoors.put(deptId, door);
            String doorNodeId = "D_" + deptId;

            navNodePoints.put(doorNodeId, door);
            navNodeFloor.put(doorNodeId, floor);
            navAdj.putIfAbsent(doorNodeId, new HashMap<>());
            connectNav(doorNodeId, corridorNode, 2, false);
        }
    }

    private Point2D deriveDoorPoint(double[] room, Point2D corridorPt) {
        double rx = room[0], ry = room[1], rw = room[2], rh = room[3];
        double cx = rx + rw / 2.0, cy = ry + rh / 2.0;
        double dx = corridorPt.getX() - cx, dy = corridorPt.getY() - cy;

        // Choose the boundary face most aligned with the corridor direction.
        if (Math.abs(dx / rw) > Math.abs(dy / rh)) {
            double x = dx >= 0 ? rx + rw : rx;
            double y = clamp(corridorPt.getY(), ry + 10, ry + rh - 10);
            return new Point2D(x, y);
        }
        double y = dy >= 0 ? ry + rh : ry;
        double x = clamp(corridorPt.getX(), rx + 10, rx + rw - 10);
        return new Point2D(x, y);
    }

    private double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private void initB1Graph() {
        addNavNode("C_B1_1","B1",110,280); addNavNode("C_B1_2","B1",230,280); addNavNode("C_B1_3","B1",350,280);
        addNavNode("C_B1_4","B1",500,280); addNavNode("C_B1_5","B1",650,280); addNavNode("C_B1_U2","B1",230,200);
        addNavNode("C_B1_U4","B1",500,200); addNavNode("C_B1_D3","B1",350,310); addNavNode("E_B1","B1",350,280);
        connectCorridor("C_B1_1","C_B1_2"); connectCorridor("C_B1_2","C_B1_3"); connectCorridor("C_B1_3","C_B1_4");
        connectCorridor("C_B1_4","C_B1_5"); connectCorridor("C_B1_2","C_B1_U2"); connectCorridor("C_B1_4","C_B1_U4");
        connectCorridor("C_B1_3","C_B1_D3"); connectCorridor("C_B1_3","E_B1");
    }

    private void init1FGraph() {
        addNavNode("C_1F_1","1F",90,286); addNavNode("C_1F_2","1F",210,286); addNavNode("C_1F_3","1F",330,286);
        addNavNode("C_1F_4","1F",450,286); addNavNode("C_1F_5","1F",570,286); addNavNode("C_1F_6","1F",690,286);
        addNavNode("C_1F_7","1F",800,286); addNavNode("C_1F_U3","1F",330,205); addNavNode("C_1F_U5","1F",570,205);
        addNavNode("C_1F_U7","1F",800,205); addNavNode("C_1F_D2","1F",210,310); addNavNode("C_1F_D4","1F",450,310);
        addNavNode("C_1F_D6","1F",690,310); addNavNode("E_1F","1F",450,286);
        connectCorridor("C_1F_1","C_1F_2"); connectCorridor("C_1F_2","C_1F_3"); connectCorridor("C_1F_3","C_1F_4");
        connectCorridor("C_1F_4","C_1F_5"); connectCorridor("C_1F_5","C_1F_6"); connectCorridor("C_1F_6","C_1F_7");
        connectCorridor("C_1F_3","C_1F_U3"); connectCorridor("C_1F_5","C_1F_U5"); connectCorridor("C_1F_7","C_1F_U7");
        connectCorridor("C_1F_2","C_1F_D2"); connectCorridor("C_1F_4","C_1F_D4"); connectCorridor("C_1F_6","C_1F_D6");
        connectCorridor("C_1F_4","E_1F");
    }

    private void init2FGraph() {
        addNavNode("C_2F_1","2F",100,280); addNavNode("C_2F_2","2F",230,280); addNavNode("C_2F_3","2F",360,280);
        addNavNode("C_2F_4","2F",490,280); addNavNode("C_2F_5","2F",620,280); addNavNode("C_2F_6","2F",760,280);
        addNavNode("C_2F_U2","2F",230,205); addNavNode("C_2F_U4","2F",490,205); addNavNode("C_2F_U6","2F",760,205);
        addNavNode("C_2F_D1","2F",100,310); addNavNode("C_2F_D3","2F",360,310); addNavNode("C_2F_D5","2F",620,310);
        addNavNode("E_2F","2F",490,280);
        connectCorridor("C_2F_1","C_2F_2"); connectCorridor("C_2F_2","C_2F_3"); connectCorridor("C_2F_3","C_2F_4");
        connectCorridor("C_2F_4","C_2F_5"); connectCorridor("C_2F_5","C_2F_6"); connectCorridor("C_2F_2","C_2F_U2");
        connectCorridor("C_2F_4","C_2F_U4"); connectCorridor("C_2F_6","C_2F_U6"); connectCorridor("C_2F_1","C_2F_D1");
        connectCorridor("C_2F_3","C_2F_D3"); connectCorridor("C_2F_5","C_2F_D5"); connectCorridor("C_2F_4","E_2F");
    }

    private void init3FGraph() {
        addNavNode("C_3F_1","3F",140,280); addNavNode("C_3F_2","3F",280,280); addNavNode("C_3F_3","3F",420,280);
        addNavNode("C_3F_4","3F",560,280); addNavNode("C_3F_5","3F",700,280); addNavNode("C_3F_U2","3F",280,208);
        addNavNode("C_3F_U4","3F",560,208); addNavNode("C_3F_D2","3F",280,310); addNavNode("C_3F_D4","3F",560,310);
        addNavNode("E_3F","3F",420,280);
        connectCorridor("C_3F_1","C_3F_2"); connectCorridor("C_3F_2","C_3F_3"); connectCorridor("C_3F_3","C_3F_4");
        connectCorridor("C_3F_4","C_3F_5"); connectCorridor("C_3F_2","C_3F_U2"); connectCorridor("C_3F_4","C_3F_U4");
        connectCorridor("C_3F_2","C_3F_D2"); connectCorridor("C_3F_4","C_3F_D4"); connectCorridor("C_3F_3","E_3F");
    }

    private void init4FGraph() {
        addNavNode("C_4F_1","4F",130,282); addNavNode("C_4F_2","4F",270,282); addNavNode("C_4F_3","4F",410,282);
        addNavNode("C_4F_4","4F",550,282); addNavNode("C_4F_5","4F",690,282); addNavNode("C_4F_U2","4F",270,208);
        addNavNode("C_4F_U4","4F",550,208); addNavNode("C_4F_U5","4F",690,208); addNavNode("C_4F_D2","4F",270,310);
        addNavNode("C_4F_D3","4F",410,310); addNavNode("C_4F_D4","4F",550,310); addNavNode("E_4F","4F",410,282);
        connectCorridor("C_4F_1","C_4F_2"); connectCorridor("C_4F_2","C_4F_3"); connectCorridor("C_4F_3","C_4F_4");
        connectCorridor("C_4F_4","C_4F_5"); connectCorridor("C_4F_2","C_4F_U2"); connectCorridor("C_4F_4","C_4F_U4");
        connectCorridor("C_4F_5","C_4F_U5"); connectCorridor("C_4F_2","C_4F_D2"); connectCorridor("C_4F_3","C_4F_D3");
        connectCorridor("C_4F_4","C_4F_D4"); connectCorridor("C_4F_3","E_4F");
    }

    private void init5FGraph() {
        addNavNode("C_5F_1","5F",140,282); addNavNode("C_5F_2","5F",300,282); addNavNode("C_5F_3","5F",460,282);
        addNavNode("C_5F_4","5F",620,282); addNavNode("C_5F_5","5F",780,282); addNavNode("C_5F_U2","5F",300,208);
        addNavNode("C_5F_U3","5F",460,208); addNavNode("C_5F_U5","5F",780,208); addNavNode("C_5F_D1","5F",140,310);
        addNavNode("C_5F_D3","5F",460,310); addNavNode("C_5F_D4","5F",620,310); addNavNode("E_5F","5F",460,282);
        connectCorridor("C_5F_1","C_5F_2"); connectCorridor("C_5F_2","C_5F_3"); connectCorridor("C_5F_3","C_5F_4");
        connectCorridor("C_5F_4","C_5F_5"); connectCorridor("C_5F_2","C_5F_U2"); connectCorridor("C_5F_3","C_5F_U3");
        connectCorridor("C_5F_5","C_5F_U5"); connectCorridor("C_5F_1","C_5F_D1"); connectCorridor("C_5F_3","C_5F_D3");
        connectCorridor("C_5F_4","C_5F_D4"); connectCorridor("C_5F_3","E_5F");
    }

    private void initFacilities() {
        facilitiesByFloor.clear();

        for (String floor : new String[]{"B1","1F","2F","3F","4F","5F"}) {
            addExistingFacility("FAC_ELEV_" + floor, floor + "电梯厅", "elevator", floor, "E_" + floor);
        }

        // Restroom icons centered on their room rectangles (room handles clicks & nav)
        addFacilityAt("FAC_B1_REST","卫生间","restroom","B1", 83,266);
        addFacilityAt("FAC_1F_REST","卫生间","restroom","1F", 75,272);
        addFacilityAt("FAC_2F_REST","卫生间","restroom","2F", 75,270);
        addFacilityAt("FAC_3F_REST","卫生间","restroom","3F", 81,270);
        addFacilityAt("FAC_4F_REST","卫生间","restroom","4F", 75,272);
        addFacilityAt("FAC_5F_REST","卫生间","restroom","5F", 75,272);

        addFacility("FAC_B1_STAIR","楼梯间","staircase","B1",640,280,"C_B1_5");
        addFacility("FAC_B1_EXIT","安全出口","exit","B1",690,200,"C_B1_U4");
        addFacility("FAC_B1_ESC","扶梯","escalator","B1",230,270,"C_B1_2");
        addFacility("FAC_B1_ACC","无障碍","unaccessibility","B1",390,280,"C_B1_3");

        addFacility("FAC_1F_STAIR","楼梯间","staircase","1F",815,286,"C_1F_7");
        addFacility("FAC_1F_EXIT","安全出口","exit","1F",792,226,"C_1F_7");
        addFacility("FAC_1F_ESC","扶梯","escalator","1F",330,248,"C_1F_3");
        addFacility("FAC_1F_ACC","无障碍","unaccessibility","1F",490,286,"C_1F_4");

        addFacility("FAC_2F_STAIR","楼梯间","staircase","2F",765,280,"C_2F_6");
        addFacility("FAC_2F_EXIT","安全出口","exit","2F",760,226,"C_2F_6");
        addFacility("FAC_2F_ESC","扶梯","escalator","2F",230,248,"C_2F_2");
        addFacility("FAC_2F_ACC","无障碍","unaccessibility","2F",530,280,"C_2F_4");

        addFacility("FAC_3F_STAIR","楼梯间","staircase","3F",705,280,"C_3F_5");
        addFacility("FAC_3F_EXIT","安全出口","exit","3F",700,228,"C_3F_5");
        addFacility("FAC_3F_ESC","扶梯","escalator","3F",280,248,"C_3F_2");
        addFacility("FAC_3F_ACC","无障碍","unaccessibility","3F",460,280,"C_3F_3");

        addFacility("FAC_4F_STAIR","楼梯间","staircase","4F",695,282,"C_4F_5");
        addFacility("FAC_4F_EXIT","安全出口","exit","4F",690,228,"C_4F_5");
        addFacility("FAC_4F_ESC","扶梯","escalator","4F",270,248,"C_4F_2");
        addFacility("FAC_4F_ACC","无障碍","unaccessibility","4F",450,282,"C_4F_3");

        addFacility("FAC_5F_STAIR","楼梯间","staircase","5F",785,282,"C_5F_5");
        addFacility("FAC_5F_EXIT","安全出口","exit","5F",780,228,"C_5F_5");
        addFacility("FAC_5F_ESC","扶梯","escalator","5F",300,248,"C_5F_2");
        addFacility("FAC_5F_ACC","无障碍","unaccessibility","5F",500,282,"C_5F_3");

        // Connect staircases between adjacent floors (weight 12, slower than elevator)
        connectNav("FAC_B1_STAIR","FAC_1F_STAIR",12, false);
        connectNav("FAC_1F_STAIR","FAC_2F_STAIR",12, false);
        connectNav("FAC_2F_STAIR","FAC_3F_STAIR",12, false);
        connectNav("FAC_3F_STAIR","FAC_4F_STAIR",12, false);
        connectNav("FAC_4F_STAIR","FAC_5F_STAIR",12, false);

        // Connect escalators between adjacent floors (weight 8, faster than stairs)
        connectNav("FAC_B1_ESC","FAC_1F_ESC",8, false);
        connectNav("FAC_1F_ESC","FAC_2F_ESC",8, false);
        connectNav("FAC_2F_ESC","FAC_3F_ESC",8, false);
        connectNav("FAC_3F_ESC","FAC_4F_ESC",8, false);
        connectNav("FAC_4F_ESC","FAC_5F_ESC",8, false);
    }

    private void addExistingFacility(String id, String name, String type, String floor, String nodeId) {
        Point2D p = navNodePoints.get(nodeId);
        if (p == null) return;
        facilitiesByFloor.computeIfAbsent(floor, k -> new ArrayList<>())
            .add(new FacilityNode(id, name, type, floor, p.getX(), p.getY(), nodeId));
    }

    /** Place a facility icon at an explicit raw (pre-scale) coordinate, without creating a nav node. */
    private void addFacilityAt(String id, String name, String type, String floor, double rawX, double rawY) {
        facilitiesByFloor.computeIfAbsent(floor, k -> new ArrayList<>())
            .add(new FacilityNode(id, name, type, floor, sx(rawX), sy(rawY), id));
    }

    private void addFacility(String id, String name, String type, String floor, double x, double y, String connectNodeId) {
        addNavNode(id, floor, x, y);
        connectNav(id, connectNodeId, 1, false);
        Point2D p = navNodePoints.get(id);
        if (p == null) return;
        facilitiesByFloor.computeIfAbsent(floor, k -> new ArrayList<>())
            .add(new FacilityNode(id, name, type, floor, p.getX(), p.getY(), id));
    }

    private void addNavNode(String id, String floor, double x, double y) {
        navNodePoints.put(id, new Point2D(sx(x), sy(y)));
        navNodeFloor.put(id, floor);
        navAdj.putIfAbsent(id, new HashMap<>());
    }

    private void connectCorridor(String a, String b) {
        int weight = scaledDistance(a, b);
        connectNav(a, b, weight, true);
    }

    /**
     * For every same-floor corridor edge, insert a midpoint node to double
     * the number of search points. This improves path rendering precision.
     * Called after all floor graphs are built, before facilities/doors are added.
     */
    private void subdivideCorridors() {
        Set<String> seen = new HashSet<>();
        List<String[]> toSubdivide = new ArrayList<>();

        for (String a : new ArrayList<>(navAdj.keySet())) {
            String fa = navNodeFloor.get(a);
            if (fa == null) continue;
            for (String b : new ArrayList<>(navAdj.getOrDefault(a, Collections.emptyMap()).keySet())) {
                String fb = navNodeFloor.get(b);
                if (!fa.equals(fb)) continue;
                String key = a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a;
                if (seen.add(key)) {
                    toSubdivide.add(new String[]{a, b, fa});
                }
            }
        }

        int idx = 0;
        for (String[] edge : toSubdivide) {
            String a = edge[0], b = edge[1], floor = edge[2];
            Point2D pa = navNodePoints.get(a), pb = navNodePoints.get(b);
            if (pa == null || pb == null) continue;

            double mx = (pa.getX() + pb.getX()) / 2.0;
            double my = (pa.getY() + pb.getY()) / 2.0;
            String midId = "MID_" + (idx++);

            navNodePoints.put(midId, new Point2D(mx, my));
            navNodeFloor.put(midId, floor);
            navAdj.putIfAbsent(midId, new HashMap<>());

            int origWeight = navAdj.get(a).getOrDefault(b, 2);
            int half = Math.max(1, origWeight / 2);

            navAdj.get(a).remove(b);
            navAdj.get(b).remove(a);

            navAdj.get(a).put(midId, half);
            navAdj.get(midId).put(a, half);
            navAdj.get(b).put(midId, half);
            navAdj.get(midId).put(b, half);
        }
    }

    private void connectNav(String a, String b, int weight, boolean drawAsCorridor) {
        navAdj.get(a).put(b, weight);
        navAdj.get(b).put(a, weight);

        if (!drawAsCorridor) return;
        String fa = navNodeFloor.get(a), fb = navNodeFloor.get(b);
        if (fa == null || !fa.equals(fb)) return;
        floorCorridorSegments.computeIfAbsent(fa, k -> new ArrayList<>()).add(new String[]{a, b});
    }

    private int scaledDistance(String a, String b) {
        Point2D pa = navNodePoints.get(a), pb = navNodePoints.get(b);
        if (pa == null || pb == null) return 1;
        return Math.max(1, (int)Math.round(pa.distance(pb) / 30.0));
    }

    private double sx(double x) { return x * scaleX + offsetX; }
    private double sy(double y) { return y * scaleY + offsetY; }
    private double sw(double w) { return w * scaleX; }
    private double sh(double h) { return h * scaleY; }
}
