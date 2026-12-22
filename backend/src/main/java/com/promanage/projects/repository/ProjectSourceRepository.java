package com.promanage.projects.repository;

import com.promanage.projects.entity.ProjectSource;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectSourceRepository 
        extends JpaRepository<ProjectSource, Long> {

    boolean existsByDirectoryPath(String directoryPath);
}
