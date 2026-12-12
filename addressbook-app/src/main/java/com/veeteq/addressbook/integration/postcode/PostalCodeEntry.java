package com.veeteq.addressbook.integration.postcode;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PostalCodeEntry(
        @JsonProperty("kod") String postalCode,
        @JsonProperty("miejscowosc") String city,
        @JsonProperty("ulica") String street) {}
