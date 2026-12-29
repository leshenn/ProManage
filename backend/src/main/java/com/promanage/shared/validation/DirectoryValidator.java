package com.promanage.shared.validation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * Provides reusable directory validation across the application.
 */
@Component
public class DirectoryValidator {

    /**
     * Parses and validates a directory path.
     *
     * @return the resolved real path of the directory
     */
    public Path validate(String directoryPath) {
        Path directory = parseDirectoryPath(directoryPath);

        return validateDirectory(directory);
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

    private Path validateDirectory(Path directory) {
        if (!directory.isAbsolute()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Please provide an absolute directory path."
            );
        }

        if (!Files.exists(directory)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Directory does not exist."
            );
        }

        if (!Files.isDirectory(directory)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "The provided path is not a directory."
            );
        }

        if (!Files.isReadable(directory)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Directory is not readable."
            );
        }

        try {
            return directory.toRealPath();
        } catch (IOException exception) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unable to resolve the directory path.",
                exception
            );
        }
    }
}