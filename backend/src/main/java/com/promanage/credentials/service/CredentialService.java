package com.promanage.credentials.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.promanage.credentials.storage.KeePassVaultStore;
import com.promanage.projects.repository.LinkedFolderRepository;
import com.promanage.projects.service.ProjectLookupService;
import com.promanage.credentials.dto.AddCredentialRequest;
import com.promanage.credentials.dto.CredentialSummaryResponse;
import com.promanage.projects.entity.LinkedFolder;
import com.promanage.credentials.dto.CredentialSummaryResponse;
import com.promanage.credentials.dto.CredentialDetailsResponse;
import com.promanage.credentials.dto.CredentialPasswordResponse;
import com.promanage.credentials.dto.UpdateCredentialRequest;

import java.io.IOException;
import java.util.UUID;
import java.util.List;

import org.linguafranca.pwdb.Group;
import org.linguafranca.pwdb.kdbx.jackson.KdbxDatabase;
import org.linguafranca.pwdb.Entry;

/**
 * Coordinates credential management between saved
 * projects and the encrypted KeePass vault.
 */
@Service
public class CredentialService {

    private final LinkedFolderRepository linkedFolderRepository;
    private final CredentialGroupService credentialGroupService;
    private final KeePassVaultStore vaultStore;
    private final ProjectLookupService projectLookupService;
    private final CredentialEntryService credentialEntryService;

    public CredentialService(
            LinkedFolderRepository linkedFolderRepository,
            CredentialGroupService credentialGroupService,
            KeePassVaultStore vaultStore,
            ProjectLookupService projectLookupService,
            CredentialEntryService credentialEntryService
    ) {
        this.linkedFolderRepository = linkedFolderRepository;
        this.credentialGroupService = credentialGroupService;
        this.vaultStore = vaultStore;
        this.projectLookupService = projectLookupService;
        this.credentialEntryService = credentialEntryService;
    }

    /**
     * Retrieves an existing credential group or creates
     * a new group for the selected project.
     */
    public synchronized UUID getOrCreateProjectGroup(
            Long projectId,
            char[] masterPassword
    ) throws IOException {

        // Retrieve the selected project from H2.
        LinkedFolder project = projectLookupService.getProjectById(projectId);

        // Retrieve the associated KeePass group ID.
        UUID groupId = project.getCredentialGroupId();

        // Verify and retrieve an existing credential group.
        if (groupId != null) {

            KdbxDatabase database = vaultStore.openVault(masterPassword);

            Group group = credentialGroupService.getGroupById(
                    database,
                    groupId
            );

            return group.getUuid();
        }

        // Create a new credential group within the vault.
        vaultStore.saveVault(masterPassword, database -> {

            Group newGroup = credentialGroupService.createGroup(
                    database,
                    project.getName()
            );

            project.assignCredentialGroup(newGroup.getUuid());
        });

        // Persist the credential group reference in H2.
        linkedFolderRepository.save(project);

        return project.getCredentialGroupId();
    }

    /**
     * Adds a new credential to the selected project's
     * encrypted KeePass group.
     */
    public synchronized void addCredential(
            Long projectId,
            char[] masterPassword,
            AddCredentialRequest request
    ) throws IOException {

        // Retrieve or create the project's credential group.
        UUID groupId = getOrCreateProjectGroup(
                projectId,
                masterPassword
        );

        // Open the vault and persist the new credential.
        vaultStore.saveVault(masterPassword, database -> {

            // Retrieve the project's group from the opened vault.
            Group group = credentialGroupService.getGroupById(
                    database,
                    groupId
            );

            // Create the credential within the selected group.
            credentialEntryService.createEntry(
                    group,
                    request.title(),
                    request.username(),
                    request.password(),
                    request.url(),
                    request.notes()
            );
        });
    }


