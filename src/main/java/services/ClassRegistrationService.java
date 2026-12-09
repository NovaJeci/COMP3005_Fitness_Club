package services;

import models.*;
import org.hibernate.LockMode;
import util.BusinessRuleException;
import util.Tx;

import java.time.LocalDateTime;
import java.util.List;

public class ClassRegistrationService {

    public ClassRegistration registerForClass(Long memberId, Long classId) {
        return Tx.execute(session -> {
            Member m = session.find(Member.class, memberId, jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);
            if (m == null) throw new BusinessRuleException("No member with id " + memberId + ".");

            // Locks the class row until commit, so two members can't both take the last spot.
            GroupClass c = session.get(GroupClass.class, classId, LockMode.PESSIMISTIC_WRITE);
            if (c == null) throw new BusinessRuleException("No class with id " + classId + ".");
            if (c.getStatus() != ClassStatus.SCHEDULED || c.getRoomBooking().getStatus() != BookingStatus.SCHEDULED)
                throw new BusinessRuleException("That class has been cancelled.");
            if (!c.getStartTime().isAfter(LocalDateTime.now()))
                throw new BusinessRuleException("That class has already started.");

            Long already = session.createQuery(
                            "select count(r) from ClassRegistration r where r.member = :m and r.groupClass = :c", Long.class)
                    .setParameter("m", m).setParameter("c", c).getSingleResult();
            if (already > 0) throw new BusinessRuleException("You are already registered for this class.");

            Long taken = session.createQuery(
                            "select count(r) from ClassRegistration r where r.groupClass = :c", Long.class)
                    .setParameter("c", c).getSingleResult();
            if (taken >= c.getCapacity()) throw new BusinessRuleException("This class is full.");

            Long clash = session.createQuery(
                            "select count(r) from ClassRegistration r where r.member = :m "
                                    + "and r.groupClass.status = :status and r.groupClass.roomBooking.startTime < :end and r.groupClass.roomBooking.endTime > :start", Long.class)
                    .setParameter("m", m).setParameter("status", ClassStatus.SCHEDULED).setParameter("start", c.getStartTime())
                    .setParameter("end", c.getEndTime()).getSingleResult();
            if (clash > 0) throw new BusinessRuleException("You already have a class at that time.");

            Long ptClash = session.createQuery("select count(p) from PTSession p where p.member.id = :id "
                            + "and p.status = :status and p.roomBooking.status = :status "
                            + "and p.roomBooking.startTime < :end and p.roomBooking.endTime > :start", Long.class)
                    .setParameter("id", memberId).setParameter("status", BookingStatus.SCHEDULED)
                    .setParameter("start", c.getStartTime()).setParameter("end", c.getEndTime()).getSingleResult();
            if (ptClash > 0) throw new BusinessRuleException("You already have a PT session at that time.");

            ClassRegistration reg = new ClassRegistration(m, c);
            session.persist(reg);
            return reg;
        });
    }

    // Each row: [GroupClass, Long registeredCount]
    public List<Object[]> listUpcomingClasses() {
        return Tx.execute(session -> session.createQuery(
                        "select c, (select count(r) from ClassRegistration r where r.groupClass = c) "
                                + "from GroupClass c where c.status = :s and c.roomBooking.status = :bs and c.roomBooking.startTime > :now order by c.roomBooking.startTime",
                        Object[].class)
                .setParameter("s", ClassStatus.SCHEDULED).setParameter("bs", BookingStatus.SCHEDULED)
                .setParameter("now", LocalDateTime.now())
                .getResultList());
    }
}