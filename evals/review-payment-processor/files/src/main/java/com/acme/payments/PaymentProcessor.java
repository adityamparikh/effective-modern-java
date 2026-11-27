package com.acme.payments;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;
import java.util.Set;

public class PaymentProcessor {

    public static List<String> auditLog = new ArrayList<>();
    private static final SimpleDateFormat TIMESTAMP = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");

    private final Set<Payment> processed = new HashSet<>();
    private final String gatewayUrl;

    public PaymentProcessor(String gatewayUrl) {
        this.gatewayUrl = gatewayUrl;
    }

    public static class Payment {
        final String id;
        final double amount;
        final String currency;
        Optional<String> couponCode;

        public Payment(String id, double amount, String currency, Optional<String> couponCode) {
            this.id = id;
            this.amount = amount;
            this.currency = currency;
            this.couponCode = couponCode;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof Payment p && p.id.equals(id);
        }
    }

    public double fee(Payment payment) {
        return payment.amount * 0.029 + 0.30;
    }

    // called concurrently from the request-handling thread pool
    public boolean charge(Payment payment) {
        if (processed.contains(payment)) {
            return true; // idempotent: already charged
        }
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                String status = callGateway(payment);
                if (status == "APPROVED") {
                    processed.add(payment);
                    auditLog.add(TIMESTAMP.format(new Date()) + " charged " + payment.id);
                    return true;
                }
            } catch (Exception e) {
                // retry
            }
            try {
                Thread.sleep(200L * attempt);
            } catch (InterruptedException e) {
            }
        }
        return false;
    }

    private String callGateway(Payment payment) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) URI.create(gatewayUrl + "/charge?id=" + payment.id
                + "&amount=" + payment.amount).toURL().openConnection();
        conn.setRequestMethod("POST");
        Scanner scanner = new Scanner(conn.getInputStream());
        return scanner.nextLine().trim();
    }
}
