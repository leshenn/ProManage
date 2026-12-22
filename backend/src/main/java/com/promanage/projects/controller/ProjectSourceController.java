package com.promanage.projects.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.promanage.projects.dto.AddProjectSourceRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/project-sources")
public class ProjectSourceController {

    @PostMapping
    public AddProjectSourceRequest addSource(@Valid @RequestBody AddProjectSourceRequest request) {
        return request;
    }
}
