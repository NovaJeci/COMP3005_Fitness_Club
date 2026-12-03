package models;

import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.Subselect;
import java.time.LocalDate;
import java.time.LocalDateTime;

// @Subselect means Hibernate creates NO table for this entity, so hbm2ddl=update
// can't collide with the view that DbSetup creates. It still reads through the view.
@Entity
@Immutable
@Subselect("select * from member_dashboard_view")
public class MemberDashboardRow {

    @Id @Column(name = "row_key")
    private String rowKey;

    @Column(name = "member_id")
    private Long memberId;

    @Enumerated(EnumType.STRING) @Column(name = "metric_type")
    private MetricType metricType;

    @Column(name = "latest_value")       private Double latestValue;
    @Column(name = "latest_recorded_at") private LocalDateTime latestRecordedAt;
    @Column(name = "target_value")       private Double targetValue;
    @Column(name = "target_date")        private LocalDate targetDate;

    public Long getMemberId() { return memberId; }
    public MetricType getMetricType() { return metricType; }
    public Double getLatestValue() { return latestValue; }
    public LocalDateTime getLatestRecordedAt() { return latestRecordedAt; }
    public Double getTargetValue() { return targetValue; }
    public LocalDate getTargetDate() { return targetDate; }
}