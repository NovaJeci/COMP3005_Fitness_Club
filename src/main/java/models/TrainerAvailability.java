package models;

import jakarta.persistence.*;

import java.time.*;

@Entity
@Table(name = "trainer_availability")
@org.hibernate.annotations.Check(constraints = "end_time > start_time and ((type = 'RECURRING' and day_of_week between 1 and 7 and available_date is null) or (type = 'ONE_OFF' and day_of_week is null and available_date is not null))")
public class TrainerAvailability {
    public enum Type {RECURRING, ONE_OFF}

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "trainer_id", nullable = false)
    private Trainer trainer;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type type;
    @Column(name = "day_of_week")
    private Integer dayOfWeek;
    @Column(name = "available_date")
    private LocalDate availableDate;
    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;
    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    public TrainerAvailability() {
    }

    public TrainerAvailability(Trainer trainer, Integer day, LocalDate date, LocalTime start, LocalTime end) {
        this.trainer = trainer;
        change(day, date, start, end);
    }

    public void change(Integer day, LocalDate date, LocalTime start, LocalTime end) {
        type = date == null ? Type.RECURRING : Type.ONE_OFF;
        dayOfWeek = day;
        availableDate = date;
        startTime = start;
        endTime = end;
    }

    public Long getId() {
        return id;
    }

    public Trainer getTrainer() {
        return trainer;
    }

    public boolean applies(LocalDate date) {
        return availableDate != null ? availableDate.equals(date) : dayOfWeek == date.getDayOfWeek().getValue();
    }

    public boolean covers(LocalDateTime start, LocalDateTime end) {
        return start.toLocalDate().equals(end.toLocalDate()) && applies(start.toLocalDate()) && !start.toLocalTime().isBefore(startTime) && !end.toLocalTime().isAfter(endTime);
    }

    public boolean overlaps(Integer day, LocalDate date, LocalTime start, LocalTime end) {
        boolean same = date != null ? applies(date) : availableDate != null ? availableDate.getDayOfWeek().getValue() == day : dayOfWeek.equals(day);
        return same && start.isBefore(endTime) && end.isAfter(startTime);
    }

    public String toString() {
        return id + ": " + (availableDate != null ? availableDate : DayOfWeek.of(dayOfWeek)) + " " + startTime + " - " + endTime;
    }
}
