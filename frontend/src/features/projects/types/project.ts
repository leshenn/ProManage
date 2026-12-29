/**
 * Represents a project saved in the database.
 */
export type Project = {
    id: number
    name: string
    folderPath: string
}

/**
 * Represents a folder discovered when scanning a project source.
 */
export type ScannedFolder = {
    id: string
    name: string
    folderPath: string
}

/**
 * Contains the information required to manually link a folder.
 */
export type LinkFolderRequest = {
    folderPath: string
    name: string
}