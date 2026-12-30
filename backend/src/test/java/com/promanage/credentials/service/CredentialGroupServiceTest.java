package com.promanage.credentials.service;

import com.promanage.credentials.storage.KeePassVaultStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.linguafranca.pwdb.Group;
import org.linguafranca.pwdb.kdbx.jackson.KdbxDatabase;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CredentialGroupServiceTest {

    private final CredentialGroupService service = new CredentialGroupService();
    private final KdbxDatabase database = new KdbxDatabase();

    @Test
    void shouldCreateGroupUnderVaultRoot() {
        Group group = service.createGroup(database, "ProManage");

        assertEquals("ProManage", group.getName());
        assertEquals(1, database.getRootGroup().getGroupsCount());
        assertEquals(group.getUuid(), database.getRootGroup().getGroups().getFirst().getUuid());
    }

    @Test
    void shouldAssignDistinctIdsToGroupsWithTheSameName() {
        Group first = service.createGroup(database, "Portfolio");
        Group second = service.createGroup(database, "Portfolio");

        assertNotNull(first.getUuid());
        assertNotNull(second.getUuid());
        assertNotEquals(first.getUuid(), second.getUuid());
    }

    @Test
    void shouldFindRequestedGroupById() {
        service.createGroup(database, "Portfolio");
        Group expected = service.createGroup(database, "ProManage");

        Group found = service.getGroupById(database, expected.getUuid());

        assertEquals(expected.getUuid(), found.getUuid());
        assertEquals("ProManage", found.getName());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void shouldRejectInvalidNameWithoutCreatingGroup(String name) {
        assertThrows(IllegalArgumentException.class, () -> service.createGroup(database, name));
        assertEquals(0, database.getRootGroup().getGroupsCount());
    }

    @Test
    void shouldRejectNullGroupId() {
        assertThrows(IllegalArgumentException.class, () -> service.getGroupById(database, null));
    }

    @Test
    void shouldRejectUnknownGroupId() {
        UUID unknownId = UUID.randomUUID();
        assertThrows(IllegalStateException.class, () -> service.getGroupById(database, unknownId));
    }

    @Test
    void shouldPersistGroupAfterReopeningVault(@TempDir Path directory) throws IOException {
        KeePassVaultStore store = new KeePassVaultStore(directory.resolve("test.kdbx").toString());
        char[] password = UUID.randomUUID().toString().toCharArray();

        try {
            store.createVault(password);
            store.saveVault(password, vault -> service.createGroup(vault, "ProManage"));

            KdbxDatabase reopened = store.openVault(password);
            Group root = reopened.getRootGroup();
            assertEquals(1, root.getGroupsCount());
            UUID savedId = root.getGroups().getFirst().getUuid();
            assertEquals("ProManage", service.getGroupById(reopened, savedId).getName());
        } finally {
            Arrays.fill(password, '\0');
        }
    }
}
