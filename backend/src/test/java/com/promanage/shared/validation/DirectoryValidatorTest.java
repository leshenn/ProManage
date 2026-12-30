package com.promanage.shared.validation;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.server.ResponseStatusException;

public class DirectoryValidatorTest {

    private final DirectoryValidator validator = new DirectoryValidator();

    @Test
    void shouldAcceptExistingDirectory(
        @TempDir Path temporaryDirectory
    ) throws IOException {
        Path result = validator.validate(temporaryDirectory.toString());

        assertEquals(temporaryDirectory.toRealPath(), result);
    }

    @Test
    void shouldRejectRelativePath() {
        assertThrows(
            ResponseStatusException.class,
            () -> validator.validate("backend/src")
        );
    }
}
