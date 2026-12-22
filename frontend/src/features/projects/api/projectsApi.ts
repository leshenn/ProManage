import type { Project } from '../types/project'
import type { LinkFolderRequest } from '../types/project'

export async function getProjects(
  signal: AbortSignal,
): Promise<Project[]> {
  const response = await fetch('/api/projects', { signal })

  if (!response.ok) {
    throw new Error('Unable to load project folders.')
  }

  return response.json()
}

export async function linkFolder(
    request: LinkFolderRequest,
): Promise<void> {
    const response = await fetch('/api/projects/folders', {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
        },
        body: JSON.stringify(request),
    })

    if (!response.ok) {
        throw new Error(
            'Could not link the folder! Check the path and try again.'
        )
    }
}