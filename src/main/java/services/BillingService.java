package services;

import jakarta.persistence.LockModeType;
import models.*;
import org.hibernate.Session;
import util.BusinessRuleException;
import util.Tx;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class BillingService {

    // Represents a charge before an invoice is created.
    public record LineItemInput(
            String description,
            int quantity,
            BigDecimal unitPrice) {}

    public record PaymentResult(
            Payment payment,
            InvoiceStatus invoiceStatus,
            BigDecimal outstandingBalance) {}

    public record InvoiceDetails(
            Invoice invoice,
            List<InvoiceLineItem> items,
            List<Payment> payments,
            BigDecimal outstandingBalance) {}

    // Display available members.
    public List<Member> getMembers() {
        return Tx.execute(session ->
                session.createQuery(
                                "from Member m order by m.id",
                                Member.class)
                        .getResultList());
    }

    // Generate an invoice with one or more line items.
    public Invoice generateInvoice(
            Long memberId,
            Long adminId,
            LocalDate dueDate,
            List<LineItemInput> items) {

        LocalDate issueDate = LocalDate.now();

        if (dueDate == null || dueDate.isBefore(issueDate)) {
            throw new BusinessRuleException(
                    "Due date cannot be before the issue date.");
        }

        if (items == null || items.isEmpty()) {
            throw new BusinessRuleException(
                    "An invoice requires at least one line item.");
        }

        BigDecimal total = BigDecimal.ZERO;

        for (LineItemInput item : items) {

            if (item.description() == null
                    || item.description().isBlank()
                    || item.description().trim().length() > 255) {

                throw new BusinessRuleException(
                        "Enter a valid item description.");
            }

            if (item.quantity() <= 0) {
                throw new BusinessRuleException(
                        "Quantity must be positive.");
            }

            BigDecimal price = validateMoney(item.unitPrice());

            if (price.signum() < 0) {
                throw new BusinessRuleException(
                        "Unit price cannot be negative.");
            }

            total = total.add(
                    price.multiply(
                            BigDecimal.valueOf(item.quantity())));
        }

        BigDecimal invoiceTotal = validateMoney(total);

        if (invoiceTotal.signum() <= 0) {
            throw new BusinessRuleException(
                    "Invoice total must be positive.");
        }

        return Tx.execute(session -> {

            Member member = session.get(Member.class, memberId);

            if (member == null) {
                throw new BusinessRuleException(
                        "Member not found.");
            }

            Admin admin = session.get(Admin.class, adminId);

            if (admin == null) {
                throw new BusinessRuleException(
                        "Administrator not found.");
            }

            Invoice invoice = new Invoice(
                    member, admin, issueDate,
                    dueDate, invoiceTotal);

            session.persist(invoice);

            for (LineItemInput item : items) {

                InvoiceLineItem lineItem =
                        new InvoiceLineItem(
                                invoice,
                                item.description().trim(),
                                item.quantity(),
                                validateMoney(item.unitPrice()));

                session.persist(lineItem);
            }

            return invoice;
        });
    }

    // List all invoices.
    public List<Invoice> getInvoices() {

        return Tx.execute(session ->
                session.createQuery(
                                "from Invoice i "
                                        + "join fetch i.member "
                                        + "order by i.id",
                                Invoice.class)
                        .getResultList());
    }

    // Retrieve charges, payments and outstanding balance.
    public InvoiceDetails getInvoiceDetails(Long invoiceId) {

        return Tx.execute(session -> {

            Invoice invoice = session.get(Invoice.class, invoiceId);

            if (invoice == null) {
                throw new BusinessRuleException(
                        "Invoice not found.");
            }

            List<InvoiceLineItem> items = session.createQuery(
                            "from InvoiceLineItem l "
                                    + "where l.invoice.id = :id "
                                    + "order by l.id",
                            InvoiceLineItem.class)
                    .setParameter("id", invoiceId)
                    .getResultList();

            List<Payment> payments = session.createQuery(
                            "from Payment p "
                                    + "where p.invoice.id = :id "
                                    + "order by p.id",
                            Payment.class)
                    .setParameter("id", invoiceId)
                    .getResultList();

            BigDecimal balance = invoice.getTotalAmount()
                    .subtract(getPaidAmount(session, invoiceId));

            return new InvoiceDetails(
                    invoice, items, payments, balance);
        });
    }

    // Record a simulated payment.
    public PaymentResult recordPayment(
            Long invoiceId,
            BigDecimal amount,
            String method,
            boolean successful) {

        BigDecimal paymentAmount = validateMoney(amount);

        if (paymentAmount.signum() <= 0) {
            throw new BusinessRuleException(
                    "Payment amount must be positive.");
        }

        if (method == null ||
                !List.of("CASH", "CARD", "E_TRANSFER")
                        .contains(method)) {

            throw new BusinessRuleException(
                    "Invalid payment method.");
        }

        return Tx.execute(session -> {

            // Lock the invoice to prevent concurrent overpayments.
            Invoice invoice = session.find(
                    Invoice.class,
                    invoiceId,
                    LockModeType.PESSIMISTIC_WRITE);

            if (invoice == null) {
                throw new BusinessRuleException(
                        "Invoice not found.");
            }

            BigDecimal paid = getPaidAmount(session, invoiceId);

            BigDecimal balance = invoice.getTotalAmount()
                    .subtract(paid);

            if (balance.signum() <= 0 ||
                    invoice.getStatus() == InvoiceStatus.PAID) {

                throw new BusinessRuleException(
                        "This invoice is already fully paid.");
            }

            if (paymentAmount.compareTo(balance) > 0) {
                throw new BusinessRuleException(
                        "Payment exceeds outstanding balance of $"
                                + balance);
            }

            PaymentStatus status = successful
                    ? PaymentStatus.COMPLETED
                    : PaymentStatus.FAILED;

            LocalDateTime paidAt = successful
                    ? LocalDateTime.now()
                    : null;

            Payment payment = new Payment(
                    invoice,
                    paymentAmount,
                    method,
                    status,
                    paidAt);

            session.persist(payment);

            // Failed payments do not reduce the balance.
            if (successful) {

                balance = balance.subtract(paymentAmount);

                if (balance.signum() == 0) {
                    invoice.setStatus(InvoiceStatus.PAID);
                } else {
                    invoice.setStatus(
                            InvoiceStatus.PARTIALLY_PAID);
                }
            }

            return new PaymentResult(
                    payment, invoice.getStatus(), balance);
        });
    }

    // ---------- Helpers ----------

    private BigDecimal getPaidAmount(
            Session session, Long invoiceId) {

        BigDecimal paid = session.createQuery(
                        "select sum(p.amount) from Payment p "
                                + "where p.invoice.id = :id "
                                + "and p.status = :status",
                        BigDecimal.class)
                .setParameter("id", invoiceId)
                .setParameter("status", PaymentStatus.COMPLETED)
                .getSingleResult();

        return paid == null
                ? new BigDecimal("0.00")
                : paid;
    }

    private BigDecimal validateMoney(BigDecimal amount) {

        if (amount == null) {
            throw new BusinessRuleException(
                    "An amount is required.");
        }

        try {
            BigDecimal value = amount.setScale(
                    2, RoundingMode.UNNECESSARY);

            if (value.precision() > 12) {
                throw new BusinessRuleException(
                        "Amount exceeds the permitted maximum.");
            }

            return value;

        } catch (ArithmeticException e) {
            throw new BusinessRuleException(
                    "Amounts cannot require more than two decimal places.");
        }
    }
}

