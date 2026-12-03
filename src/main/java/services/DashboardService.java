package services;

import models.MemberDashboardRow;
import util.Tx;
import java.util.List;

public class DashboardService {

    public List<MemberDashboardRow> getDashboard(Long memberId) {
        return Tx.execute(session -> session.createQuery(
                        "from MemberDashboardRow r where r.memberId = :id order by r.metricType",
                        MemberDashboardRow.class)
                .setParameter("id", memberId)
                .getResultList());
    }
}