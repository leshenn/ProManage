package com.promanage.credentials.dto;

/**
 * Contains the password of a credential following
 * a successful password reveal request.
 */
public record CredentialPasswordResponse(
        String password
) {

    @Override
    public String toString() {
        return "CredentialPasswordResponse[password=REDACTED]";
    }
}