package com.promanage.credentials.dto;

import java.util.UUID;

/**
 * Contains the information required to display
 * a credential in the project's credential list.
 */
public record CredentialSummaryResponse(
        UUID id,
        String title,
        String username
) {}