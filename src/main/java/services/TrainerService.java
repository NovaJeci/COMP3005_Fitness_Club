package services;

import models.*;
import util.*;
import org.hibernate.Session;
import jakarta.persistence.LockModeType;

import java.time.*;
import java.util.*;

public class TrainerService {
    static void require(boolean ok, String msg) {
        if (!ok) throw new BusinessRuleException(msg);
    }

    static Trainer lock(Session s, Long id) {
        Trainer t = s.find(Trainer.class, id, LockModeType.PESSIMISTIC_WRITE);
        require(t != null, "Trainer not found.");
        return t;
    }

    public List<Trainer> trainers() {
        return Tx.execute(s -> s.createQuery("from Trainer order by id", Trainer.class).list());
    }

    static List<TrainerAvailability> windows(Session s, Long id) {
        return s.createQuery("from TrainerAvailability a where a.trainer.id=:id order by a.id", TrainerAvailability.class).setParameter("id", id).list();
    }

    public List<TrainerAvailability> availability(Long id) {
        return Tx.execute(s -> windows(s, id));
    }

    public void saveAvailability(Long id, Long windowId, Integer day, LocalDate date, LocalTime start, LocalTime end) {
        require(start != null && end != null && start.isBefore(end), "End must be after start.");
        require(date == null ? day != null && day >= 1 && day <= 7 : day == null && !date.isBefore(LocalDate.now()), "Invalid day/date.");
        Tx.run(s -> {
            Trainer t = lock(s, id);
            List<TrainerAvailability> all = windows(s, id);
            TrainerAvailability existing = null;
            for (var a : all) {
                if (a.getId().equals(windowId)) {
                    existing = a;
                    continue;
                }
                require(!a.overlaps(day, date, start, end), "Availability overlaps another window.");
            }
            require(windowId == null || existing != null, "Availability not found.");
            if (existing == null) {
                existing = new TrainerAvailability(t, day, date, start, end);
                s.persist(existing);
            } else existing.change(day, date, start, end);
            for (var p : PTService.sessions(s, id, true)) {
                var b = p.getRoomBooking();
                if (b.getStatus() == BookingStatus.SCHEDULED && b.getStartTime().isAfter(LocalDateTime.now()))
                    require(windows(s, id).stream().anyMatch(a -> a.covers(b.getStartTime(), b.getEndTime())), "Change would invalidate an existing PT session.");
            }
        });
    }

    public List<String> schedule(Long id) {
        return Tx.execute(s -> {
            List<String> out = new ArrayList<>();
            for (var p : PTService.sessions(s, id, true)) out.add(PTService.describe(p));
            if (hasClassTrainer(s))
                for (var c : s.createQuery("from GroupClass c where c.trainer.id=:id order by c.startTime", GroupClass.class).setParameter("id", id).list())
                    out.add("Class #" + c.getId() + " | " + c.getName() + " | " + c.getStartTime() + " - " + c.getEndTime() + " | " + c.getStatus());
            return out;
        });
    }

    static boolean hasClassTrainer(Session s) {
        return s.getSessionFactory().getMetamodel().entity(GroupClass.class).getAttributes().stream().anyMatch(a -> a.getName().equals("trainer"));
    }

    public List<String> lookup(Long id, String name) {
        return Tx.execute(s -> {
            List<String> out = new ArrayList<>();
            for (var m : s.createQuery("select distinct p.member from PTSession p where p.trainer.id=:id and p.status=:status and p.roomBooking.status=:status and lower(concat(concat(p.member.firstName,' '),p.member.lastName)) like :name", Member.class).setParameter("id", id).setParameter("status", BookingStatus.SCHEDULED).setParameter("name", "%" + name.toLowerCase(Locale.ROOT) + "%").list()) {
                out.add(m.getFirstName() + " " + m.getLastName());
                for (var g : s.createQuery("from FitnessGoal g where g.member.id=:id and g.status=:status", FitnessGoal.class).setParameter("id", m.getId()).setParameter("status", GoalStatus.ACTIVE).list())
                    out.add("  Goal: " + g.getMetricType() + " " + g.getTargetValue());
                Set<MetricType> seen = new HashSet<>();
                for (var h : s.createQuery("from HealthMetric h where h.member.id=:id order by h.recordedAt desc,h.id desc", HealthMetric.class).setParameter("id", m.getId()).list())
                    if (seen.add(h.getMetricType()))
                        out.add("  Latest: " + h.getMetricType() + " " + h.getMetricValue() + " @ " + h.getRecordedAt());
            }
            return out;
        });
    }
}
