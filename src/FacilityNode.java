public class FacilityNode {
    public String id, name, type, floor, navNodeId;
    public double x, y;

    public FacilityNode(String id, String name, String type, String floor, double x, double y, String navNodeId) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.floor = floor;
        this.x = x;
        this.y = y;
        this.navNodeId = navNodeId;
    }
}
