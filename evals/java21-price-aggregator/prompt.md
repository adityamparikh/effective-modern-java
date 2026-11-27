---
tags: [skill-creator]
max_turns: 30
timeout_seconds: 900
allowed_tools: [Read, Glob, Grep, Skill, Write, Edit, Bash]
---
I need a PriceAggregator class in com.acme.pricing. It gets a list of SupplierClient (we have 3 today, could be 10 later) and for a given sku asks all of them at the same time, then returns the cheapest quote. Each supplier call must give up after 2 seconds. If a supplier fails or times out we just skip it, but if none answer the caller needs to know there's no price. This will be called a lot from our web layer so it needs to be efficient with threads. Please include tests.

Input files: build.gradle.kts, settings.gradle.kts, src/main/java/com/acme/pricing/SupplierClient.java, src/main/java/com/acme/pricing/Quote.java
