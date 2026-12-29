package com.promanage.explorer.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.promanage.explorer.dto.ExplorerEntry;
import com.promanage.projects.entity.LinkedFolder;
import com.promanage.projects.repository.LinkedFolderRepository;
import com.promanage.shared.validation.DirectoryValidator;

/**
 * Handles navigation and retrieval of files and directories
 * within saved projects.
 */
@Service
public class ProjectExplorerService {

    private final LinkedFolderRepository repository;
    private final DirectoryValidator directoryValidator;

    public ProjectExplorerService(LinkedFolderRepository repository, DirectoryValidator directoryValidator) {
        this.repository = repository;
        this.directoryValidator = directoryValidator;
    }

    /**
     * Retrieves the contents of a directory within a saved project.
     */
    public List<ExplorerEntry> getContents(
            Long projectId,
            String relativePath
    ) {
        // Retrieve the saved project.
        LinkedFolder savedProject = getProjectById(projectId);

        // Validate the project's root directory.
        Path projectRoot = directoryValidator.validate(
                savedProject.getFolderPath()
        );

        // Resolve and validate the requested directory.
        Path requestedDirectory = resolveDirectory(
                projectRoot,
                relativePath
        );

        // Retrieve the files and folders.
        return readDirectoryContents(projectRoot, requestedDirectory);
    }
    

    /**
     * Retrieves a saved project using its database ID.
     */
    private LinkedFolder getProjectById(Long projectId) {
        return repository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Project not found."
                ));
    }

    /**
     * Resolves and validates a requested directory within a project.
     */
    private Path resolveDirectory(
            Path projectRoot,
            String relativePath
    ) {

        // Return the project root when no subdirectory is requested.
        if (relativePath == null || relativePath.isBlank()) {
            return projectRoot;
        }

        try {
            Path relative = Path.of(relativePath);

            if (relative.getRoot() != null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Please provide a relative path."
                );
            }

            Path requestedDirectory = projectRoot.resolve(relative).normalize();

            // Prevent navigation outside the project directory.
            if (!requestedDirectory.startsWith(projectRoot)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Cannot navigate outside the project directory."
                );
            }

            Path validatedDirectory = directoryValidator.validate(
                    requestedDirectory.toString()
            );

            // Ensure symbolic links do not lead outside the project.
            if (!validatedDirectory.startsWith(projectRoot)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Cannot navigate outside the project directory."
                );
            }

            return validatedDirectory;

        } catch (InvalidPathException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The provided directory path is invalid.",
                    exception
            );
        }
    }

    /**
     * Reads the files and subdirectories within the requested directory
     * and returns directories first, sorted alphabetically within each group.
     */
    private List<ExplorerEntry> readDirectoryContents(
            Path projectRoot,
            Path requestedDirectory
    ) {
        try (Stream<Path> entries = Files.list(requestedDirectory)) {

            return entries
                    .map(path -> new ExplorerEntry(
                            path.getFileName().toString(),
                            projectRoot.relativize(path).toString().replace('\\', '/'),
                            Files.isDirectory(path)
                    ))
                    .sorted(
                            Comparator.comparing(ExplorerEntry::directory)
                                    .reversed()
                                    .thenComparing(
                                            ExplorerEntry::name,
                                            String.CASE_INSENSITIVE_ORDER
                                    )
                    )
                    .toList();

        } catch (IOException | UncheckedIOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to retrieve directory contents.",
                    exception
            );
        }
    }

}