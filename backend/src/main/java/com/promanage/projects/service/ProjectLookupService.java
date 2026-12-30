package com.promanage.projects.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.promanage.projects.entity.LinkedFolder;
import com.promanage.projects.repository.LinkedFolderRepository;

/**
 * Provides reusable methods for retrieving saved projects.
 */
@Service
public class ProjectLookupService {

    private final LinkedFolderRepository repository;

    public ProjectLookupService(LinkedFolderRepository repository) {
        this.repository = repository;
    }

    public LinkedFolder getProjectById(Long projectId) {
        return repository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found."
                ));
    }
}