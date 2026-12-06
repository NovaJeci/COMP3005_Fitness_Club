package models;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// TEMPORARY minimal version. Person C extends it (trainer, roomBooking) without renaming these fields.
@Entity
@Table(name = "group_class")
public class GroupClass {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(nullable = false)
    private int capacity;

    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private ClassStatus status = ClassStatus.SCHEDULED;

    public GroupClass() {}

    public GroupClass(String name, LocalDateTime startTime, LocalDateTime endTime, int capacity) {
        this.name = name; this.startTime = startTime; this.endTime = endTime; this.capacity = capacity;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public int getCapacity() { return capacity; }
    public ClassStatus getStatus() { return status; }
    public void setStatus(ClassStatus s) { this.status = s; }

    @Override
    public String toString() { return name + " @ " + startTime; }
}