package models;

import jakarta.persistence.*;
import org.hibernate.annotations.Check;
import java.time.LocalDateTime;

@Entity
@Table(name = "maintenance_log")
@Check(constraints =
        "(status = 'RESOLVED' AND resolved_at IS NOT NULL "
                + "AND resolved_at >= reported_at) OR "
                + "(status IN ('OPEN', 'IN_PROGRESS') "
                + "AND resolved_at IS NULL)")
public class MaintenanceLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "admin_id", nullable = false)
    private Admin admin;

    @Column(name = "issue_description", nullable = false, length = 500)
    private String issueDescription;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MaintenanceStatus status = MaintenanceStatus.OPEN;

    @Column(name = "reported_at", nullable = false)
    private LocalDateTime reportedAt = LocalDateTime.now();

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    public MaintenanceLog() {}

    public MaintenanceLog(Equipment equipment, Admin admin,
                          String issueDescription) {
        this.equipment = equipment;
        this.admin = admin;
        this.issueDescription = issueDescription;
    }

    public Long getId() { return id; }
    public Equipment getEquipment() { return equipment; }
    public void setEquipment(Equipment v) { this.equipment = v; }
    public Admin getAdmin() { return admin; }
    public void setAdmin(Admin v) { this.admin = v; }

    public String getIssueDescription() { return issueDescription; }
    public void setIssueDescription(String v) {
        this.issueDescription = v;
    }

    public MaintenanceStatus getStatus() { return status; }
    public void setStatus(MaintenanceStatus v) { this.status = v; }

    public LocalDateTime getReportedAt() { return reportedAt; }
    public void setReportedAt(LocalDateTime v) {
        this.reportedAt = v;
    }

    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime v) {
        this.resolvedAt = v;
    }

    @Override
    public String toString() {
        return "MaintenanceLog{id=" + id
                + ", issue=" + issueDescription
                + ", status=" + status
                + ", reportedAt=" + reportedAt
                + ", resolvedAt=" + resolvedAt + "}";
    }
}
