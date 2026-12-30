package com.promanage.credentials.service;

import java.util.UUID;

import org.linguafranca.pwdb.Group;
import org.linguafranca.pwdb.kdbx.jackson.KdbxDatabase;
import org.springframework.stereotype.Service;

/**
 * Manages project-specific groups within
 * the KeePass credential vault.
 */
@Service
public class CredentialGroupService {

    /**
     * Creates a project group within the root of the vault.
     */
    public Group createGroup(
            KdbxDatabase database,
            String projectName
    ) {
        if (projectName == null || projectName.isBlank()) {
            throw new IllegalArgumentException(
                    "A project name is required."
            );
        }

        // Retrieve the root group of the vault.
        Group rootGroup = database.getRootGroup();

        // Create and attach the new project group.
        Group projectGroup = rootGroup.addGroup(projectName);

        return projectGroup;
    }

    /**
     * Retrieves an existing KeePass group using its UUID.
     */
    public Group getGroupById(
            KdbxDatabase database,
            UUID groupId
    ) {
        if (groupId == null) {
            throw new IllegalArgumentException(
                    "A credential group ID is required."
            );
        }

        Group group = database.findGroup(groupId);

        if (group == null) {
            throw new IllegalStateException(
                    "The credential group could not be found."
            );
        }

        return group;
    }
}