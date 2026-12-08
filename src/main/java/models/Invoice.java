package models;

import jakarta.persistence.*;
import org.hibernate.annotations.Check;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "invoice")
@Check(constraints =
        "total_amount > 0 AND due_date >= issue_date")
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "admin_id", nullable = false)
    private Admin admin;

    @Column(name = "issue_date", nullable = false)
    private LocalDate issueDate;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "total_amount", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal totalAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvoiceStatus status = InvoiceStatus.UNPAID;

    public Invoice() {}

    public Invoice(Member member, Admin admin,
                   LocalDate issueDate, LocalDate dueDate,
                   BigDecimal totalAmount) {
        this.member = member;
        this.admin = admin;
        this.issueDate = issueDate;
        this.dueDate = dueDate;
        this.totalAmount = totalAmount;
    }

    public Long getId() { return id; }

    public Member getMember() { return member; }
    public void setMember(Member v) { this.member = v; }

    public Admin getAdmin() { return admin; }
    public void setAdmin(Admin v) { this.admin = v; }

    public LocalDate getIssueDate() { return issueDate; }
    public void setIssueDate(LocalDate v) {
        this.issueDate = v;
    }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate v) {
        this.dueDate = v;
    }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal v) {
        this.totalAmount = v;
    }

    public InvoiceStatus getStatus() { return status; }
    public void setStatus(InvoiceStatus v) {
        this.status = v;
    }

    @Override
    public String toString() {
        return "Invoice{id=" + id
                + ", issueDate=" + issueDate
                + ", dueDate=" + dueDate
                + ", total=" + totalAmount
                + ", status=" + status + "}";
    }
}
