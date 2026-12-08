package models;

public enum InvoiceStatus {
    UNPAID,
    PARTIALLY_PAID, //allows a member to make multiple payments towards the same invoice
    PAID
}
