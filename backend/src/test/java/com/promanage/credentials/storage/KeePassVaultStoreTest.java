package com.promanage.credentials.storage;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

public class KeePassVaultStoreTest {

    @TempDir
    Path temporaryDirectory;

    private Path vaultPath;
    private KeePassVaultStore store;

    @BeforeEach
    void setUp() {
        vaultPath = temporaryDirectory
                .resolve("vault")
                .resolve("credentials.kdbx");

        store = new KeePassVaultStore(vaultPath.toString());
    }

    @Test
    void shouldReturnFalseWhenVaultDoesNotExist() {

        assertFalse(store.vaultExists());
    }

    @Test
    void shouldCreateVault() throws IOException {

        // Arrange
        char[] masterPassword = UUID.randomUUID()
                                    .toString()
                                    .toCharArray();

        try {
            // Act
            store.createVault(masterPassword);

            // Assert
            assertTrue(store.vaultExists());
            assertTrue(Files.size(vaultPath) > 0);

        } finally {
            Arrays.fill(masterPassword, '\0');
        }
    }

    @Test
    void shouldRejectExistingVault() throws IOException {

        // Arrange
        char[] masterPassword = UUID.randomUUID()
                                    .toString()
                                    .toCharArray();

        try {
            store.createVault(masterPassword);

            // Act and Assert
            assertThrows(
                    FileAlreadyExistsException.class,
                    () -> store.createVault(masterPassword)
            );

        } finally {
            Arrays.fill(masterPassword, '\0');
        }
    }

    @Test
    void shouldRejectEmptyPassword() {

        char[] masterPassword = new char[0];

        assertThrows(
            IllegalArgumentException.class,
            () -> store.createVault(masterPassword)
        );
    }

    @Test
    void shouldRejectBlankPassword() {

        char[] masterPassword = "     ".toCharArray();

        assertThrows(
            IllegalArgumentException.class,
            () -> store.createVault(masterPassword)
        );
    }

    @Test
    void shouldRejectNullPassword() {

        assertThrows(
            IllegalArgumentException.class,
            () -> store.createVault(null)
        );
    }

    @Test
    void shouldOpenVaultWithCorrectPassword() throws IOException {
        char[] masterPassword = UUID.randomUUID().toString().toCharArray();

        try {
            store.createVault(masterPassword);

            var database = store.openVault(masterPassword);

            assertNotNull(database);
            assertEquals("ProManage Credentials", database.getName());
        } finally {
            Arrays.fill(masterPassword, '\0');
        }
    }

    @Test
    void shouldRejectIncorrectMasterPassword() throws IOException {
        char[] masterPassword = UUID.randomUUID().toString().toCharArray();
        char[] incorrectPassword = "IncorrectPassword".toCharArray();

        try {
            store.createVault(masterPassword);

            assertThrows(
                    IllegalStateException.class,
                    () -> store.openVault(incorrectPassword)
            );
        } finally {
            Arrays.fill(masterPassword, '\0');
            Arrays.fill(incorrectPassword, '\0');
        }
    }

    @Test
    void shouldRejectMissingVault() {
        char[] masterPassword = UUID.randomUUID().toString().toCharArray();

        try {
            var exception = assertThrows(
                    NoSuchFileException.class,
                    () -> store.openVault(masterPassword)
            );

            assertEquals(vaultPath.toString(), exception.getFile());
        } finally {
            Arrays.fill(masterPassword, '\0');
        }
    }
}