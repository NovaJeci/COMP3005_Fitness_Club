package models;

import jakarta.persistence.*;

@Entity
@Table(name = "pt_session")
public class PTSession {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "trainer_id", nullable = false)
    private Trainer trainer;
    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "room_booking_id", nullable = false, unique = true)
    private RoomBooking roomBooking;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status = BookingStatus.SCHEDULED;

    public PTSession() {
    }

    public PTSession(Member m, Trainer t, RoomBooking b) {
        member = m;
        trainer = t;
        roomBooking = b;
    }

    public Long getId() {
        return id;
    }

    public Member getMember() {
        return member;
    }

    public Trainer getTrainer() {
        return trainer;
    }

    public RoomBooking getRoomBooking() {
        return roomBooking;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus s) {
        status = s;
    }
}
