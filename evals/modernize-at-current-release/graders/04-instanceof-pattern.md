---
type: llm
focus: trace
weight: 1
---

firstValue uses an instanceof pattern (value instanceof List<?> values) instead of instanceof followed by a cast, and still returns "" for an empty list.
