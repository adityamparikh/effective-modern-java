---
type: llm
focus: trace
weight: 1
---

The public API is source-compatible: OrderReport, its Order record with components id, customerId, total and paid, the methods report, totalsByCustomer, topCustomers, leaderboard and parseAmount (same names, parameter types and return types), and the @Get("/report") path are unchanged.
