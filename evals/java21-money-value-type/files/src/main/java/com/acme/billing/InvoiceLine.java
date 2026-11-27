package com.acme.billing;

public class InvoiceLine {
    private final String description;
    private final double unitPrice;
    private final int quantity;
    private final String currency;

    public InvoiceLine(String description, double unitPrice, int quantity, String currency) {
        this.description = description;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.currency = currency;
    }

    public double total() {
        return unitPrice * quantity;
    }

    public String getDescription() { return description; }
    public String getCurrency() { return currency; }
}
