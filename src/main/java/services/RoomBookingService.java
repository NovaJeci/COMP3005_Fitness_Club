package services;

import jakarta.persistence.LockModeType;
import models.BookingStatus;
import models.Room;
import models.RoomBooking;
import org.hibernate.Session;
import util.BusinessRuleException;
import util.Tx;

import java.time.LocalDateTime;
import java.util.List;

public class RoomBookingService {

    // Display all rooms.
    public List<Room> getRooms() {

        return Tx.execute(session ->
                session.createQuery(
                                "from Room r order by r.id",
                                Room.class)
                        .getResultList());
    }

    // Display available rooms during a requested time period.
    public List<Room> getAvailableRooms(
            LocalDateTime startTime,
            LocalDateTime endTime) {

        validateTimeRange(startTime, endTime);

        return Tx.execute(session ->
                session.createQuery(
                                "from Room r where not exists ("
                                        + "select b.id from RoomBooking b "
                                        + "where b.room.id = r.id "
                                        + "and b.status = :status "
                                        + "and b.startTime < :end "
                                        + "and b.endTime > :start) "
                                        + "order by r.id",
                                Room.class)
                        .setParameter("status",
                                BookingStatus.SCHEDULED)
                        .setParameter("start", startTime)
                        .setParameter("end", endTime)
                        .getResultList());
    }

    // Create a standalone room reservation.
    public RoomBooking createBooking(
            Long roomId,
            LocalDateTime startTime,
            LocalDateTime endTime) {

        return Tx.execute(session ->
                reserveRoom(session, roomId, startTime, endTime));
    }

    // Shared helper for room, class and PT scheduling.
    // Must be called inside an active transaction.
    public static RoomBooking reserveRoom(
            Session session,
            Long roomId,
            LocalDateTime startTime,
            LocalDateTime endTime) {

        validateTimeRange(startTime, endTime);

        if (startTime.isBefore(LocalDateTime.now())) {
            throw new BusinessRuleException(
                    "Cannot create a booking in the past.");
        }

        // Lock the room before checking for conflicts.
        Room room = lockRoom(session, roomId);

        if (hasOverlap(session, roomId, startTime, endTime)) {
            throw new BusinessRuleException(
                    "Room is already booked during this time.");
        }

        RoomBooking booking = new RoomBooking(
                room, startTime, endTime);

        session.persist(booking);

        return booking;
    }

    // Shared overlap check.
    public static boolean hasOverlap(
            Session session,
            Long roomId,
            LocalDateTime startTime,
            LocalDateTime endTime) {

        Long count = session.createQuery(
                        "select count(b) from RoomBooking b "
                                + "where b.room.id = :roomId "
                                + "and b.status = :status "
                                + "and b.startTime < :end "
                                + "and b.endTime > :start",
                        Long.class)
                .setParameter("roomId", roomId)
                .setParameter("status", BookingStatus.SCHEDULED)
                .setParameter("start", startTime)
                .setParameter("end", endTime)
                .getSingleResult();

        return count > 0;
    }

    // Display all reservations, including cancelled ones.
    public List<RoomBooking> getBookings() {

        return Tx.execute(session ->
                session.createQuery(
                                "from RoomBooking b "
                                        + "join fetch b.room "
                                        + "order by b.startTime, b.id",
                                RoomBooking.class)
                        .getResultList());
    }

    // Cancel a standalone reservation.
    public void cancelBooking(Long bookingId) {

        Tx.run(session -> {

            RoomBooking booking =
                    session.get(RoomBooking.class, bookingId);

            if (booking == null) {
                throw new BusinessRuleException(
                        "Room booking not found.");
            }

            lockRoom(session, booking.getRoom().getId());

            session.refresh(booking);

            if (booking.getStatus() == BookingStatus.CANCELLED) {
                throw new BusinessRuleException(
                        "This booking is already cancelled.");
            }

            Long classes = session.createQuery("select count(c) from GroupClass c where c.roomBooking.id = :id", Long.class)
                    .setParameter("id", bookingId).getSingleResult();
            Long sessions = session.createQuery("select count(p) from PTSession p where p.roomBooking.id = :id", Long.class)
                    .setParameter("id", bookingId).getSingleResult();
            if (classes + sessions > 0) {
                throw new BusinessRuleException("Cancel this reservation through the class or PT menu.");
            }
            booking.setStatus(BookingStatus.CANCELLED);
        });
    }

    // ---------- Helpers ----------

    private static Room lockRoom(Session session, Long roomId) {

        Room room = session.find(
                Room.class,
                roomId,
                LockModeType.PESSIMISTIC_WRITE);

        if (room == null) {
            throw new BusinessRuleException(
                    "Room not found.");
        }

        return room;
    }

    private static void validateTimeRange(
            LocalDateTime startTime,
            LocalDateTime endTime) {

        if (startTime == null || endTime == null) {
            throw new BusinessRuleException(
                    "Start and end times are required.");
        }

        if (!endTime.isAfter(startTime)) {
            throw new BusinessRuleException(
                    "End time must be after start time.");
        }
    }
}

