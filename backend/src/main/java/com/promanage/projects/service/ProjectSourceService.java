package com.promanage.projects.service;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.promanage.projects.dto.AddProjectSourceRequest;
import com.promanage.projects.repository.ProjectSourceRepository;
import com.promanage.projects.entity.ProjectSource;

@Service
public class ProjectSourceService {
    /*
    1. we need to receive the information
    2. check whether the directory exists
    3. check if we have permission to access that directory
    4. check if the project source is in the database
    5. create a projectsource object
    6. save it in the database
    */

    private final ProjectSourceRepository repository;

    public ProjectSourceService(ProjectSourceRepository repository) {
        this.repository = repository;
    }

    public ProjectSource addSource(AddProjectSourceRequest request) {
        Path projectsDirectory = parseDirectoryPath(request.directoryPath());

        projectsDirectory = validateDirectory(projectsDirectory);
        validateDuplicateDirectory(projectsDirectory);

        ProjectSource projectSource = createProjectSource(projectsDirectory);

        return repository.save(projectSource);
    }

    private Path parseDirectoryPath(String directoryPath) {
        try {
            return Path.of(directoryPath.trim());
        } catch (InvalidPathException exception) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "The provided directory path is invalid.",
                exception
            );
        }
    }

    private Path validateDirectory(Path projectsDirectory) {
        if (!projectsDirectory.isAbsolute()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Please provide an absolute directory path."
            );
        }

        if(!Files.exists(projectsDirectory)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Directory does not exist."
            );
        }

        if(!Files.isDirectory(projectsDirectory)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "The provided path is not a directory"
            );
        }

        if(!Files.isReadable(projectsDirectory)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Directory is not readable"
            );
        }

        try {
            return projectsDirectory.toRealPath();
        } catch (IOException exception) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unable to resolve the directory path.",
                exception
            );
        }
    }

    private void validateDuplicateDirectory(Path projectsDirectory) {
        if (repository.existsByDirectoryPath(projectsDirectory.toString())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Directory has already been registered."
            );
        }
    }

    private ProjectSource createProjectSource(Path projectDirectory) {
        return new ProjectSource(projectDirectory.toString());
    }
}
