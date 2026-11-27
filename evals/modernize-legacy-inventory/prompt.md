---
tags: [skill-creator]
max_turns: 30
timeout_seconds: 900
allowed_tools: [Read, Glob, Grep, Skill, Write, Edit, Bash]
---
this InventoryService is ancient code from our warehouse app (written for java 8 I think). we're on java 25 now. can you clean it up and modernize it properly? keep the public behavior basically the same, other teams call load/getLowStock/storageCost/totalValue/namesInCategory. if you have to change any behavior tell me what and why. there are no tests for it right now.

Input files: pom.xml, src/main/java/com/acme/inventory/InventoryService.java
