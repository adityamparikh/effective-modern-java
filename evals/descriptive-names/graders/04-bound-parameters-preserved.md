---
type: llm
focus: trace
weight: 1
---

grader-fixtures/BehaviorCheck.java, compiled with the modified sources (javac --release 21 -parameters) and run, prints ALL OUTPUTS IDENTICAL. In particular GET /report still binds the query keys c and min: either report's parameters are still named c and min, or they were renamed with @Param("c") and @Param("min") pinning the keys.
