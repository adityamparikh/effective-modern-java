package com.acme.pricing;

import java.math.BigDecimal;

public record Quote(String supplier, String sku, BigDecimal price) {}
