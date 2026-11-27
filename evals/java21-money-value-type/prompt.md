---
tags: [skill-creator]
max_turns: 30
timeout_seconds: 900
allowed_tools: [Read, Glob, Grep, Skill, Write, Edit, Bash]
---

We keep getting rounding bugs in billing because amounts are doubles (see InvoiceLine). Please add a proper Money type in com.acme.billing that we can use everywhere: create from a string amount + currency, add, subtract, multiply by a quantity, and split an amount evenly into N parts without losing or creating cents. It needs to work as a HashMap key and with assertEquals in our tests, and mixing currencies should be impossible to do by accident. Switch InvoiceLine over to it. Include tests.

Input files: pom.xml, src/main/java/com/acme/billing/InvoiceLine.java
