package com.promanage.credentials.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Contains the updated information for an existing credential.
 * A null password preserves the existing password.
 */
public record UpdateCredentialRequest(

        @NotBlank
        String title,

        String username,

        @Size(min = 1)
        char[] password,

        String url,

        String notes

) {
    @Override
    public String toString() {
        return "UpdateCredentialRequest[REDACTED]";
    }
}