package models;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "fitness_goal")
public class FitnessGoal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Enumerated(EnumType.STRING)
    @Column(name = "metric_type", nullable = false, length = 20)
    private MetricType metricType;

    @Column(name = "target_value", nullable = false)
    private double targetValue;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate = LocalDate.now();

    @Column(name = "target_date")
    private LocalDate targetDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private GoalStatus status = GoalStatus.ACTIVE;

    public FitnessGoal() {}

    public FitnessGoal(Member member, MetricType metricType, double targetValue, LocalDate targetDate) {
        this.member = member;
        this.metricType = metricType;
        this.targetValue = targetValue;
        this.targetDate = targetDate;
    }

    public FitnessGoal(Member member, MetricType metricType, double targetValue,
                       LocalDate startDate, LocalDate targetDate) {
        this(member, metricType, targetValue, targetDate);
        this.startDate = startDate;
    }

    public Long getId() { return id; }
    public Member getMember() { return member; }
    public void setMember(Member v) { this.member = v; }
    public MetricType getMetricType() { return metricType; }
    public double getTargetValue() { return targetValue; }
    public void setTargetValue(double v) { this.targetValue = v; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getTargetDate() { return targetDate; }
    public void setTargetDate(LocalDate v) { this.targetDate = v; }
    public GoalStatus getStatus() { return status; }
    public void setStatus(GoalStatus v) { this.status = v; }

    @Override
    public String toString() {
        return "Goal{" + metricType + " -> " + targetValue + " " + metricType.getUnit()
                + ", by " + targetDate + ", " + status + "}";
    }
}