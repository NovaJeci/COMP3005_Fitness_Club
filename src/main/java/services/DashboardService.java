package services;

import models.MemberDashboardRow;
import util.Tx;
import java.util.List;

import models.GroupClass;
import java.time.LocalDateTime;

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
                                + "where r.member.id = :id and r.groupClass.endTime < :now", Long.class)
                .setParameter("id", memberId).setParameter("now", LocalDateTime.now())
                .getSingleResult());
    }

    public List<GroupClass> getUpcomingClasses(Long memberId) {
        return Tx.execute(session -> session.createQuery(
                        "select r.groupClass from ClassRegistration r "
                                + "where r.member.id = :id and r.groupClass.startTime > :now "
                                + "order by r.groupClass.startTime", GroupClass.class)
                .setParameter("id", memberId).setParameter("now", LocalDateTime.now())
                .getResultList());
    }
}