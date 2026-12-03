package models;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "health_metric", indexes = {
        @Index(name = "idx_metric_member_type_time", columnList = "member_id, metric_type, recorded_at")
})
public class HealthMetric {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Enumerated(EnumType.STRING)
    @Column(name = "metric_type", nullable = false, length = 20)
    private MetricType metricType;

    @Column(name = "metric_value", nullable = false)
    private double metricValue;

    @Column(name = "recorded_at", nullable = false)
    private LocalDateTime recordedAt = LocalDateTime.now();

    public HealthMetric() {}

    public HealthMetric(Member member, MetricType metricType, double metricValue) {
        this.member = member;
        this.metricType = metricType;
        this.metricValue = metricValue;
    }

    public Long getId() { return id; }
    public Member getMember() { return member; }
    public void setMember(Member v) { this.member = v; }
    public void setRecordedAt(LocalDateTime v) { this.recordedAt = v; }
    public MetricType getMetricType() { return metricType; }
    public double getMetricValue() { return metricValue; }
    public LocalDateTime getRecordedAt() { return recordedAt; }

    @Override
    public String toString() {
        return metricType + " " + metricValue + " " + metricType.getUnit() + " @ " + recordedAt;
    }
}