package models;

import jakarta.persistence.*;

@Entity
@Table(name = "equipment")
public class Equipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private EquipmentStatus status = EquipmentStatus.OPERATIONAL;

    public Equipment() {}

    public Equipment(Room room, String name) {
        this.room = room;
        this.name = name;
    }

    public Long getId() { return id; }
    public Room getRoom() { return room; }
    public void setRoom(Room v) { this.room = v; }
    public String getName() { return name; }
    public void setName(String v) { this.name = v; }
    public EquipmentStatus getStatus() { return status; }
    public void setStatus(EquipmentStatus v) { this.status = v; }

    @Override
    public String toString() {
        return "Equipment{id=" + id
                + ", name=" + name
                + ", status=" + status + "}";
    }
}

