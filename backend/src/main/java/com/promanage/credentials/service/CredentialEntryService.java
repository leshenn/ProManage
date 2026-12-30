package com.promanage.credentials.service;

import org.linguafranca.pwdb.Entry;
import org.linguafranca.pwdb.Group;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.UUID;
import java.util.Comparator;

/**
 * Manages individual credential entries within
 * KeePass project groups.
 */
@Service
public class CredentialEntryService {

    /**
     * Creates a credential entry within the specified
     * KeePass project group.
     */
    public Entry createEntry(
            Group group,
            String title,
            String username,
            char[] password,
            String url,
            String notes
    ) {
        // Validate the credential information.
        validateEntry(group, title);
        validatePassword(password);

        // Create a new KeePass entry.
        Entry entry = group.getDatabase().newEntry();

        // Populate the credential fields.
        populateEntry(entry, title, username, password, url, notes);

        // Associate the entry with the project group.
        group.addEntry(entry);

        return entry;
    }

    /**
     * Updates an existing credential entry within
     * the specified KeePass project group.
     */
    public Entry updateEntry(
            Group group,
            UUID entryId,
            String title,
            String username,
            char[] password,
            String url,
            String notes
    ) {
        // Validate the updated credential information.
        validateEntry(group, title);
        
        if (password != null) {
            validatePassword(password);
        }

        // Retrieve the existing credential.
        Entry entry = getEntryById(group, entryId);

        // Update the credential fields.
        populateEntry(entry, title, username, password, url, notes);

        return entry;
    }

    /**
     * Removes a credential entry from the specified
     * KeePass project group.
     */
    public void deleteEntry(Group group, UUID entryId) {

        // Retrieve the credential belonging to this group.
        Entry entry = getEntryById(group, entryId);

        // Remove the credential from the group.
        group.removeEntry(entry);
    }

    /**
     * Retrieves all credentials belonging to the supplied
     * project group, sorted alphabetically by title.
     */
    public List<Entry> getEntries(Group group) {

        validateGroup(group);

        return group.getEntries()
                .stream()
                .sorted(Comparator.comparing(
                        Entry::getTitle,
                        String.CASE_INSENSITIVE_ORDER
                ))
                .toList();
    }

    /**
     * Validates the information shared by credential
     * creation and update operations.
     */
    private void validateEntry(
            Group group,
            String title
    ) {
        validateGroup(group);

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "A credential title is required."
            );
        }
    }

    /**
     * Ensures a credential group has been supplied.
     */
    private void validateGroup(Group group) {
        if (group == null) {
            throw new IllegalArgumentException(
                    "A credential group is required."
            );
        }
    }

    /**
     * Retrieves a specific credential entry belonging
     * to the supplied project group.
     */
    public Entry getEntryById(Group group, UUID entryId) {

        // Validate the supplied project group.
        validateGroup(group);

        // Ensure an entry ID has been provided.
        if (entryId == null) {
            throw new IllegalArgumentException(
                    "A credential entry ID is required."
            );
        }

        // Search for the requested entry within the group.
        return group.getEntries()
                .stream()
                .filter(entry -> entryId.equals(entry.getUuid()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Credential entry not found."
                ));
    }


    /**
     * Populates the standard fields of a KeePass credential entry.
     * Preserves the existing password when no replacement is supplied.
     */
    private void populateEntry(
            Entry entry,
            String title,
            String username,
            char[] password,
            String url,
            String notes
    ) {
        entry.setTitle(title.trim());
        entry.setUsername(username == null ? "" : username);

        // Only replace the password when one is supplied.
        if (password != null) {
            entry.setPassword(new String(password));
        }

        entry.setUrl(url == null ? "" : url);
        entry.setNotes(notes == null ? "" : notes);
    }

    /**
     * Ensures a supplied credential password is not empty.
     */
    private void validatePassword(char[] password) {

        if (password == null || password.length == 0) {
            throw new IllegalArgumentException(
                    "A credential password is required."
            );
        }
    }
}