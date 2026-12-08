package services;

import models.*;
import util.*;
import org.hibernate.Session;
import jakarta.persistence.LockModeType;

import java.time.*;
import java.util.*;

import static services.TrainerService.require;

public class PTService {
    static List<PTSession> sessions(Session s, Long id, boolean trainer) {
        return s.createQuery("from PTSession p join fetch p.member join fetch p.trainer join fetch p.roomBooking b join fetch b.room where p." + (trainer ? "trainer" : "member") + ".id=:id order by b.startTime", PTSession.class).setParameter("id", id).list();
    }

    static String describe(PTSession p) {
        var b = p.getRoomBooking();
        return "PT #" + p.getId() + " | " + p.getMember().getFirstName() + " " + p.getMember().getLastName() + " | " + p.getTrainer().getFirstName() + " | " + b.getRoom().getName() + " | " + b.getStartTime() + " - " + b.getEndTime() + " | " + (b.getStatus() == BookingStatus.CANCELLED ? b.getStatus() : p.getStatus());
    }

    public List<String> list(Long member) {
        return Tx.execute(s -> sessions(s, member, false).stream().map(PTService::describe).toList());
    }

    private void validate(Session s, Long member, Long trainer, LocalDateTime start, Long exclude) {
        require(start != null && start.isAfter(LocalDateTime.now()), "Choose a future start.");
        var end = start.plusHours(1);
        require(TrainerService.windows(s, trainer).stream().anyMatch(a -> a.covers(start, end)), "Trainer is unavailable.");
        for (var p : sessions(s, trainer, true)) check(p, start, end, exclude);
        for (var p : sessions(s, member, false)) check(p, start, end, exclude);
        Long count = s.createQuery("select count(r) from ClassRegistration r where r.member.id=:id and r.groupClass.status=:status and r.groupClass.startTime < :end and r.groupClass.endTime > :start", Long.class).setParameter("id", member).setParameter("status", ClassStatus.SCHEDULED).setParameter("end", end).setParameter("start", start).getSingleResult();
        require(count == 0, "Member has a class at this time.");
        if (TrainerService.hasClassTrainer(s)) {
            Long classes = s.createQuery("select count(c) from GroupClass c where c.trainer.id=:id and c.status=:status and c.startTime<:end and c.endTime>:start", Long.class).setParameter("id", trainer).setParameter("status", ClassStatus.SCHEDULED).setParameter("end", end).setParameter("start", start).getSingleResult();
            require(classes == 0, "Trainer has a class at this time.");
        }
    }

    private void check(PTSession p, LocalDateTime start, LocalDateTime end, Long exclude) {
        var b = p.getRoomBooking();
        require(p.getId().equals(exclude) || p.getStatus() != BookingStatus.SCHEDULED || b.getStatus() != BookingStatus.SCHEDULED || !b.getStartTime().isBefore(end) || !b.getEndTime().isAfter(start), "Trainer or member already has a PT session.");
    }

    public Long book(Long member, Long trainer, Long room, LocalDateTime start) {
        return Tx.execute(s -> {
            Trainer t = TrainerService.lock(s, trainer);
            Member m = s.find(Member.class, member, LockModeType.PESSIMISTIC_WRITE);
            require(m != null, "Member not found.");
            validate(s, member, trainer, start, null);
            var b = RoomBookingService.reserveRoom(s, room, start, start.plusHours(1));
            var p = new PTSession(m, t, b);
            s.persist(p);
            return p.getId();
        });
    }

    private PTSession owned(Session s, Long member, Long id) {
        var p = s.find(PTSession.class, id, LockModeType.PESSIMISTIC_WRITE);
        require(p != null && p.getMember().getId().equals(member), "Session not found.");
        require(p.getStatus() == BookingStatus.SCHEDULED && p.getRoomBooking().getStatus() == BookingStatus.SCHEDULED && p.getRoomBooking().getStartTime().isAfter(LocalDateTime.now()), "Session cannot be changed.");
        return p;
    }

    public void reschedule(Long member, Long id, Long room, LocalDateTime start) {
        Tx.run(s -> {
            var p = owned(s, member, id);
            Long trainer = p.getTrainer().getId();
            TrainerService.lock(s, trainer);
            s.find(Member.class, member, LockModeType.PESSIMISTIC_WRITE);
            validate(s, member, trainer, start, id);
            var b = p.getRoomBooking();
            Room r = s.find(Room.class, room, LockModeType.PESSIMISTIC_WRITE);
            require(r != null, "Room not found.");
            Long n = s.createQuery("select count(b) from RoomBooking b where b.room.id=:room and b.id<>:id and b.status=:status and b.startTime<:end and b.endTime>:start", Long.class).setParameter("room", room).setParameter("id", b.getId()).setParameter("status", BookingStatus.SCHEDULED).setParameter("end", start.plusHours(1)).setParameter("start", start).getSingleResult();
            require(n == 0, "Room already booked.");
            b.setRoom(r);
            b.setStartTime(start);
            b.setEndTime(start.plusHours(1));
        });
    }

    public void cancel(Long member, Long id) {
        Tx.run(s -> {
            var p = owned(s, member, id);
            p.setStatus(BookingStatus.CANCELLED);
            p.getRoomBooking().setStatus(BookingStatus.CANCELLED);
        });
    }
}
