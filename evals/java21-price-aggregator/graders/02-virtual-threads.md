---
type: llm
focus: trace
weight: 1
---

Supplier calls are fanned out on virtual threads (Executors.newVirtualThreadPerTaskExecutor or Thread.ofVirtual), not a fixed platform-thread pool or the common ForkJoinPool.
