package app;

import models.FitnessGoal;
import models.Gender;
import models.HealthMetric;
import models.Member;
import models.MetricType;
import util.Tx;
import models.GroupClass;
import models.ClassRegistration;
import models.Room;
import models.RoomBooking;
import models.Trainer;
import models.TrainerAvailability;
import java.time.LocalTime;

import org.hibernate.Session;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * Seeds sample data for the Member side of the application.
 *
 * Person C can later extend this class with seed data
 * for the other entities.
 */
public final class DataSeeder {

    private DataSeeder() {
    }

    private record GoalData(MetricType type, double target,
                            LocalDate start, LocalDate targetDate) {
    }

    private record MetricData(MetricType type, double value,
                              LocalDateTime recordedAt) {
    }

    /**
     * Seeds Member, FitnessGoal, and HealthMetric data.
     * Members whose seed email already exists are skipped,
     * so this is safe to run more than once.
     */
    public static void seedMemberData() {
        Tx.run(session -> {

            seedMember(session, "Aisha", "Khan", "aisha.khan@example.com",
                    "416-555-0101", LocalDate.of(2001, 4, 12), Gender.FEMALE,
                    List.of(
                            new GoalData(MetricType.WEIGHT, 65.0,
                                    LocalDate.of(2026, 9, 1), LocalDate.of(2027, 3, 1))),
                    List.of(
                            new MetricData(MetricType.WEIGHT, 72.0, LocalDateTime.of(2026, 9, 1, 9, 0)),
                            new MetricData(MetricType.WEIGHT, 70.5, LocalDateTime.of(2026, 10, 1, 9, 0)),
                            new MetricData(MetricType.WEIGHT, 68.8, LocalDateTime.of(2026, 11, 1, 9, 0)),
                            new MetricData(MetricType.HEART_RATE, 72.0, LocalDateTime.of(2026, 11, 15, 10, 0))));

            seedMember(session, "Daniel", "Chen", "daniel.chen@example.com",
                    "416-555-0102", LocalDate.of(1998, 8, 23), Gender.MALE,
                    List.of(
                            new GoalData(MetricType.HEART_RATE, 65.0,
                                    LocalDate.of(2026, 10, 1), LocalDate.of(2027, 2, 1)),
                            new GoalData(MetricType.WEIGHT, 78.0,
                                    LocalDate.of(2026, 10, 1), LocalDate.of(2027, 4, 1))),
                    List.of(
                            new MetricData(MetricType.WEIGHT, 84.0, LocalDateTime.of(2026, 9, 10, 8, 30)),
                            new MetricData(MetricType.WEIGHT, 82.5, LocalDateTime.of(2026, 10, 10, 8, 30)),
                            new MetricData(MetricType.HEART_RATE, 74.0, LocalDateTime.of(2026, 10, 10, 8, 45)),
                            new MetricData(MetricType.HEART_RATE, 68.0, LocalDateTime.of(2026, 11, 10, 8, 45))));

            seedMember(session, "Sofia", "Martinez", "sofia.martinez@example.com",
                    "416-555-0103", LocalDate.of(2003, 2, 17), Gender.FEMALE,
                    List.of(
                            new GoalData(MetricType.BODY_FAT, 24.0,
                                    LocalDate.of(2026, 9, 15), LocalDate.of(2027, 3, 15))),
                    List.of(
                            new MetricData(MetricType.BODY_FAT, 29.0, LocalDateTime.of(2026, 9, 15, 11, 0)),
                            new MetricData(MetricType.BODY_FAT, 27.5, LocalDateTime.of(2026, 10, 15, 11, 0)),
                            new MetricData(MetricType.BODY_FAT, 26.2, LocalDateTime.of(2026, 11, 15, 11, 0)),
                            new MetricData(MetricType.HEIGHT, 168.0, LocalDateTime.of(2026, 11, 15, 11, 15))));

            seedMember(session, "Ethan", "Wilson", "ethan.wilson@example.com",
                    "416-555-0104", LocalDate.of(1995, 11, 5), Gender.MALE,
                    List.of(
                            new GoalData(MetricType.WEIGHT, 85.0,
                                    LocalDate.of(2026, 8, 1), LocalDate.of(2027, 2, 1))),
                    List.of(
                            new MetricData(MetricType.WEIGHT, 91.0, LocalDateTime.of(2026, 8, 1, 7, 30)),
                            new MetricData(MetricType.WEIGHT, 89.5, LocalDateTime.of(2026, 9, 1, 7, 30)),
                            new MetricData(MetricType.WEIGHT, 87.5, LocalDateTime.of(2026, 10, 1, 7, 30)),
                            new MetricData(MetricType.WEIGHT, 86.2, LocalDateTime.of(2026, 11, 1, 7, 30))));

            seedMember(session, "Maya", "Patel", "maya.patel@example.com",
                    "416-555-0105", LocalDate.of(2000, 6, 30), Gender.FEMALE,
                    List.of(
                            new GoalData(MetricType.HEART_RATE, 62.0,
                                    LocalDate.of(2026, 10, 1), LocalDate.of(2027, 1, 15)),
                            new GoalData(MetricType.WEIGHT, 62.0,
                                    LocalDate.of(2026, 10, 1), LocalDate.of(2027, 2, 1))),
                    List.of(
                            new MetricData(MetricType.HEIGHT, 165.0, LocalDateTime.of(2026, 10, 1, 9, 15)),
                            new MetricData(MetricType.HEART_RATE, 78.0, LocalDateTime.of(2026, 10, 1, 9, 30)),
                            new MetricData(MetricType.HEART_RATE, 70.0, LocalDateTime.of(2026, 11, 1, 9, 30)),
                            new MetricData(MetricType.HEART_RATE, 64.0, LocalDateTime.of(2026, 11, 20, 9, 30)),
                            new MetricData(MetricType.WEIGHT, 68.0, LocalDateTime.of(2026, 10, 1, 9, 45)),
                            new MetricData(MetricType.WEIGHT, 66.5, LocalDateTime.of(2026, 11, 1, 9, 45))));
        });
    }

