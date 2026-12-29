import type { ScannedFolder } from "../types/project";
import type { AddProjectSourceRequest, AddProjectsRequest, ProjectSource } from "../types/projectSource";


export async function addProjectSource(
    request: AddProjectSourceRequest,
): Promise<ProjectSource> {
    const response = await fetch('/api/project-sources', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
        },
        body: JSON.stringify(request),
    })

    if(!response.ok) {
        throw new Error('Failed to submit directory path.')
    }

    return response.json()
}

export async function getProjectSources(
    signal?: AbortSignal,
): Promise<ProjectSource[]> {
    const response = await fetch('/api/project-sources', {
        method: 'GET',
        signal,
    })

    if(!response.ok) {
        throw new Error('Failed to retrieve project source.')
    }

    return response.json()
}

export async function scanProjectSource(
    sourceId: number,
    signal?: AbortSignal,
): Promise<ScannedFolder[]> {
    const response = await fetch(`/api/project-sources/${sourceId}/folders`, {
        method: 'GET',
        signal,
    })

    if(!response.ok) {
        throw new Error('Failed to retrieve project folders.')
    }

    return response.json()
}

export async function addProjects(
    sourceId: number,
    request: AddProjectsRequest,
): Promise<void> {
    const response = await fetch(
        `/api/project-sources/${sourceId}/projects`,
        {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
            },
            body: JSON.stringify(request),
        }
    )

    if (!response.ok) {
        throw new Error('Failed to add selected projects.')
    }
}