package com.promanage.projects.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/*
Contains the paths of the projects selected from a project source
*/
public record AddProjectsRequest
(@NotEmpty
 List<@NotBlank @Size(max = 2048) String> folderPaths) {}
