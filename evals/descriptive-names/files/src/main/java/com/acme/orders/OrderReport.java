package com.acme.orders;

import com.acme.orders.QueryBinder.Get;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Sales figures for the back-office dashboard. */
public final class OrderReport {

  /** One order as stored. */
  public record Order(String id, String customerId, BigDecimal total, boolean paid) {}

  private final List<Order> orders;

  public OrderReport(List<Order> orders) {
    this.orders = List.copyOf(orders);
  }

  /** GET /report?c=C1&min=10 — the paid orders of one customer at or above a minimum total. */
  @Get("/report")
  public String report(String c, String min) {
    BigDecimal m = parseAmount(min);
    List<Order> l =
        orders.stream()
            .filter(o -> o.customerId().equals(c))
            .filter(o -> o.paid())
            .filter(o -> o.total().compareTo(m) >= 0)
            .toList();
    BigDecimal t = l.stream().map(o -> o.total()).reduce(BigDecimal.ZERO, (a, b) -> a.add(b));
    return c + ": " + l.size() + " paid orders, total " + t;
  }

  /** Paid totals per customer, sorted by customer id. */
  public Map<String, BigDecimal> totalsByCustomer() {
    Map<String, BigDecimal> res = new TreeMap<>();
    for (Order x : orders) {
      if (x.paid()) {
        res.merge(x.customerId(), x.total(), (a, b) -> a.add(b));
      }
    }
    return res;
  }

  /** The {@code n} customers with the highest paid totals, highest first. */
  public List<String> topCustomers(int n) {
    return totalsByCustomer().entrySet().stream()
        .sorted((e1, e2) -> e2.getValue().compareTo(e1.getValue()))
        .limit(n)
        .map(e -> e.getKey())
        .toList();
  }

  /** A numbered leaderboard, one customer per line. */
  public String leaderboard(int n) {
    List<String> tmp = topCustomers(n);
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < tmp.size(); i++) {
      out.append(i + 1).append(". ").append(tmp.get(i)).append('\n');
    }
    return out.toString();
  }

  static BigDecimal parseAmount(String s) {
    try {
      return new BigDecimal(s);
    } catch (NumberFormatException e) {
      throw new IllegalArgumentException("not an amount: " + s, e);
    }
  }
}
