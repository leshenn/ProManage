package com.promanage.projects.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/*
Represents a registered directory containing project folders
*/
@Entity
@Table(name = "project_sources")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProjectSource {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 2048)
    private String directoryPath;

    public ProjectSource(String directoryPath) {
        this.directoryPath = directoryPath;
    }
}
