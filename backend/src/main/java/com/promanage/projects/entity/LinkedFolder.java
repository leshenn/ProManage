package com.promanage.projects.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

/*
Represents the project folder added by the user either individually or through a project source
*/

@Entity
@Table(name = "linked_folders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LinkedFolder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true, length = 2048)
    private String folderPath;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_id")
    private ProjectSource source;

    /**
     * Identifies the project's group within the KeePass vault.
     * Remains null until a credential group is created.
     */
    @Column(name = "credential_group_id", unique = true)
    private UUID credentialGroupId;

    public LinkedFolder(String name, String folderPath) {
        this.name = name;
        this.folderPath = folderPath;
    }

    public LinkedFolder(String name, String folderPath, ProjectSource source) {
        this.name = name;
        this.folderPath = folderPath;
        this.source = source;
    }

    public void assignCredentialGroup(UUID credentialGroupId) {
        this.credentialGroupId = credentialGroupId;
    }
}