package com.promanage.projects.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/*
Contains the information required to Link an individual project folder
*/
public record LinkFolderRequest(
        @NotBlank
        @Size(max = 2048)
        String folderPath,

        @Size(max = 255)
        String name
) {}