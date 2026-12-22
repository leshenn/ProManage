import type { Project } from '../types'
import { getVsCodeUrl } from '../vscode'

type ProjectCardProps = {
  project: Project
}

export default function ProjectCard({ project }: ProjectCardProps) {
  return (
    <article>
      <h2>📁 {project.name}</h2>
      <p>{project.folderPath}</p>

      <a href={getVsCodeUrl(project.folderPath)}>
        Open in VS Code
      </a>
    </article>
  )
}