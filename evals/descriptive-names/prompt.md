---
tags: [skill-creator]
max_turns: 30
timeout_seconds: 900
allowed_tools: [Read, Glob, Grep, Skill, Write, Edit, Bash]
---
we're on java 21. a new hire is picking up OrderReport next week — can you do an effective java cleanup pass on it first? the dashboard calls GET /report?c=…&min=… through QueryBinder, so that has to keep working.

Input files: pom.xml, src/main/java/com/acme/orders/OrderReport.java, src/main/java/com/acme/orders/QueryBinder.java
