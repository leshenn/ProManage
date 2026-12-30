package com.promanage.credentials.service;

import com.promanage.credentials.storage.KeePassVaultStore;
import com.promanage.projects.entity.LinkedFolder;
import com.promanage.projects.repository.LinkedFolderRepository;
import com.promanage.projects.service.ProjectLookupService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.linguafranca.pwdb.kdbx.jackson.KdbxDatabase;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CredentialServiceTest {
    private final LinkedFolderRepository repository = mock(LinkedFolderRepository.class);
    private final LinkedFolder project = new LinkedFolder("Portfolio", "C:/Projects/Portfolio");
    private final char[] password = UUID.randomUUID().toString().toCharArray();
    private KeePassVaultStore store;
    private CredentialService service;

    @BeforeEach
    void setUp(@TempDir Path directory) throws IOException {
        when(repository.findById(1L)).thenReturn(Optional.of(project));
        store = spy(new KeePassVaultStore(directory.resolve("test.kdbx").toString()));
        store.createVault(password);
        service = new CredentialService(repository, new CredentialGroupService(),
                store, new ProjectLookupService(repository));
    }

    @AfterEach
    void clearPassword() {
        Arrays.fill(password, '\0');
    }

    @Test
    void shouldLinkProjectToSavedGroup() throws IOException {
        UUID id = service.getOrCreateProjectGroup(1L, password);

        assertNotNull(id);
        assertEquals(id, project.getCredentialGroupId());
        assertEquals("Portfolio", store.openVault(password).findGroup(id).getName());
        verify(repository).save(project);
    }

    @Test
    void shouldReuseExistingGroupWithoutWriting() throws IOException {
        store.saveVault(password, db -> db.getRootGroup().addGroup("Portfolio"));
        UUID id = store.openVault(password).getRootGroup().getGroups().getFirst().getUuid();
        project.assignCredentialGroup(id);
        clearInvocations(store);

        assertEquals(id, service.getOrCreateProjectGroup(1L, password));
        verify(store, never()).saveVault(any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void shouldCreateOnlyOneGroupAcrossTwoVisits() throws IOException {
        UUID first = service.getOrCreateProjectGroup(1L, password);
        UUID second = service.getOrCreateProjectGroup(1L, password);

        assertEquals(first, second);
        assertEquals(1, store.openVault(password).getRootGroup().getGroupsCount());
        verify(repository, times(1)).save(project);
    }

    @Test
    void shouldRejectWrongPasswordBeforeLinkingProject() throws IOException {
        assertThrows(IllegalStateException.class,
                () -> service.getOrCreateProjectGroup(1L, "wrong".toCharArray()));
        assertNull(project.getCredentialGroupId());
        assertEquals(0, store.openVault(password).getRootGroup().getGroupsCount());
        verify(repository, never()).save(any());
    }

    @Test
    void shouldReturnNotFoundBeforeOpeningVault() throws IOException {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        var error = assertThrows(ResponseStatusException.class,
                () -> service.getOrCreateProjectGroup(99L, password));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(store, never()).openVault(any());
        verify(store, never()).saveVault(any(), any());
    }

    @Test
    void shouldRejectMissingGroupWithoutCreatingAReplacement() throws IOException {
        UUID missing = UUID.randomUUID();
        project.assignCredentialGroup(missing);

        assertThrows(IllegalStateException.class,
                () -> service.getOrCreateProjectGroup(1L, password));
        assertEquals(missing, project.getCredentialGroupId());
        verify(store, never()).saveVault(any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void shouldSkipRepositorySaveIfVaultWriteFailsAfterEdit() throws IOException {
        // Simulate a disk failure after the edit ran but before publishing the file.
        doAnswer(invocation -> {
            Consumer<KdbxDatabase> edit = invocation.getArgument(1);
            edit.accept(store.openVault(password));
            throw new IOException("Simulated write failure");
        }).when(store).saveVault(eq(password), any());

        assertThrows(IOException.class, () -> service.getOrCreateProjectGroup(1L, password));
        verify(repository, never()).save(any());
        assertEquals(0, store.openVault(password).getRootGroup().getGroupsCount());
    }
}
