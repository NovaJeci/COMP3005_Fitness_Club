package models;

import jakarta.persistence.*;
import org.hibernate.annotations.Check;
import java.math.BigDecimal;

@Entity
@Table(name = "invoice_line_item")
@Check(constraints = "quantity > 0 AND unit_price >= 0")
public class InvoiceLineItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal unitPrice;

    public InvoiceLineItem() {}

    public InvoiceLineItem(Invoice invoice,
                           String description,
                           int quantity,
                           BigDecimal unitPrice) {
        this.invoice = invoice;
        this.description = description;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public Long getId() { return id; }

    public Invoice getInvoice() { return invoice; }
    public void setInvoice(Invoice v) {
        this.invoice = v;
    }

    public String getDescription() { return description; }
    public void setDescription(String v) {
        this.description = v;
    }

    public int getQuantity() { return quantity; }
    public void setQuantity(int v) {
        this.quantity = v;
    }

    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal v) {
        this.unitPrice = v;
    }

    public BigDecimal getSubtotal() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    @Override
    public String toString() {
        return "InvoiceLineItem{id=" + id
                + ", description=" + description
                + ", quantity=" + quantity
                + ", unitPrice=" + unitPrice
                + ", subtotal=" + getSubtotal() + "}";
    }
}
