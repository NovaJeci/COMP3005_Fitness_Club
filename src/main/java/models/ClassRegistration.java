package models;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "class_registration",
        uniqueConstraints = @UniqueConstraint(columnNames = {"member_id", "class_id"}))
public class ClassRegistration {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id")
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_id")
    private GroupClass groupClass;

    @Column(name = "registered_at", nullable = false)
    private LocalDateTime registeredAt = LocalDateTime.now();

    public ClassRegistration() {}
    public ClassRegistration(Member member, GroupClass groupClass) {
        this.member = member; this.groupClass = groupClass;
    }

    public Long getId() { return id; }
    public Member getMember() { return member; }
    public GroupClass getGroupClass() { return groupClass; }
    public LocalDateTime getRegisteredAt() { return registeredAt; }
}