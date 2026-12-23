package com.promanage.projects.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/*
Contains the directory path to register as a project source
*/
public record AddProjectSourceRequest
(@NotBlank
 @Size(max = 2048)
 String directoryPath) {}
