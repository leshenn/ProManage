package com.promanage.projects.service;

import com.promanage.projects.dto.LinkFolderRequest;
import com.promanage.projects.dto.ProjectFolder;
import com.promanage.projects.entity.LinkedFolder;
import com.promanage.projects.repository.LinkedFolderRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
* Manages the retrieval of saved projects and allows users
* to manually link individual project folders.
*/
@Service
public class ProjectFolderService {

    private final LinkedFolderRepository repository;

    public ProjectFolderService(
            LinkedFolderRepository repository
    ) {
        this.repository = repository;
    }

    /**
    * Retrieves all linked projects from the database.
    *
    * @return a list of project folders sorted alphabetically by name
    */
    public List<ProjectFolder> getFolders() {
        List<LinkedFolder> linkedFolders = repository.findAll();

        List<ProjectFolder> projects = new ArrayList<>();

        // Convert database entities into DTOs for the frontend
        for (LinkedFolder folder : linkedFolders) {
            ProjectFolder project = new ProjectFolder(
                    folder.getFolderPath(),
                    folder.getName(),
                    folder.getFolderPath()
            );

            projects.add(project);
        }

        // Sort projects alphabetically, ignoring differences in letter case.
        projects.sort(Comparator.comparing(
                ProjectFolder::name,
                String.CASE_INSENSITIVE_ORDER
        ));

        return projects;
    }

    /**
    * Manually links an existing project folder without requiring
    * the user to register its parent directory as a project source.
    *
    * If no project name is supplied, the folder name is used.
    *
    * @param request contains the folder path and optional project name
    * @throws ResponseStatusException if the folder is invalid,
    *         inaccessible, already linked or cannot be saved
    */
    public void linkFolder(LinkFolderRequest request) {
        final Path folder;

        try {
            Path requestedPath = Path.of(request.folderPath().trim());

            // Require an absolute path so the folder location does not depend on the application's working directory.
            if (!requestedPath.isAbsolute()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Enter an absolute folder path."
                );
            }

            // Resolve the real path to ensure consistent duplicate checks.
            folder = requestedPath.toRealPath();

        } catch (InvalidPathException | IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The folder path is invalid or inaccessible.",
                    exception
            );
        }

        // Ensure the supplied path points to a readable directory.
        if (!Files.isDirectory(folder) || !Files.isReadable(folder)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Choose an accessible directory."
            );
        }

        String folderPath = folder.toString();

        // Ensure the resolved path fits within the database column limit.
        if (folderPath.length() > 2048) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The folder path is too long."
            );
        }

        // Prevent the same project folder from being linked multiple times.
        if (repository.existsByFolderPath(folderPath)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This folder is already linked."
            );
        }

        String name = request.name();

        // Use the directory name when the user does not provide a custom project name.
        if (name == null || name.isBlank()) {
            Path folderName = folder.getFileName();

            // Root directories have no folder name to use as a default.
            if (folderName == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Enter a project name for this directory."
                );
            }

            name = folderName.toString();
        } else {
            name = name.trim();
        }

        // Ensure the project name fits within the database column limit.
        if (name.length() > 255) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The project name must be 255 characters or fewer."
            );
        }

        // Flush immediately so database constraint violations can be handled within this method.
        try {
            repository.saveAndFlush(new LinkedFolder(name, folderPath));
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The folder could not be saved. It may already be linked.",
                    exception
            );
        }
    }
}
