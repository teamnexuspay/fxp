package com.nexuspay.fxp.core;

/** A refusal with the Nexus-style error body ({@code statusCode RJCT}, reason code, name, description). */
public class ApiException extends RuntimeException {

    private final int status;
    private final String reasonCode;
    private final String name;

    public ApiException(int status, String reasonCode, String name, String description) {
        super(description);
        this.status = status;
        this.reasonCode = reasonCode;
        this.name = name;
    }

    public int status() { return status; }
    public String reasonCode() { return reasonCode; }
    public String name() { return name; }
}
