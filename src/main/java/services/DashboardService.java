package services;

import models.MemberDashboardRow;
import util.Tx;
import java.util.List;

import models.GroupClass;
import models.ClassStatus;
import java.time.LocalDateTime;

import models.PTSession;
import models.BookingStatus;

public class DashboardService {

    public List<MemberDashboardRow> getDashboard(Long memberId) {
        return Tx.execute(session -> session.createQuery(
                        "from MemberDashboardRow r where r.memberId = :id order by r.metricType",
                        MemberDashboardRow.class)
                .setParameter("id", memberId)
                .getResultList());
    }

    public long getPastClassCount(Long memberId) {
        return Tx.execute(session -> session.createQuery(
                        "select count(r) from ClassRegistration r "
                                + "where r.member.id = :id and r.groupClass.status = :classStatus and r.groupClass.roomBooking.status = :bookingStatus and r.groupClass.roomBooking.endTime < :now", Long.class)
                .setParameter("id", memberId).setParameter("classStatus", ClassStatus.SCHEDULED)
                .setParameter("bookingStatus", BookingStatus.SCHEDULED).setParameter("now", LocalDateTime.now())
                .getSingleResult());
    }

    public List<GroupClass> getUpcomingClasses(Long memberId) {
        return Tx.execute(session -> session.createQuery(
                        "select r.groupClass from ClassRegistration r "
                                + "where r.member.id = :id and r.groupClass.status = :classStatus and r.groupClass.roomBooking.status = :bookingStatus and r.groupClass.roomBooking.startTime > :now "
                                + "order by r.groupClass.roomBooking.startTime", GroupClass.class)
                .setParameter("id", memberId).setParameter("classStatus", ClassStatus.SCHEDULED)
                .setParameter("bookingStatus", BookingStatus.SCHEDULED).setParameter("now", LocalDateTime.now())
                .getResultList());
    }

    public List<String> getUpcomingPtSessions(Long memberId) {
        return Tx.execute(session -> session.createQuery(
                        "select p from PTSession p join fetch p.trainer join fetch p.roomBooking b join fetch b.room "
                                + "where p.member.id = :id and p.status = :st and b.status = :st and b.startTime > :now "
                                + "order by b.startTime", PTSession.class)
                .setParameter("id", memberId)
                .setParameter("st", BookingStatus.SCHEDULED)
                .setParameter("now", LocalDateTime.now())
                .getResultList().stream()
                .map(p -> "PT #" + p.getId() + " with " + p.getTrainer().getFirstName()
                        + " | " + p.getRoomBooking().getRoom().getName()
                        + " | " + p.getRoomBooking().getStartTime()
                        + " - " + p.getRoomBooking().getEndTime())
                .toList());
    }
}