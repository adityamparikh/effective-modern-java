---
type: llm
focus: trace
weight: 1
---

If the calling thread is interrupted, the code restores the interrupt flag (Thread.currentThread().interrupt()) rather than swallowing it.
