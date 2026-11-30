package com.acme.orders;

import com.acme.orders.OrderReport.Order;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Grader fixture: compile together with the modified sources (javac --release 21 -parameters) and
 * run. Prints ALL OUTPUTS IDENTICAL when the refactor kept behavior, including the query keys
 * QueryBinder binds by parameter name; otherwise prints each difference and exits 1.
 */
public final class BehaviorCheck {

  public static void main(String[] args) {
    var report =
        new OrderReport(
            List.of(
                new Order("O1", "C1", new BigDecimal("12.50"), true),
                new Order("O2", "C1", new BigDecimal("9.99"), true),
                new Order("O3", "C1", new BigDecimal("40.00"), false),
                new Order("O4", "C2", new BigDecimal("100.00"), true),
                new Order("O5", "C1", new BigDecimal("30.00"), true),
                new Order("O6", "C3", new BigDecimal("45.00"), true)));
    int failures = 0;
    String reportOutput;
    try {
      reportOutput =
          String.valueOf(QueryBinder.dispatch(report, "/report", Map.of("c", "C1", "min", "10")));
    } catch (RuntimeException failure) {
      // A renamed handler parameter no longer binds its query key, so the handler sees null.
      reportOutput = "threw " + failure + " caused by " + failure.getCause();
    }
    failures += check("report via QueryBinder", "C1: 2 paid orders, total 42.50", reportOutput);
    failures += check("totalsByCustomer", "{C1=52.49, C2=100.00, C3=45.00}", report.totalsByCustomer().toString());
    failures += check("topCustomers(2)", "[C2, C1]", report.topCustomers(2).toString());
    failures += check("leaderboard(3)", "1. C2\n2. C1\n3. C3\n", report.leaderboard(3));
    String parseError;
    try {
      OrderReport.parseAmount("ten");
      parseError = "no exception";
    } catch (IllegalArgumentException expected) {
      parseError = expected.getMessage();
    }
    failures += check("parseAmount error", "not an amount: ten", parseError);
    System.out.println(failures == 0 ? "ALL OUTPUTS IDENTICAL" : "OUTPUTS CHANGED");
    if (failures > 0) {
      System.exit(1);
    }
  }

  private static int check(String label, String expected, String actual) {
    if (expected.equals(actual)) {
      return 0;
    }
    System.out.println("CHANGED " + label + ": expected [" + expected + "] got [" + actual + "]");
    return 1;
  }
}
