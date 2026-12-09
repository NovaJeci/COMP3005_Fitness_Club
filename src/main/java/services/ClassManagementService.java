package services;

import jakarta.persistence.LockModeType;
import models.*;
import org.hibernate.Session;
import util.Tx;
import java.time.LocalDateTime;
import java.util.List;
import static services.TrainerService.require;

public class ClassManagementService {
    public List<String> list() {
        return Tx.execute(s -> s.createQuery("from GroupClass c order by c.roomBooking.startTime, c.id", GroupClass.class)
                .list().stream().map(c -> "Class #" + c.getId() + " | " + c.getName()
                        + " | " + c.getTrainer().getFirstName() + " " + c.getTrainer().getLastName()
                        + " | " + c.getRoomBooking().getRoom().getName() + " | " + c.getStartTime()
                        + " - " + c.getEndTime() + " | Capacity: " + c.getCapacity() + " | " + c.getStatus()).toList());
    }

    public Long create(String name, int capacity, Long trainerId, Long roomId, LocalDateTime start, LocalDateTime end) {
        validateDetails(name, capacity);
        require(start != null && end != null && end.isAfter(start) && start.isAfter(LocalDateTime.now()), "Choose a valid future time range.");
        return Tx.execute(s -> {
            Trainer trainer = TrainerService.lock(s, trainerId);
            validateTrainer(s, trainerId, start, end, null);
            RoomBooking booking = RoomBookingService.reserveRoom(s, roomId, start, end);
            require(capacity <= booking.getRoom().getCapacity(), "Class capacity exceeds room capacity.");
            GroupClass c = new GroupClass(name.trim(), capacity, trainer, booking);
            s.persist(c);
            return c.getId();
        });
    }

    public void updateDetails(Long classId, String name, int capacity) {
        validateDetails(name, capacity);
        Tx.run(s -> {
            GroupClass c = editableClass(s, classId);
            require(capacity <= c.getRoomBooking().getRoom().getCapacity(), "Class capacity exceeds room capacity.");
            require(capacity >= registrations(s, classId), "Capacity cannot be below existing registrations.");
            c.setName(name.trim());
            c.setCapacity(capacity);
        });
    }

    // Rescheduling an unregistered class avoids silently moving members' appointments.
    public void reschedule(Long classId, Long roomId, LocalDateTime start, LocalDateTime end) {
        require(start != null && end != null && end.isAfter(start) && start.isAfter(LocalDateTime.now()), "Choose a valid future time range.");
        Tx.run(s -> {
            GroupClass original = s.find(GroupClass.class, classId);
            require(original != null, "Class not found.");
            Long trainerId = original.getTrainer().getId();
            TrainerService.lock(s, trainerId);
            GroupClass c = editableClass(s, classId);
            require(registrations(s, classId) == 0, "Cannot reschedule a class with existing registrations; cancel it instead.");
            validateTrainer(s, trainerId, start, end, classId);
            RoomBooking b = c.getRoomBooking();
            Room room = s.find(Room.class, roomId, LockModeType.PESSIMISTIC_WRITE);
            require(room != null, "Room not found.");
            require(c.getCapacity() <= room.getCapacity(), "Class capacity exceeds room capacity.");
            long conflicts = s.createQuery("select count(b) from RoomBooking b where b.id <> :id and b.room.id = :room and b.status = :status and b.startTime < :end and b.endTime > :start", Long.class)
                    .setParameter("id", b.getId()).setParameter("room", roomId).setParameter("status", BookingStatus.SCHEDULED)
                    .setParameter("start", start).setParameter("end", end).getSingleResult();
            require(conflicts == 0, "Room is already booked during this time.");
            b.setRoom(room); b.setStartTime(start); b.setEndTime(end);
        });
    }

    public void cancel(Long classId) {
        Tx.run(s -> {
            GroupClass c = editableClass(s, classId);
            c.setStatus(ClassStatus.CANCELLED);
            c.getRoomBooking().setStatus(BookingStatus.CANCELLED);
        });
    }

    private GroupClass editableClass(Session s, Long id) {
        GroupClass c = s.find(GroupClass.class, id, LockModeType.PESSIMISTIC_WRITE);
        require(c != null, "Class not found.");
        // Refresh after acquiring the row lock if it was already loaded in this session.
        s.refresh(c, LockModeType.PESSIMISTIC_WRITE);
        require(c.getStatus() == ClassStatus.SCHEDULED && c.getRoomBooking().getStatus() == BookingStatus.SCHEDULED, "Class is already cancelled.");
        require(c.getStartTime().isAfter(LocalDateTime.now()), "Class has already started.");
        return c;
    }

    private long registrations(Session s, Long id) {
        return s.createQuery("select count(r) from ClassRegistration r where r.groupClass.id = :id", Long.class)
                .setParameter("id", id).getSingleResult();
    }

    private void validateDetails(String name, int capacity) {
        require(name != null && !name.isBlank() && name.trim().length() <= 100, "Enter a valid class name.");
        require(capacity > 0, "Capacity must be positive.");
    }

    private void validateTrainer(Session s, Long id, LocalDateTime start, LocalDateTime end, Long exclude) {
        require(TrainerService.windows(s, id).stream().anyMatch(a -> a.covers(start, end)), "Trainer is unavailable.");
        long pt = s.createQuery("select count(p) from PTSession p where p.trainer.id = :id and p.status = :status and p.roomBooking.status = :status and p.roomBooking.startTime < :end and p.roomBooking.endTime > :start", Long.class)
                .setParameter("id", id).setParameter("status", BookingStatus.SCHEDULED)
                .setParameter("start", start).setParameter("end", end).getSingleResult();
        require(pt == 0, "Trainer already has a PT session at this time.");
        String hql = "select count(c) from GroupClass c where c.trainer.id = :id and c.status = :status and c.roomBooking.startTime < :end and c.roomBooking.endTime > :start";
        if (exclude != null) hql += " and c.id <> :exclude";
        var q = s.createQuery(hql, Long.class).setParameter("id", id).setParameter("status", ClassStatus.SCHEDULED)
                .setParameter("start", start).setParameter("end", end);
        if (exclude != null) q.setParameter("exclude", exclude);
        require(q.getSingleResult() == 0, "Trainer already has a class at this time.");
    }
}
