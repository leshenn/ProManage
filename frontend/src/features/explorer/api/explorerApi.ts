import type { ExplorerEntry } from '../types/explorerEntry'

/**
 * Retrieves the files and directories within a saved project.
 */
export async function getDirectoryContents(
    projectId: number,
    relativePath: string,
    signal?: AbortSignal,
): Promise<ExplorerEntry[]> {

    const params = new URLSearchParams()

    if (relativePath) {
        params.set('path', relativePath)
    }

    const query = params.toString()
    const url = `/api/projects/${projectId}/folders`

    const response = await fetch(
        query ? `${url}?${query}` : url,
        {
            method: 'GET',
            signal,
        }
    )

    if (!response.ok) {
        throw new Error('Failed to retrieve directory contents.')
    }

    return response.json()
}