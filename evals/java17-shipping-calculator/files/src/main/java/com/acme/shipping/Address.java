package com.acme.shipping;

import java.util.Objects;

public record Address(String street, String city, String postalCode, String countryCode) {
    public Address {
        Objects.requireNonNull(countryCode, "countryCode");
    }

    public boolean isDomestic() {
        return "US".equals(countryCode);
    }
}
