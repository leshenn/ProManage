package com.promanage.credentials.service;

import org.springframework.stereotype.Service;

import com.promanage.credentials.storage.KeePassVaultStore;
import com.promanage.projects.repository.LinkedFolderRepository;
import com.promanage.projects.service.ProjectLookupService;

import java.io.IOException;
import java.util.UUID;

import org.linguafranca.pwdb.Group;
import org.linguafranca.pwdb.kdbx.jackson.KdbxDatabase;

import com.promanage.projects.entity.LinkedFolder;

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

    public CredentialService(
            LinkedFolderRepository linkedFolderRepository,
            CredentialGroupService credentialGroupService,
            KeePassVaultStore vaultStore,
            ProjectLookupService projectLookupService
    ) {
        this.linkedFolderRepository = linkedFolderRepository;
        this.credentialGroupService = credentialGroupService;
        this.vaultStore = vaultStore;
        this.projectLookupService = projectLookupService;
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
}