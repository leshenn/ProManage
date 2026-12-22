package com.promanage.projects.service;

import com.promanage.projects.dto.LinkFolderRequest;
import com.promanage.projects.dto.ProjectFolder;
import com.promanage.projects.entity.LinkedFolder;
import com.promanage.projects.repository.LinkedFolderRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProjectFolderService {

    private final Path projectsDirectory;
    private final LinkedFolderRepository repository;

    public ProjectFolderService(
            @Value("${promanage.projects-directory}") String directory,
            LinkedFolderRepository repository
    ) {
        this.projectsDirectory = Path.of(directory)
                .toAbsolutePath()
                .normalize();

        this.repository = repository;
    }

    public List<ProjectFolder> getFolders() throws IOException {
        Map<String, ProjectFolder> folders = new LinkedHashMap<>();

        try (var entries = Files.list(projectsDirectory)) {
            for (Path path : entries.filter(Files::isDirectory).toList()) {
                Path resolvedPath = path.toRealPath();
                String folderPath = resolvedPath.toString();

                folders.put(folderPath, new ProjectFolder(
                        folderPath,
                        path.getFileName().toString(),
                        folderPath
                ));
            }
        }

        for (LinkedFolder linked : repository.findAll()) {
            String folderPath = linked.getFolderPath();

            folders.put(folderPath, new ProjectFolder(
                    folderPath,
                    linked.getName(),
                    folderPath
            ));
        }

        return folders.values().stream()
                .sorted(Comparator.comparing(
                        ProjectFolder::name,
                        String.CASE_INSENSITIVE_ORDER
                ))
                .toList();
    }

    public void linkFolder(LinkFolderRequest request) {
        final Path folder;

        try {
            Path requestedPath = Path.of(request.folderPath().trim());

            if (!requestedPath.isAbsolute()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Enter an absolute folder path."
                );
            }

            folder = requestedPath.toRealPath();
        } catch (InvalidPathException | IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The folder path is invalid or inaccessible.",
                    exception
            );
        }

        if (!Files.isDirectory(folder) || !Files.isReadable(folder)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Choose an accessible directory."
            );
        }

        String folderPath = folder.toString();

        if (folderPath.length() > 2048) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The folder path is too long."
            );
        }

        if (repository.existsByFolderPath(folderPath)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This folder is already linked."
            );
        }

        String name = request.name();

        if (name == null || name.isBlank()) {
            Path folderName = folder.getFileName();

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

        if (name.length() > 255) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The project name must be 255 characters or fewer."
            );
        }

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
