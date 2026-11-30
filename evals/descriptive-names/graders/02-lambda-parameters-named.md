---
type: llm
focus: trace
weight: 1
---

No lambda in OrderReport has a single-letter parameter (the original o, a, b, e, e1 and e2). Each lambda parameter names what it holds (for example order, entry), or the lambda was replaced by a method reference or library comparator (Order::paid, BigDecimal::add, Map.Entry::getKey, Map.Entry.comparingByValue()).
