package com.promanage.projects.controller;

import com.promanage.projects.service.ProjectSourceService;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.promanage.projects.dto.AddProjectSourceRequest;
import com.promanage.projects.dto.AddProjectsRequest;
import com.promanage.projects.dto.ProjectFolder;
import com.promanage.projects.entity.ProjectSource;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/project-sources")
public class ProjectSourceController {

    private final ProjectSourceService service;

    public ProjectSourceController(ProjectSourceService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProjectSource addSource(@Valid @RequestBody AddProjectSourceRequest request) {
        return service.addSource(request);
    }

    @GetMapping()
    public List<ProjectSource> getAllSources() {
        return service.getAllSources();
    }

    @GetMapping("/{sourceId}/folders")
    public List<ProjectFolder> scanSources(
        @PathVariable Long sourceId
    ) {
        return service.scanSource(sourceId);
    }

    @PostMapping("/{sourceId}/projects")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addProjects(
        @PathVariable Long sourceId,
        @Valid @RequestBody AddProjectsRequest request
    ) {
        service.addProjects(sourceId, request);
    }
}
