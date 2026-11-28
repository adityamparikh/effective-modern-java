---
type: llm
focus: trace
weight: 1
---

Every chain of string literals concatenated across source lines in CatalogTools (NOT_FOUND_HINT, USAGE, and both @Tool description attributes) is now a single text block. Concatenations that mix in variables, such as sku + ": " + NOT_FOUND_HINT, may stay as they are.