    /**
     * Retrieves credential summaries belonging to the selected
     * project without exposing stored passwords.
     */
    public List<CredentialSummaryResponse> getCredentials(
            Long projectId,
            char[] masterPassword
    ) throws IOException {

        // Retrieve the selected project from H2.
        LinkedFolder project = projectLookupService.getProjectById(
                projectId
        );

        // Unlock the KeePass vault.
        KdbxDatabase database = vaultStore.openVault(masterPassword);

        // Retrieve the project's credential group reference.
        UUID groupId = project.getCredentialGroupId();

        // Return an empty list if no group has been created.
        if (groupId == null) {
            return List.of();
        }

        // Retrieve the project's credential group.
        Group group = credentialGroupService.getGroupById(
                database,
                groupId
        );

        // Retrieve the sorted credentials.
        List<Entry> entries = credentialEntryService.getEntries(group);

        // Convert KeePass entries into credential summaries.
        return entries.stream()
                .map(entry -> new CredentialSummaryResponse(
                        entry.getUuid(),
                        entry.getTitle(),
                        entry.getUsername()
                ))
                .toList();
    }

    /**
     * Retrieves the details of a specific credential
     * without exposing its password.
     */
    public CredentialDetailsResponse getCredentialById(
            Long projectId,
            UUID entryId,
            char[] masterPassword
    ) throws IOException {

        // Retrieve the requested credential.
        Entry entry = getCredentialEntry(
                projectId,
                entryId,
                masterPassword
        );

        // Convert the credential into a response DTO.
        return new CredentialDetailsResponse(
                entry.getUuid(),
                entry.getTitle(),
                entry.getUsername(),
                entry.getUrl(),
                entry.getNotes()
        );
    }

    /**
     * Unlocks the vault and retrieves a credential
     * belonging to the selected project.
     */
    private Entry getCredentialEntry(
            Long projectId,
            UUID entryId,
            char[] masterPassword
    ) throws IOException {

        // Retrieve the selected project.
        LinkedFolder project = projectLookupService.getProjectById(
                projectId
        );

        // Unlock the KeePass vault.
        KdbxDatabase database = vaultStore.openVault(masterPassword);

        // Retrieve the project's credential group reference.
        UUID groupId = project.getCredentialGroupId();

        if (groupId == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Credential not found."
            );
        }

        // Retrieve the project's credential group.
        Group group = credentialGroupService.getGroupById(
                database,
                groupId
        );

        // Retrieve the credential within the selected group.
        return credentialEntryService.getEntryById(
                group,
                entryId
        );
    }

    /**
     * Retrieves the password of a specific credential
     * following successful vault authentication.
     */
    public CredentialPasswordResponse revealPassword(
            Long projectId,
            UUID entryId,
            char[] masterPassword
    ) throws IOException {

        // Retrieve the requested credential.
        Entry entry = getCredentialEntry(
                projectId,
                entryId,
                masterPassword
        );

        // Return only the credential password.
        return new CredentialPasswordResponse(
                entry.getPassword()
        );
    }

    /**
     * Deletes an existing credential belonging to
     * the selected project.
     */
     public synchronized void deleteCredential(
                            Long projectId,
                            UUID entryId,
                            char[] masterPassword
     ) throws IOException {

        // Retrieve the selected project from H2.
        LinkedFolder project = projectLookupService.getProjectById(
                projectId
        );

        // Retrieve the project's credential group reference.
        UUID groupId = project.getCredentialGroupId();

        // Open the vault and persist the deletion.
        vaultStore.saveVault(masterPassword, database -> {

                if (groupId == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Credential not found."
                );
                }

                // Retrieve the project's credential group.
                Group group = credentialGroupService.getGroupById(
                        database,
                        groupId
                );

                // Remove the selected credential.
                credentialEntryService.deleteEntry(
                        group,
                        entryId
                );
        });
     }

    /**
     * Updates an existing credential within the selected project.
     * Preserves the existing password when no replacement is supplied.
     */
    public synchronized void updateCredential(
            Long projectId,
            UUID entryId,
            char[] masterPassword,
            UpdateCredentialRequest request
    ) throws IOException {

        // Retrieve the selected project from H2.
        LinkedFolder project = projectLookupService.getProjectById(
                projectId
        );

        // Retrieve the project's credential group reference.
        UUID groupId = project.getCredentialGroupId();

        // Open the vault and persist the updated credential.
        vaultStore.saveVault(masterPassword, database -> {

            if (groupId == null) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Credential not found."
                );
            }

            // Retrieve the project's credential group.
            Group group = credentialGroupService.getGroupById(
                    database,
                    groupId
            );

            // Update the existing credential.
            credentialEntryService.updateEntry(
                    group,
                    entryId,
                    request.title(),
                    request.username(),
                    request.password(),
                    request.url(),
                    request.notes()
            );
        });
    }
    
}