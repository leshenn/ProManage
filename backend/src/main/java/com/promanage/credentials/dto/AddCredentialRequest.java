package com.promanage.credentials.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

/**
 * Contains the information required to create
 * a new project credential.
 */
public record AddCredentialRequest(

        @NotBlank
        String title,

        String username,

        @NotEmpty
        char[] password,

        String url,

        String notes

) {}