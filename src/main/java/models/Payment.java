package models;

import jakarta.persistence.*;
import org.hibernate.annotations.Check;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payment")
@Check(constraints =
        "amount > 0 AND "
                + "((status = 'COMPLETED' AND paid_at IS NOT NULL) "
                + "OR (status = 'FAILED' AND paid_at IS NULL))")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 30)
    private String method;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    public Payment() {}

    public Payment(Invoice invoice, BigDecimal amount,
                   String method, PaymentStatus status,
                   LocalDateTime paidAt) {
        this.invoice = invoice;
        this.amount = amount;
        this.method = method;
        this.status = status;
        this.paidAt = paidAt;
    }

    public Long getId() { return id; }

    public Invoice getInvoice() { return invoice; }
    public void setInvoice(Invoice v) {
        this.invoice = v;
    }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal v) {
        this.amount = v;
    }

    public String getMethod() { return method; }
    public void setMethod(String v) {
        this.method = v;
    }

    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime v) {
        this.paidAt = v;
    }

    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus v) {
        this.status = v;
    }

    @Override
    public String toString() {
        return "Payment{id=" + id
                + ", amount=" + amount
                + ", method=" + method
                + ", paidAt=" + paidAt
                + ", status=" + status + "}";
    }
}
