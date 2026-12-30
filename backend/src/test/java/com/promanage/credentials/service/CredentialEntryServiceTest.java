package com.promanage.credentials.service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import org.linguafranca.pwdb.Entry;
import org.linguafranca.pwdb.Group;
import org.linguafranca.pwdb.kdbx.jackson.KdbxDatabase;

import com.promanage.credentials.storage.KeePassVaultStore;

import static org.junit.jupiter.api.Assertions.*;

public class CredentialEntryServiceTest {

    private final CredentialEntryService service =
            new CredentialEntryService();

    private KdbxDatabase database;
    private Group group;

    @BeforeEach
    void setUp() {
        database = new KdbxDatabase();

        group = database.getRootGroup()
                .addGroup("Test Project");
    }

    /**
     * Verify that a credential is created correctly.
     */
    @Test
    void shouldCreateEntry() {

        // Arrange
        String title = "Database Login";
        String username = "admin";
        char[] password = "TestPassword123".toCharArray();
        String url = "https://example.com";
        String notes = "Development database";

        // Act
        Entry entry = service.createEntry(
                group,
                title,
                username,
                password,
                url,
                notes
        );

        // Assert
        assertNotNull(entry);
        assertNotNull(entry.getUuid());
        assertEquals(title, entry.getTitle());
        assertEquals(username, entry.getUsername());
        assertEquals("TestPassword123", entry.getPassword());
        assertEquals(url, entry.getUrl());
        assertEquals(notes, entry.getNotes());

        // Verify that the entry belongs to the group.
        assertEquals(1, group.getEntriesCount());

        assertEquals(
                entry.getUuid(),
                group.getEntries().getFirst().getUuid()
        );
    }

