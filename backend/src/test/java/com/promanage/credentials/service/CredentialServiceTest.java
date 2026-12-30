package com.promanage.credentials.service;

import com.promanage.credentials.dto.AddCredentialRequest;
import com.promanage.credentials.dto.UpdateCredentialRequest;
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

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
        service = new CredentialService(
                repository,
                new CredentialGroupService(),
                store,
                new ProjectLookupService(repository),
                new CredentialEntryService()
        );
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

    @Test
    void shouldAddCredentialToExistingGroup() throws IOException {
        store.saveVault(password, db -> {
            db.getRootGroup().addGroup("Other project");
            db.getRootGroup().addGroup("Portfolio");
        });
        var groups = store.openVault(password).getRootGroup().getGroups();
        UUID otherId = groups.getFirst().getUuid();
        UUID targetId = groups.getLast().getUuid();
        project.assignCredentialGroup(targetId);

        service.addCredential(1L, password, credential("Hosting"));

        var reopened = store.openVault(password);
        assertEquals(2, reopened.getRootGroup().getGroupsCount());
        assertEquals(0, reopened.findGroup(otherId).getEntriesCount());
        assertEquals(1, reopened.findGroup(targetId).getEntriesCount());
        assertEquals("Hosting", reopened.findGroup(targetId).getEntries().getFirst().getTitle());
        verify(repository, never()).save(any());
    }

    @Test
    void shouldCreateGroupWhenAddingFirstCredential() throws IOException {
        service.addCredential(1L, password, credential("Hosting"));

        UUID id = project.getCredentialGroupId();
        assertNotNull(id);
        var vault = store.openVault(password);
        assertEquals(1, vault.getRootGroup().getGroupsCount());
        var group = vault.findGroup(id);
        assertNotNull(group);
        assertEquals(project.getName(), group.getName());
        assertEquals(1, group.getEntriesCount());
        verify(repository).save(project);
    }

    @Test
    void shouldAddMultipleCredentialsToSameProject() throws IOException {
        service.addCredential(1L, password, credential("Hosting"));
        UUID originalId = project.getCredentialGroupId();
        service.addCredential(1L, password, credential("Database"));

        assertEquals(originalId, project.getCredentialGroupId());
        var vault = store.openVault(password);
        assertEquals(1, vault.getRootGroup().getGroupsCount());
        var titles = vault.findGroup(originalId).getEntries().stream()
                .map(entry -> entry.getTitle()).sorted().toList();
        assertEquals(List.of("Database", "Hosting"), titles);
        verify(repository, times(1)).save(project);
    }

    @Test
    void shouldRejectIncorrectMasterPasswordWhenAddingCredential() throws IOException {
        assertThrows(IllegalStateException.class, () ->
                service.addCredential(1L, "wrong".toCharArray(), credential("Hosting")));

        assertNull(project.getCredentialGroupId());
        assertEquals(0, store.openVault(password).getRootGroup().getGroupsCount());
        verify(repository, never()).save(any());
    }

    @Test
    void shouldRejectMissingProjectWhenAddingCredential() throws IOException {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        var error = assertThrows(ResponseStatusException.class, () ->
                service.addCredential(99L, password, credential("Hosting")));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(store, never()).openVault(any());
        verify(store, never()).saveVault(any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void shouldPersistNewCredentialAfterReopeningVault() throws IOException {
        var request = credential("Hosting");
        service.addCredential(1L, password, request);

        var reopened = store.openVault(password);
        var group = reopened.findGroup(project.getCredentialGroupId());
        var saved = group.getEntries().getFirst();
        assertNotNull(saved.getUuid());
        assertEquals(request.title(), saved.getTitle());
        assertEquals(request.username(), saved.getUsername());
        assertArrayEquals(request.password(), saved.getPassword().toCharArray());
        assertEquals(request.url(), saved.getUrl());
        assertEquals(request.notes(), saved.getNotes());
    }

    @Test
    void shouldReturnOnlySummaryFieldsWithoutWriting() throws IOException {
        service.addCredential(1L, password, credential("Hosting"));
        var saved = store.openVault(password).findGroup(project.getCredentialGroupId())
                .getEntries().getFirst();
        clearInvocations(store, repository);

        var summaries = service.getCredentials(1L, password);

        assertEquals(1, summaries.size());
        var summary = summaries.getFirst();
        assertEquals(saved.getUuid(), summary.id());
        assertEquals("Hosting", summary.title());
        assertEquals("tester", summary.username());

        // Check the complete JSON shape so extra fields cannot silently appear.
        var mapper = JsonMapper.builder().build();
        var expected = mapper.createObjectNode();
        expected.put("id", saved.getUuid().toString());
        expected.put("title", "Hosting");
        expected.put("username", "tester");
        assertEquals(expected, mapper.readTree(mapper.writeValueAsString(summary)));
        verify(store, never()).saveVault(any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void shouldSortSummariesAndExcludeOtherProjects() throws IOException {
        var other = new LinkedFolder("Other", "C:/Projects/Other");
        when(repository.findById(2L)).thenReturn(Optional.of(other));
        service.addCredential(1L, password, credential("WordPress"));
        service.addCredential(2L, password, credential("Private account"));
        service.addCredential(1L, password, credential("database"));

        var summaries = service.getCredentials(1L, password);

        assertEquals(List.of("database", "WordPress"),
                summaries.stream().map(summary -> summary.title()).toList());
    }

    @Test
    void shouldReturnEmptyListWithoutCreatingGroup() throws IOException {
        assertTrue(service.getCredentials(1L, password).isEmpty());

        assertNull(project.getCredentialGroupId());
        verify(store, never()).saveVault(any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void shouldReturnEmptyListForExistingEmptyGroup() throws IOException {
        service.getOrCreateProjectGroup(1L, password);

        assertTrue(service.getCredentials(1L, password).isEmpty());
    }

    @Test
    void shouldRequireCorrectPasswordEvenWithoutGroup() {
        assertThrows(IllegalStateException.class,
                () -> service.getCredentials(1L, "wrong".toCharArray()));
    }

    @Test
    void shouldRejectWrongPasswordForPopulatedGroup() throws IOException {
        service.addCredential(1L, password, credential("Hosting"));

        assertThrows(IllegalStateException.class,
                () -> service.getCredentials(1L, "wrong".toCharArray()));
    }

    @Test
    void shouldRejectUnknownProjectBeforeReadingCredentials() throws IOException {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        var error = assertThrows(ResponseStatusException.class,
                () -> service.getCredentials(99L, password));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(store, never()).openVault(any());
    }

    @Test
    void shouldReportMissingLinkedGroupInsteadOfReturningEmptyList() throws IOException {
        UUID missing = UUID.randomUUID();
        project.assignCredentialGroup(missing);

        assertThrows(IllegalStateException.class, () -> service.getCredentials(1L, password));

        assertEquals(missing, project.getCredentialGroupId());
        verify(store, never()).saveVault(any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void shouldRetrieveCredentialDetailsById() throws IOException {
        UUID id = addTestCredential();
        service.addCredential(1L, password, credential("Another account"));

        var details = service.getCredentialById(1L, id, password);

        assertEquals(id, details.id());
        assertEquals("Hosting", details.title());
        assertEquals("tester", details.username());
        assertEquals("https://example.com", details.url());
        assertEquals("Test account", details.notes());
    }

    @Test
    void shouldExcludePasswordFromCredentialDetailsJson() throws IOException {
        UUID id = addTestCredential();
        var details = service.getCredentialById(1L, id, password);

        // Check the full JSON shape to catch any extra fields.
        var mapper = JsonMapper.builder().build();
        var expected = mapper.createObjectNode();
        expected.put("id", id.toString());
        expected.put("title", "Hosting");
        expected.put("username", "tester");
        expected.put("url", "https://example.com");
        expected.put("notes", "Test account");
        assertEquals(expected, mapper.readTree(mapper.writeValueAsString(details)));
    }

    @Test
    void shouldRejectUnknownCredentialId() throws IOException {
        addTestCredential();
        UUID unknown = UUID.randomUUID();

        assertThrows(IllegalArgumentException.class,
                () -> service.getCredentialById(1L, unknown, password));
    }

    @Test
    void shouldRejectCredentialFromDifferentProject() throws IOException {
        UUID id = addTestCredential();
        var other = new LinkedFolder("Other", "C:/Projects/Other");
        when(repository.findById(2L)).thenReturn(Optional.of(other));
        service.addCredential(2L, password, credential("Hosting"));

        assertThrows(IllegalArgumentException.class,
                () -> service.getCredentialById(2L, id, password));
    }

    @Test
    void shouldRejectIncorrectMasterPasswordForDetails() throws IOException {
        UUID id = addTestCredential();

        assertThrows(IllegalStateException.class,
                () -> service.getCredentialById(1L, id, "wrong".toCharArray()));
    }

    @Test
    void shouldRejectDetailsForProjectWithoutCredentialGroup() throws IOException {
        var error = assertThrows(ResponseStatusException.class,
                () -> service.getCredentialById(1L, UUID.randomUUID(), password));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        assertNull(project.getCredentialGroupId());
        verify(store, never()).saveVault(any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void shouldNotWriteWhenRetrievingCredentialDetails() throws IOException {
        UUID id = addTestCredential();
        clearInvocations(store, repository);

        service.getCredentialById(1L, id, password);

        verify(store, never()).saveVault(any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void shouldRevealPasswordForRequestedEntry() throws IOException {
        UUID firstId = addTestCredential();
        service.addCredential(1L, password, new AddCredentialRequest(
                "Second account", "tester", " second dummy ".toCharArray(), null, null));
        var secondId = service.getCredentials(1L, password).stream()
                .filter(summary -> !summary.id().equals(firstId))
                .findFirst().orElseThrow().id();

        assertEquals(" second dummy ", service.revealPassword(1L, secondId, password).password());
        assertEquals("dummy password", service.revealPassword(1L, firstId, password).password());
    }

    @Test
    void shouldSerializeOnlyPasswordForReveal() throws IOException {
        UUID id = addTestCredential();
        var response = service.revealPassword(1L, id, password);

        var mapper = JsonMapper.builder().build();
        var expected = mapper.createObjectNode().put("password", "dummy password");
        assertEquals(expected, mapper.readTree(mapper.writeValueAsString(response)));
    }

    @Test
    void shouldRedactPasswordFromToString() throws IOException {
        UUID id = addTestCredential();
        var response = service.revealPassword(1L, id, password);

        assertFalse(response.toString().contains(response.password()));
        assertTrue(response.toString().contains("REDACTED"));
    }

    @Test
    void shouldRejectIncorrectMasterPasswordOnReveal() throws IOException {
        UUID id = addTestCredential();

        assertThrows(IllegalStateException.class,
                () -> service.revealPassword(1L, id, "wrong".toCharArray()));
    }

    @Test
    void shouldRejectCrossProjectPasswordReveal() throws IOException {
        UUID id = addTestCredential();
        var other = new LinkedFolder("Other", "C:/Projects/Other");
        when(repository.findById(2L)).thenReturn(Optional.of(other));
        service.addCredential(2L, password, credential("Hosting"));

        assertThrows(IllegalArgumentException.class,
                () -> service.revealPassword(2L, id, password));
    }

    @Test
    void shouldRejectUnknownCredentialOnReveal() throws IOException {
        addTestCredential();
        UUID missing = UUID.randomUUID();

        assertThrows(IllegalArgumentException.class,
                () -> service.revealPassword(1L, missing, password));
    }

    @Test
    void shouldNotWriteWhenRevealingPassword() throws IOException {
        UUID id = addTestCredential();
        clearInvocations(store, repository);

        service.revealPassword(1L, id, password);

        verify(store, never()).saveVault(any(), any());
        verify(repository, never()).save(any());
    }

    @Test
    void shouldPersistCredentialUpdate() throws IOException {
        UUID id = addTestCredential();
        UUID groupId = project.getCredentialGroupId();

        service.updateCredential(1L, id, password, replacement());

        var saved = store.openVault(password).findGroup(groupId);
        assertEquals(1, saved.getEntriesCount());
        var entry = saved.getEntries().getFirst();
        assertEquals(id, entry.getUuid());
        assertEquals("Production", entry.getTitle());
        assertEquals("operator", entry.getUsername());
        assertEquals(" new dummy ", entry.getPassword());
        assertEquals("https://example.org", entry.getUrl());
        assertEquals("Updated", entry.getNotes());
    }

    @Test
    void shouldPreserveExistingPasswordOnMetadataUpdate() throws IOException {
        UUID id = addTestCredential();
        var request = new UpdateCredentialRequest("Renamed", "editor", null, null, null);

        service.updateCredential(1L, id, password, request);

        var details = service.getCredentialById(1L, id, password);
        assertEquals("Renamed", details.title());
        assertEquals("editor", details.username());
        assertEquals("", details.url());
        assertEquals("", details.notes());
        assertEquals("dummy password", service.revealPassword(1L, id, password).password());
    }

    @Test
    void shouldLeaveVaultUnchangedForEmptyReplacement() throws IOException {
        UUID id = addTestCredential();
        var request = new UpdateCredentialRequest("Changed", null, new char[0], null, null);

        assertThrows(IllegalArgumentException.class, () -> service.updateCredential(1L, id, password, request));

        assertEquals("Hosting", service.getCredentialById(1L, id, password).title());
        assertEquals("dummy password", service.revealPassword(1L, id, password).password());
    }

    @Test
    void shouldRejectCrossProjectUpdate() throws IOException {
        UUID id = addTestCredential();
        var other = new LinkedFolder("Other", "C:/Projects/Other");
        when(repository.findById(2L)).thenReturn(Optional.of(other));
        service.addCredential(2L, password, credential("Hosting"));

        assertThrows(IllegalArgumentException.class, () -> service.updateCredential(2L, id, password, replacement()));

        assertEquals("Hosting", service.getCredentialById(1L, id, password).title());
        assertEquals("Hosting", service.getCredentials(2L, password).getFirst().title());
    }

    @Test
    void shouldRejectIncorrectMasterPasswordOnUpdate() throws IOException {
        UUID id = addTestCredential();

        assertThrows(IllegalStateException.class, () ->
                service.updateCredential(1L, id, "wrong".toCharArray(), replacement()));

        assertEquals("dummy password", service.revealPassword(1L, id, password).password());
    }

    @Test
    void shouldRejectUnknownCredentialUpdate() throws IOException {
        UUID id = addTestCredential();

        assertThrows(IllegalArgumentException.class, () ->
                service.updateCredential(1L, UUID.randomUUID(), password, replacement()));

        var summaries = service.getCredentials(1L, password);
        assertEquals(1, summaries.size());
        assertEquals(id, summaries.getFirst().id());
        assertEquals("Hosting", summaries.getFirst().title());
    }

    @Test
    void shouldNotCreateGroupDuringUpdate() throws IOException {
        var error = assertThrows(ResponseStatusException.class, () ->
                service.updateCredential(1L, UUID.randomUUID(), password, replacement()));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        assertNull(project.getCredentialGroupId());
        assertEquals(0, store.openVault(password).getRootGroup().getGroupsCount());
        verify(repository, never()).save(any());
    }

    @Test
    void shouldValidateUpdateRequestAndRedactItsText() {
        try (var factory = jakarta.validation.Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertTrue(validator.validate(new UpdateCredentialRequest("Login", null, null, null, null)).isEmpty());
            assertFalse(validator.validate(new UpdateCredentialRequest("Login", null, new char[0], null, null)).isEmpty());
            assertFalse(validator.validate(new UpdateCredentialRequest("  ", null, null, null, null)).isEmpty());
            assertTrue(validator.validate(replacement()).isEmpty());
        }
        assertEquals("UpdateCredentialRequest[REDACTED]", replacement().toString());
    }

    @Test
    void shouldDeleteCredential() throws IOException {
        UUID id = addTestCredential();

        service.deleteCredential(1L, id, password);

        assertTrue(service.getCredentials(1L, password).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> service.revealPassword(1L, id, password));
    }

    @Test
    void shouldPersistCredentialDeletion() throws IOException {
        UUID id = addTestCredential();
        UUID groupId = project.getCredentialGroupId();

        service.deleteCredential(1L, id, password);

        var reopened = store.openVault(password);
        assertNotNull(reopened.findGroup(groupId));
        assertNull(reopened.findEntry(id));
    }

    @Test
    void shouldPreserveOtherCredentials() throws IOException {
        UUID removedId = addTestCredential();
        // A duplicate title ensures deletion uses the UUID.
        service.addCredential(1L, password, new AddCredentialRequest(
                "Hosting", "other", "second dummy".toCharArray(), null, null));
        UUID retainedId = service.getCredentials(1L, password).stream()
                .filter(summary -> !summary.id().equals(removedId))
                .findFirst().orElseThrow().id();

        service.deleteCredential(1L, removedId, password);

        var entries = store.openVault(password).findGroup(project.getCredentialGroupId()).getEntries();
        assertEquals(1, entries.size());
        assertEquals(retainedId, entries.getFirst().getUuid());
        assertEquals("other", entries.getFirst().getUsername());
        assertEquals("second dummy", entries.getFirst().getPassword());
    }

    @Test
    void shouldPreserveEmptyCredentialGroup() throws IOException {
        UUID id = addTestCredential();
        UUID groupId = project.getCredentialGroupId();
        clearInvocations(repository);

        service.deleteCredential(1L, id, password);

        assertEquals(groupId, project.getCredentialGroupId());
        var group = store.openVault(password).findGroup(groupId);
        assertNotNull(group);
        assertEquals(0, group.getEntriesCount());
        verify(repository, never()).save(any());
    }

    @Test
    void shouldRejectCrossProjectDeletion() throws IOException {
        UUID id = addTestCredential();
        var other = new LinkedFolder("Other", "C:/Projects/Other");
        when(repository.findById(2L)).thenReturn(Optional.of(other));
        service.addCredential(2L, password, credential("Hosting"));
        UUID otherId = service.getCredentials(2L, password).getFirst().id();

        assertThrows(IllegalArgumentException.class, () -> service.deleteCredential(2L, id, password));

        var reopened = store.openVault(password);
        assertEquals(id, reopened.findGroup(project.getCredentialGroupId()).getEntries().getFirst().getUuid());
        assertEquals(otherId, reopened.findGroup(other.getCredentialGroupId()).getEntries().getFirst().getUuid());
    }

    @Test
    void shouldRejectIncorrectPasswordOnDeletion() throws IOException {
        UUID id = addTestCredential();

        assertThrows(IllegalStateException.class, () ->
                service.deleteCredential(1L, id, "wrong".toCharArray()));

        assertEquals("dummy password", service.revealPassword(1L, id, password).password());
    }

    @Test
    void shouldRejectUnknownCredentialDeletion() throws IOException {
        UUID id = addTestCredential();
        UUID unknown = UUID.randomUUID();

        assertThrows(IllegalArgumentException.class, () -> service.deleteCredential(1L, unknown, password));

        var summaries = service.getCredentials(1L, password);
        assertEquals(1, summaries.size());
        assertEquals(id, summaries.getFirst().id());
    }

    @Test
    void shouldNotCreateGroupDuringDeletion() throws IOException {
        var error = assertThrows(ResponseStatusException.class,
                () -> service.deleteCredential(1L, UUID.randomUUID(), password));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        assertNull(project.getCredentialGroupId());
        assertEquals(0, store.openVault(password).getRootGroup().getGroupsCount());
        verify(repository, never()).save(any());
    }

    private UpdateCredentialRequest replacement() {
        return new UpdateCredentialRequest("Production", "operator", " new dummy ".toCharArray(),
                "https://example.org", "Updated");
    }

    private UUID addTestCredential() throws IOException {
        service.addCredential(1L, password, credential("Hosting"));
        return store.openVault(password).findGroup(project.getCredentialGroupId())
                .getEntries().getFirst().getUuid();
    }

    private AddCredentialRequest credential(String title) {
        return new AddCredentialRequest(title, "tester", "dummy password".toCharArray(),
                "https://example.com", "Test account");
    }
}
