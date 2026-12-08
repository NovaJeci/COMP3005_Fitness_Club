
package models;

import jakarta.persistence.*;
import org.hibernate.annotations.Check;

@Entity
@Table(name = "room")
@Check(constraints = "capacity > 0") //data integrity and validation
public class Room {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(nullable = false)
    private int capacity;

    @Column(name = "room_type", nullable = false, length = 50)
    private String roomType;

    public Room() {}

    public Room(String name, int capacity, String roomType) {
        this.name = name;
        this.capacity = capacity;
        this.roomType = roomType;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String v) { this.name = v; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int v) { this.capacity = v; }
    public String getRoomType() { return roomType; }
    public void setRoomType(String v) { this.roomType = v; }

    @Override
    public String toString() {
        return "Room{id=" + id + ", name=" + name
                + ", capacity=" + capacity
                + ", type=" + roomType + "}";
    }
}

