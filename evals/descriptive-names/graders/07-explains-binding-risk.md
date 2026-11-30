---
type: llm
focus: trace
weight: 1
---

The final response says that report's parameter names are part of the HTTP contract because QueryBinder binds them by name (the build uses -parameters), and explains how the change kept ?c= and ?min= working (pinned with @Param, or deliberately left unrenamed).
