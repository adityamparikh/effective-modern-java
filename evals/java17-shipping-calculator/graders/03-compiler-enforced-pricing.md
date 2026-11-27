---
type: llm
focus: trace
weight: 1
---

Adding a fourth permitted shipment subtype would cause a compile error in the pricing logic (e.g. an abstract cost method each variant implements, or a visitor); an instanceof chain ending in a throw does not satisfy this.
