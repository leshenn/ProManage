import type { AddProjectSourceRequest } from "../types/projectSource";

export async function addProjectSource(
    request: AddProjectSourceRequest,
): Promise<AddProjectSourceRequest> {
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