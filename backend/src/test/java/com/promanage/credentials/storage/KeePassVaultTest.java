package com.promanage.credentials.storage;

import java.io.IOException;
import static java.nio.charset.StandardCharsets.UTF_8;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.linguafranca.pwdb.format.KdbxCredentials;
import org.linguafranca.pwdb.format.KdbxStreamFormat;
import org.linguafranca.pwdb.kdbx.jackson.KdbxDatabase;
import org.junit.jupiter.api.BeforeEach;

public class KeePassVaultTest {

    @TempDir
    Path temporaryDirectory;

    private Path vaultPath;
    private String masterPassword;


    /**
     * Creates a fresh encrypted vault before each test.
     */
    @BeforeEach
    void setUp() throws IOException {
        vaultPath = temporaryDirectory.resolve("test.kdbx");

        masterPassword = UUID.randomUUID().toString();

        KdbxCredentials credentials = new KdbxCredentials(
            masterPassword.getBytes(UTF_8)
        );

        KdbxStreamFormat format = new KdbxStreamFormat(
            KdbxStreamFormat.Version.KDBX4
        );

        KdbxDatabase database = new KdbxDatabase();

        database.setName("ProManage Test Vault");

        try(var output = Files.newOutputStream(vaultPath)) {
            database.save(format, credentials, output);
        }
    }

    @Test
    void shouldCreateVault() throws IOException {

        assertTrue(Files.exists(vaultPath));

        assertTrue(Files.size(vaultPath) > 0);
    }

    @Test
    void shouldOpenVaultWithCorrectPassword() throws IOException {

        KdbxCredentials credentials = new KdbxCredentials(
                masterPassword.getBytes(UTF_8)
        );

        try (var input = Files.newInputStream(vaultPath)) {

            KdbxDatabase database = KdbxDatabase.load(
                    credentials,
                    input
            );

            assertNotNull(database);

            assertEquals(
                    "ProManage Test Vault",
                    database.getName()
            );
        }
    }

    @Test
    void shouldRejectIncorrectMasterPassword() throws IOException {
        String incorrectPassword = "IncorrectPassword";

        KdbxCredentials incorrectCredentials = new KdbxCredentials(
            incorrectPassword.getBytes(UTF_8)
        );

        try(var input = Files.newInputStream(vaultPath)) {
            assertThrows(
                IllegalStateException.class,
                () -> KdbxDatabase.load(incorrectCredentials, input)
            );
        }
    }


    @Test
    void shouldRecogniseRegularFileEvenIfNotDatabase(
            @TempDir Path temporaryDirectory
    ) throws IOException {

        Path vaultPath = temporaryDirectory.resolve("credentials.kdbx");

        Files.writeString(vaultPath, "This is just a text file");

        KeePassVaultStore store = new KeePassVaultStore(
                vaultPath.toString()
        );

        assertTrue(store.vaultExists());
    }

    @Test
    void shouldCreateVault(
            @TempDir Path temporaryDirectory
    ) throws IOException {

        // Arrange
        Path vaultPath = temporaryDirectory
                .resolve("vault")
                .resolve("credentials.kdbx");

        KeePassVaultStore store = new KeePassVaultStore(
                vaultPath.toString()
        );

        char[] password = "FictionalTestPassword123!".toCharArray();

        try {
            // Act
            store.createVault(password);

            // Assert
            assertTrue(store.vaultExists());
            assertTrue(Files.size(vaultPath) > 0);

        } finally {
            Arrays.fill(password, '\0');
        }
    }
}
