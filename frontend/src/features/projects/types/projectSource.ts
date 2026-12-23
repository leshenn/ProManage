export type AddProjectSourceRequest = {
    directoryPath: string
}

export type ProjectSource = {
  id: number
  directoryPath: string
}

export type AddProjectsRequest = {
    folderPaths: string[]
}