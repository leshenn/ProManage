package com.promanage.credentials.dto;

import java.util.UUID;

/**
 * Contains the detailed information of a single
 * credential, excluding its password.
 */
public record CredentialDetailsResponse(
        UUID id,
        String title,
        String username,
        String url,
        String notes
) {}