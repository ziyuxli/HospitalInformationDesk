public class Department {
    public String id, name, nameEn, floor, phone, category;
    // category: emergency/surgery/internal/imaging/pharmacy/women/children/facility/toilet/elevator/stairs/exit
    public Department(String id, String name, String nameEn, String floor, String phone, String category) {
        this.id=id; this.name=name; this.nameEn=nameEn; this.floor=floor; this.phone=phone; this.category=category;
    }
}