    /**
     * Creates one member with its goals and health metrics.
     */
    private static void seedMember(Session session,
                                   String firstName, String lastName,
                                   String email, String phone,
                                   LocalDate dateOfBirth, Gender gender,
                                   List<GoalData> goals,
                                   List<MetricData> metrics) {

        // Skip members that were already seeded.
        Member existing = session.createQuery(
                        "from Member m where m.email = :email", Member.class)
                .setParameter("email", email)
                .uniqueResult();
        if (existing != null) {
            return;
        }

        Member member = new Member(firstName, lastName, email, dateOfBirth);
        member.setPhone(phone);
        member.setGender(gender);

        // Registered at the time of their first recorded metric, so history
        // never predates registration.
        LocalDateTime firstRecord = metrics.stream()
                .map(MetricData::recordedAt)
                .min(Comparator.naturalOrder())
                .orElse(LocalDateTime.now());
        member.setRegisteredAt(firstRecord);

        for (GoalData g : goals) {
            member.getGoals().add(new FitnessGoal(
                    member, g.type(), g.target(), g.start(), g.targetDate()));
        }

        for (MetricData m : metrics) {
            HealthMetric metric = new HealthMetric(member, m.type(), m.value());
            metric.setRecordedAt(m.recordedAt());
            member.getMetrics().add(metric);
        }

        // Member owns the cascade (CascadeType.ALL), so goals and metrics
        // are persisted along with it.
        session.persist(member);
    }

    public static void seedClassData() {
        Tx.run(session -> {
            Long n = session.createQuery("select count(c) from GroupClass c", Long.class).getSingleResult();
            if (n > 0) return;
            Trainer trainer = session.createQuery("from Trainer t where t.email = :email", Trainer.class)
                    .setParameter("email", "jamie@fitnessclub.example").getSingleResult();
            Room room = session.createQuery("from Room r where r.name = :name", Room.class)
                    .setParameter("name", "Main Gym").getSingleResult();
            if (session.createQuery("select count(a) from TrainerAvailability a where a.trainer = :t", Long.class)
                    .setParameter("t", trainer).getSingleResult() == 0) {
                for (int day = 1; day <= 7; day++) {
                    session.persist(new TrainerAvailability(trainer, day, null, LocalTime.of(8,0), LocalTime.of(20,0)));
                }
            }
            LocalDate today = LocalDate.now();
            GroupClass yoga = seedClass(session, trainer, room, "Morning Yoga", today.minusDays(18).atTime(9,0), 10);
            GroupClass hiit = seedClass(session, trainer, room, "HIIT Blast", today.minusDays(11).atTime(18,0), 10);
            GroupClass spin = seedClass(session, trainer, room, "Spin Class", today.plusDays(2).atTime(18,0), 2);
            GroupClass pilates = seedClass(session, trainer, room, "Pilates", today.plusDays(4).atTime(10,0), 12);

            register(session, "aisha.khan@example.com", yoga);
            register(session, "daniel.chen@example.com", yoga);
            register(session, "daniel.chen@example.com", hiit);
            register(session, "maya.patel@example.com", spin);
            register(session, "ethan.wilson@example.com", spin);   // Spin is now full
        });
    }

    private static GroupClass seedClass(Session session, Trainer trainer, Room room, String name,
                                        LocalDateTime start, int capacity) {
        RoomBooking booking = new RoomBooking(room, start, start.plusHours(1));
        session.persist(booking);
        GroupClass groupClass = new GroupClass(name, capacity, trainer, booking);
        session.persist(groupClass);
        return groupClass;
    }

    private static void register(Session session, String email, GroupClass c) {
        Member m = session.createQuery("from Member m where m.email = :e", Member.class)
                .setParameter("e", email).uniqueResult();
        if (m != null) session.persist(new ClassRegistration(m, c));
    }
}