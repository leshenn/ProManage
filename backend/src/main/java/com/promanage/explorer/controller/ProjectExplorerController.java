package com.promanage.explorer.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.promanage.explorer.dto.ExplorerEntry;
import com.promanage.explorer.service.ProjectExplorerService;

@RestController
@RequestMapping("api/projects")
public class ProjectExplorerController {
    private final ProjectExplorerService service;

    public ProjectExplorerController(ProjectExplorerService service) {
        this.service = service;
    }

    @GetMapping("/{projectId}/folders")
    public List<ExplorerEntry> scanSources(
        @PathVariable Long projectId,
        @RequestParam(name = "path", defaultValue="") String relativePath) {
        return service.getContents(projectId, relativePath);
    }
}
