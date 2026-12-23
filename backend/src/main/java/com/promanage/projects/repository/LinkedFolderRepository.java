package com.promanage.projects.repository;

import com.promanage.projects.entity.LinkedFolder;
import org.springframework.data.jpa.repository.JpaRepository;

/*
Provides database access for Linked project folders
*/

public interface LinkedFolderRepository
        extends JpaRepository<LinkedFolder, Long> {

    boolean existsByFolderPath(String folderPath);
}