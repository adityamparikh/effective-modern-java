---
tags: [skill-creator]
max_turns: 30
timeout_seconds: 900
allowed_tools: [Read, Glob, Grep, Skill, Write, Edit, Bash]
---
We need a shipping cost calculator in this project. There are three kinds of shipment: Standard (priced by weight: $4.99 base plus $0.85 per kg, rounded up to the next whole kg), Express (same as standard plus a flat $12.00 surcharge, and double the per-kg rate for international addresses), and StorePickup (always free, but needs a store id). Each shipment has a destination Address (already exists in the project) and a weight in kg, except pickup which has no weight.

Please model the shipment kinds so that if somebody adds a fourth kind later, the compiler forces them to update the pricing logic. Add a ShippingCalculator with a method that returns the cost, plus a few unit tests. Put the code under src/main/java/com/acme/shipping.

Input files: pom.xml, src/main/java/com/acme/shipping/Address.java
