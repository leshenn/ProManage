/**
 * Represents a file or directory within a project.
 */
export type ExplorerEntry = {
    name: string
    relativePath: string
    directory: boolean
}