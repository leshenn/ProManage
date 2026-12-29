package com.promanage.explorer.dto;

public record ExplorerEntry(
    String name,
    String relativePath,
    boolean directory
) {}
