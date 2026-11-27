---
type: llm
focus: trace
weight: 1
---

load uses try-with-resources and no longer swallows IOException or calls printStackTrace; failures are logged through a logger and/or rethrown.
