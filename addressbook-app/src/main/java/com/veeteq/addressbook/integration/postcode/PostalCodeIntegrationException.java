package com.veeteq.addressbook.integration.postcode;

public class PostalCodeIntegrationException extends RuntimeException {
    private final String code;

    public PostalCodeIntegrationException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
