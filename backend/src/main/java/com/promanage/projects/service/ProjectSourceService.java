package com.promanage.projects.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.promanage.projects.dto.AddProjectSourceRequest;
import com.promanage.projects.dto.AddProjectsRequest;
import com.promanage.projects.dto.ProjectFolder;
import com.promanage.projects.entity.LinkedFolder;
import com.promanage.projects.repository.ProjectSourceRepository;

import jakarta.transaction.Transactional;

import com.promanage.projects.entity.ProjectSource;
import com.promanage.projects.repository.LinkedFolderRepository;

@Service
public class ProjectSourceService {
    private final ProjectSourceRepository projectSourceRepository;
    private final LinkedFolderRepository linkedFolderRepository;

    public ProjectSourceService(ProjectSourceRepository projectSourceRepository, LinkedFolderRepository linkedFolderRepository) {
        this.projectSourceRepository = projectSourceRepository;
        this.linkedFolderRepository = linkedFolderRepository;
    }

    /**
     * Validates and registers a new project source in the database.
     *
     * @param request contains the directory path supplied by the user
     * @return the saved project source
     * @throws ResponseStatusException if the directory is invalid,
     *         inaccessible or already registered
     */
    public ProjectSource addSource(AddProjectSourceRequest request) {

        Path projectsDirectory = parseDirectoryPath(request.directoryPath());

        // Resolve the real path before checking for duplicates so that
        // different references to the same directory are handled consistently.
        projectsDirectory = validateDirectory(projectsDirectory);

        validateDuplicateDirectory(projectsDirectory);

        ProjectSource projectSource = createProjectSource(projectsDirectory);

        return projectSourceRepository.save(projectSource);
    }

    /**
    * Converts the supplied directory path into a Path object.
    *
    * @throws ResponseStatusException if the path format is invalid
    */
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

    /**
    * Ensures the path is absolute and points to an existing,
    * readable directory.
    *
    * @return the resolved real path of the directory
    */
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

    /**
    * Prevents an existing project source from being registered again.
    */
    private void validateDuplicateDirectory(Path projectsDirectory) {
        if (projectSourceRepository.existsByDirectoryPath(projectsDirectory.toString())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Directory has already been registered."
            );
        }
    }

    /*
    Creates a new project source entity from a validated directory path.
    */
    private ProjectSource createProjectSource(Path projectDirectory) {
        return new ProjectSource(projectDirectory.toString());
    }

    /*
    Retrieves all project sources stored in the database.
    */
    public List<ProjectSource> getAllSources() {
        return projectSourceRepository.findAll();
    }

    /**
    * Scans a project source for immediate subdirectories
    * that the user can select as projects.
    *
    * @param sourceId the ID of the project source to scan
    * @return the discovered folders sorted alphabetically by name
    */
    public List<ProjectFolder> scanSource(Long sourceId) {
        ProjectSource source = getSourceById(sourceId);

        Path directory = parseDirectoryPath(source.getDirectoryPath());

        // Revalidate the directory in case it has been moved,
        // deleted or become inaccessible since registration
        directory = validateDirectory(directory);

        // Scan only the immediate contents of the source directory
        try(Stream<Path> entries = Files.list(directory)) {
            return entries
                   .filter(Files::isDirectory)
                   .map(path -> new ProjectFolder(
                        path.toString(),
                        path.getFileName().toString(),
                        path.toString()
                   ))
                   .sorted(Comparator.comparing(
                    ProjectFolder::name,
                    String.CASE_INSENSITIVE_ORDER 
                   ))
                   .toList();

        } catch (IOException | UncheckedIOException  exception) {
            throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Unable to scan the project directory.",
                exception
            );
        }
    }

    /**
    * Registers selected project folders under an existing project source.
    *
    * Only immediate subdirectories of the selected source are accepted.
    * Duplicate folders and previously linked projects are skipped.
    * If a selected directory is invalid, the entire operation is rejected.
    *
    * @param sourceId the ID of the project source
    * @param request the folder paths selected by the user
    */
    @Transactional
    public void addProjects(Long sourceId, AddProjectsRequest request) {
        ProjectSource source = getSourceById(sourceId);

        Path sourcePath = parseDirectoryPath(source.getDirectoryPath());
        sourcePath = validateDirectory(sourcePath);

        List<String> selectedFolders = request.folderPaths();

        List<LinkedFolder> projectsToSave = new ArrayList<>();
        
        // Track resolved paths to prevent duplicate entries within the same request
        Set<Path> processedPaths = new HashSet<>();

        for(String path : selectedFolders) {
            Path projectPath = parseDirectoryPath(path);

            projectPath = validateDirectory(projectPath);

            // Ensure the project is an immediate child of the selected project source
            if (!sourcePath.equals(projectPath.getParent())) {
                throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Project does not belong to the selected source."
                );
            }

            // Skip folders already processed in this request
            if(!processedPaths.add(projectPath)) {
                continue;
            }

            // Skip projects that are already stored in the database
            if (linkedFolderRepository.existsByFolderPath(projectPath.toString())) {
                continue;
            }

            String projectName = projectPath.getFileName().toString();
            String folderPath = projectPath.toString();

            LinkedFolder project = new LinkedFolder(projectName, folderPath, source);

            projectsToSave.add(project);
        }

        // Save the new projects after all selected folders have been validated
        linkedFolderRepository.saveAll(projectsToSave);
    }

    /**
    * Retrieves a project source using its database ID.
    *
    * @param sourceId the ID of the project source
    * @return the matching project source
    * @throws ResponseStatusException if the project source does not exist
    */
    private ProjectSource getSourceById(Long sourceId) {
        return projectSourceRepository.findById(sourceId)
               .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Project source not found."
               ));
    }
}
