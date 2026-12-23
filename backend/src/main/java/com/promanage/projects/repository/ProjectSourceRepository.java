package com.promanage.projects.repository;

import com.promanage.projects.entity.ProjectSource;
import org.springframework.data.jpa.repository.JpaRepository;

/*
Provides database access for project source records
*/
public interface ProjectSourceRepository 
        extends JpaRepository<ProjectSource, Long> {

    boolean existsByDirectoryPath(String directoryPath);
}