    /**
     * Verify that a credential cannot be created without a group.
     */
    @Test
    void shouldRejectNullGroup() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.createEntry(
                        null,
                        "Database Login",
                        "admin",
                        "TestPassword123".toCharArray(),
                        "https://example.com",
                        "Development database"
                )
        );

        assertEquals(
                "A credential group is required.",
                exception.getMessage()
        );
    }

    /**
     * Verify that null, empty and blank titles are rejected.
     */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void shouldRejectInvalidTitle(String title) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.createEntry(
                        group,
                        title,
                        "admin",
                        "TestPassword123".toCharArray(),
                        "https://example.com",
                        "Development database"
                )
        );

        assertEquals(
                "A credential title is required.",
                exception.getMessage()
        );

        assertEquals(0, group.getEntriesCount());
    }

    /**
     * Verify that null and empty passwords are rejected.
     */
    @ParameterizedTest
    @NullAndEmptySource
    void shouldRejectInvalidPassword(char[] password) {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.createEntry(
                        group,
                        "Database Login",
                        "admin",
                        password,
                        "https://example.com",
                        "Development database"
                )
        );

        assertEquals(
                "A credential password is required.",
                exception.getMessage()
        );

        assertEquals(0, group.getEntriesCount());
    }

    /**
     * Verify that optional fields can be omitted.
     */
    @Test
    void shouldAcceptOptionalFields() {

        Entry entry = service.createEntry(
                group,
                "Database Login",
                null,
                "TestPassword123".toCharArray(),
                null,
                null
        );

        assertNotNull(entry);
        assertEquals("", entry.getUsername());
        assertEquals("", entry.getUrl());
        assertEquals("", entry.getNotes());
    }

    /**
     * Verify that passwords retain their original whitespace.
     */
    @Test
    void shouldPreservePasswordWhitespace() {

        char[] password = "  TestPassword123  ".toCharArray();

        Entry entry = service.createEntry(
                group,
                "Database Login",
                "admin",
                password,
                null,
                null
        );

        assertEquals(
                "  TestPassword123  ",
                entry.getPassword()
        );
    }

    /**
     * Verify that unnecessary whitespace is removed from titles.
     */
    @Test
    void shouldTrimCredentialTitle() {

        Entry entry = service.createEntry(
                group,
                "  Database Login  ",
                "admin",
                "TestPassword123".toCharArray(),
                null,
                null
        );

        assertEquals("Database Login", entry.getTitle());
    }

    /**
     * Verify that credentials are added to the correct project.
     */
    @Test
    void shouldAddEntryToCorrectGroup() {

        Group secondGroup = database.getRootGroup()
                .addGroup("Second Project");

        service.createEntry(
                group,
                "Database Login",
                "admin",
                "TestPassword123".toCharArray(),
                null,
                null
        );

        assertEquals(1, group.getEntriesCount());
        assertEquals(0, secondGroup.getEntriesCount());
    }

    /**
     * Verify that multiple credentials receive different UUIDs.
     */
    @Test
    void shouldAssignUniqueEntryIds() {

        Entry firstEntry = service.createEntry(
                group,
                "Database Login",
                "admin",
                "TestPassword123".toCharArray(),
                null,
                null
        );

        Entry secondEntry = service.createEntry(
                group,
                "Website Login",
                "admin",
                "TestPassword456".toCharArray(),
                null,
                null
        );

        assertNotNull(firstEntry.getUuid());
        assertNotNull(secondEntry.getUuid());

        assertNotEquals(
                firstEntry.getUuid(),
                secondEntry.getUuid()
        );

        assertEquals(2, group.getEntriesCount());
    }

    /**
     * Verify that a credential survives saving and reopening
     * an encrypted KeePass vault.
     */
    @Test
    void shouldPersistEntryAfterReopeningVault(
            @TempDir Path temporaryDirectory
    ) throws IOException {

        // Arrange
        Path vaultPath = temporaryDirectory.resolve("test.kdbx");

        KeePassVaultStore vaultStore =
                new KeePassVaultStore(vaultPath.toString());

        char[] masterPassword = UUID.randomUUID()
                .toString()
                .toCharArray();

        char[] credentialPassword =
                "TestPassword123".toCharArray();

        try {
            vaultStore.createVault(masterPassword);

            // Act
            vaultStore.saveVault(masterPassword, vault -> {

                Group projectGroup = vault.getRootGroup()
                        .addGroup("Test Project");

                service.createEntry(
                        projectGroup,
                        "Database Login",
                        "admin",
                        credentialPassword,
                        "https://example.com",
                        "Development database"
                );
            });

            // Reopen the saved vault.
            KdbxDatabase reopenedDatabase =
                    vaultStore.openVault(masterPassword);

            // Assert
            Group rootGroup = reopenedDatabase.getRootGroup();

            assertEquals(1, rootGroup.getGroupsCount());

            Group savedGroup = rootGroup.getGroups().getFirst();

            assertEquals("Test Project", savedGroup.getName());
            assertEquals(1, savedGroup.getEntriesCount());

            Entry savedEntry = savedGroup.getEntries().getFirst();

            assertEquals("Database Login", savedEntry.getTitle());
            assertEquals("admin", savedEntry.getUsername());
            assertEquals("TestPassword123", savedEntry.getPassword());
            assertEquals("https://example.com", savedEntry.getUrl());
            assertEquals("Development database", savedEntry.getNotes());

        } finally {
            Arrays.fill(masterPassword, '\0');
            Arrays.fill(credentialPassword, '\0');
        }
    }

    @Test
    void shouldRetrieveAllEntries() {
        Entry first = group.addEntry("Database Login");
        Entry second = group.addEntry("GitHub");
        database.getRootGroup().addGroup("Other Project").addEntry("Hosting");

        List<Entry> entries = service.getEntries(group);

        assertEquals(2, entries.size());
        List<UUID> ids = entries.stream().map(Entry::getUuid).toList();
        assertTrue(ids.contains(first.getUuid()));
        assertTrue(ids.contains(second.getUuid()));
    }

    @Test
    void shouldReturnEmptyList() {
        assertTrue(service.getEntries(group).isEmpty());
    }

    @Test
    void shouldSortEntriesAlphabetically() {
        group.addEntry("WordPress");
        group.addEntry("database");
        group.addEntry("GitHub");

        List<String> titles = service.getEntries(group).stream()
                .map(Entry::getTitle)
                .toList();

        assertEquals(List.of("database", "GitHub", "WordPress"), titles);
    }

    @Test
    void shouldFindEntryById() {
        group.addEntry("Database Login");
        Entry expected = group.addEntry("Database Login");

        Entry found = service.getEntryById(group, expected.getUuid());

        assertEquals(expected.getUuid(), found.getUuid());
    }

    @Test
    void shouldRejectNullEntryId() {
        assertThrows(IllegalArgumentException.class,
                () -> service.getEntryById(group, null));
    }

    @Test
    void shouldRejectUnknownEntryId() {
        group.addEntry("Database Login");
        UUID unknownId = UUID.randomUUID();

        assertThrows(IllegalArgumentException.class,
                () -> service.getEntryById(group, unknownId));
    }

    @Test
    void shouldRejectEntryFromDifferentGroup() {
        Group otherGroup = database.getRootGroup().addGroup("Second Project");
        Entry otherEntry = otherGroup.addEntry("Database Login");
        group.addEntry("Database Login");

        assertThrows(IllegalArgumentException.class,
                () -> service.getEntryById(group, otherEntry.getUuid()));
    }

    @Test
    void shouldUpdateEntry() {
        UUID id = createTestEntry(group).getUuid();

        service.updateEntry(group, id, "  Production  ", "operator",
                " new password ".toCharArray(), "https://example.org", "Updated");

        Entry updated = service.getEntryById(group, id);
        assertEquals("Production", updated.getTitle());
        assertEquals("operator", updated.getUsername());
        assertEquals(" new password ", updated.getPassword());
        assertEquals("https://example.org", updated.getUrl());
        assertEquals("Updated", updated.getNotes());
    }

    @Test
    void shouldPreserveEntryUuid() {
        UUID originalId = createTestEntry(group).getUuid();

        Entry updated = service.updateEntry(group, originalId, "Renamed", null,
                "new".toCharArray(), null, null);

        assertEquals(originalId, updated.getUuid());
        assertEquals("", updated.getUsername());
        assertEquals("", updated.getUrl());
        assertEquals("", updated.getNotes());
    }

    @Test
    void shouldNotDuplicateUpdatedEntry() {
        UUID id = createTestEntry(group).getUuid();

        service.updateEntry(group, id, "Updated", null, "new".toCharArray(), null, null);

        assertEquals(1, group.getEntriesCount());
        assertEquals(id, group.getEntries().getFirst().getUuid());
    }

    @Test
    void shouldRejectInvalidUpdate() {
        UUID id = createTestEntry(group).getUuid();

        assertThrows(IllegalArgumentException.class, () ->
                service.updateEntry(group, id, "  ", null, "new".toCharArray(), null, null));
        assertThrows(IllegalArgumentException.class, () ->
                service.updateEntry(group, id, "Changed", null, new char[0], null, null));

        Entry original = service.getEntryById(group, id);
        assertEquals("Login", original.getTitle());
        assertEquals("original", original.getPassword());
        assertEquals("admin", original.getUsername());
    }

    @Test
    void shouldPreventCrossGroupUpdate() {
        Group other = database.getRootGroup().addGroup("Other project");
        UUID id = createTestEntry(other).getUuid();
        createTestEntry(group);

        assertThrows(IllegalArgumentException.class, () ->
                service.updateEntry(group, id, "Changed", null, "new".toCharArray(), null, null));

        assertEquals("Login", service.getEntryById(other, id).getTitle());
        assertEquals("Login", group.getEntries().getFirst().getTitle());
    }

    @Test
    void shouldDeleteEntry() {
        UUID removed = createTestEntry(group).getUuid();
        UUID retained = createTestEntry(group).getUuid();

        service.deleteEntry(group, removed);

        assertEquals(1, group.getEntriesCount());
        assertEquals(retained, group.getEntries().getFirst().getUuid());
        assertThrows(IllegalArgumentException.class, () -> service.getEntryById(group, removed));
    }

    @Test
    void shouldRejectUnknownEntryDeletion() {
        UUID original = createTestEntry(group).getUuid();

        assertThrows(IllegalArgumentException.class, () -> service.deleteEntry(group, UUID.randomUUID()));

        assertEquals(original, group.getEntries().getFirst().getUuid());
    }

    @Test
    void shouldPreventCrossGroupDeletion() {
        Group other = database.getRootGroup().addGroup("Other project");
        UUID otherId = createTestEntry(other).getUuid();
        UUID localId = createTestEntry(group).getUuid();

        assertThrows(IllegalArgumentException.class, () -> service.deleteEntry(group, otherId));

        assertEquals(otherId, other.getEntries().getFirst().getUuid());
        assertEquals(localId, group.getEntries().getFirst().getUuid());
    }

    @Test
    void shouldPersistUpdatedEntry(@TempDir Path directory) throws IOException {
        char[] password = UUID.randomUUID().toString().toCharArray();
        try {
            KeePassVaultStore store = createTestVault(directory, password);
            Group saved = store.openVault(password).getRootGroup().getGroups().getFirst();
            UUID id = saved.getEntries().getFirst().getUuid();

            store.saveVault(password, vault -> service.updateEntry(
                    vault.findGroup(saved.getUuid()), id, "Updated", "operator",
                    "replacement".toCharArray(), null, null));

            Group reopened = store.openVault(password).findGroup(saved.getUuid());
            Entry updated = service.getEntryById(reopened, id);
            assertEquals("Updated", updated.getTitle());
            assertEquals("replacement", updated.getPassword());
            assertEquals(1, reopened.getEntriesCount());
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    @Test
    void shouldPersistDeletedEntry(@TempDir Path directory) throws IOException {
        char[] password = UUID.randomUUID().toString().toCharArray();
        try {
            KeePassVaultStore store = createTestVault(directory, password);
            Group saved = store.openVault(password).getRootGroup().getGroups().getFirst();
            UUID id = saved.getEntries().getFirst().getUuid();

            store.saveVault(password, vault -> service.deleteEntry(
                    vault.findGroup(saved.getUuid()), id));

            Group reopened = store.openVault(password).findGroup(saved.getUuid());
            assertNotNull(reopened);
            assertEquals(0, reopened.getEntriesCount());
            assertThrows(IllegalArgumentException.class, () -> service.getEntryById(reopened, id));
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    @Test
    void shouldPreservePasswordWhenNull() {
        UUID id = createTestEntry(group).getUuid();

        Entry updated = service.updateEntry(group, id, "Renamed", null, null, null, null);

        assertEquals("Renamed", updated.getTitle());
        assertEquals("original", updated.getPassword());
    }

    @Test
    void shouldRejectEmptyReplacementBeforeChangingEntry() {
        Entry original = createTestEntry(group);

        assertThrows(IllegalArgumentException.class, () ->
                service.updateEntry(group, original.getUuid(), "Changed", null, new char[0], null, null));

        assertEquals("Login", original.getTitle());
        assertEquals("original", original.getPassword());
    }

    private Entry createTestEntry(Group target) {
        return service.createEntry(target, "Login", "admin", "original".toCharArray(),
                "https://example.com", "Test notes");
    }

    private KeePassVaultStore createTestVault(Path directory, char[] password) throws IOException {
        KeePassVaultStore store = new KeePassVaultStore(directory.resolve("test.kdbx").toString());
        store.createVault(password);
        store.saveVault(password, vault -> createTestEntry(vault.getRootGroup().addGroup("Project")));
        return store;
    }
}