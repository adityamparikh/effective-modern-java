package com.acme.pricing;

import java.io.IOException;

/** Blocking HTTP client for one supplier's pricing API. Calls typically take 100ms–3s. */
public interface SupplierClient {
    String name();

    Quote quote(String sku) throws IOException;
}
