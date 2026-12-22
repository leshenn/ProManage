package com.promanage.projects.repository;

import com.promanage.projects.entity.LinkedFolder;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LinkedFolderRepository
        extends JpaRepository<LinkedFolder, Long> {

    boolean existsByFolderPath(String folderPath);
}