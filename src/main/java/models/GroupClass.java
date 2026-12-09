package models;

import jakarta.persistence.*;
import org.hibernate.annotations.Check;
import java.time.LocalDateTime;

@Entity
@Table(name = "group_class")
@Check(constraints = "capacity > 0")
public class GroupClass {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 100)
    private String name;
    @Column(nullable = false)
    private int capacity;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private ClassStatus status = ClassStatus.SCHEDULED;
    @ManyToOne(optional = false)
    @JoinColumn(name = "trainer_id", nullable = false)
    private Trainer trainer;
    @OneToOne(optional = false)
    @JoinColumn(name = "room_booking_id", nullable = false, unique = true)
    private RoomBooking roomBooking;

    public GroupClass() {}
    public GroupClass(String name, int capacity, Trainer trainer, RoomBooking roomBooking) {
        this.name = name;
        this.capacity = capacity;
        this.trainer = trainer;
        this.roomBooking = roomBooking;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public ClassStatus getStatus() { return status; }
    public void setStatus(ClassStatus status) { this.status = status; }
    public Trainer getTrainer() { return trainer; }
    public RoomBooking getRoomBooking() { return roomBooking; }
    public LocalDateTime getStartTime() { return roomBooking.getStartTime(); }
    public LocalDateTime getEndTime() { return roomBooking.getEndTime(); }

    @Override
    public String toString() { return name + " @ " + getStartTime(); }
}
