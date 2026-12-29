package com.promanage.projects.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.promanage.projects.dto.LinkFolderRequest;
import com.promanage.projects.dto.ProjectResponse;
import com.promanage.projects.service.ProjectFolderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/projects")
public class ProjectFolderController {

    private final ProjectFolderService service;

    public ProjectFolderController(ProjectFolderService service) {
        this.service = service;
    }

    @GetMapping
    public List<ProjectResponse> getProjects() {
        return service.getFolders();
    }

    @PostMapping("/folders")
    public ResponseEntity<Void> linkFolder(
            @Valid @RequestBody LinkFolderRequest request
    ) {
        service.linkFolder(request);

        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
}
