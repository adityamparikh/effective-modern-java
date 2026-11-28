---
tags: [skill-creator]
max_turns: 30
timeout_seconds: 900
allowed_tools: [Read, Glob, Grep, Skill, Write, Edit, Bash]
---
we're on java 25 and this class is pretty modern already (records etc). can you do an effective java pass over CatalogTools and clean up whatever's left? the tool descriptions get sent to the AI client exactly as written, and other services print NOT_FOUND_HINT and USAGE, so the text of those must not change. SAMPLE_REQUEST is only ever parsed as JSON.

Input files: pom.xml, src/main/java/com/acme/catalog/CatalogTools.java
