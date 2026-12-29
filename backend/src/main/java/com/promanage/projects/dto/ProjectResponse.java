package com.promanage.projects.dto;

/*
Contains information about the project stored in the database
*/
public record ProjectResponse(
    Long id,
    String name,
    String folderPath
) { }
