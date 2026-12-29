import type { Project } from '../types/project'
import { getVsCodeUrl } from '../utils/vscode'

type ProjectCardProps = {
    project: Project
    onOpenProject: (project: Project) => void
}

/**
 * Displays an individual project and allows the user
 * to explore its contents or open it in VS Code.
 */
export default function ProjectCard({
    project,
    onOpenProject
}: ProjectCardProps) {

    return (
        <article className="home-card">
            {/* Project name and folder icon open the explorer */}
            <h2>
                <button
                    type="button"
                    className="home-project"
                    onClick={() => onOpenProject(project)}
                >
                    <svg viewBox="0 0 24 24" aria-hidden="true">
                        <path fill="currentColor" d="M1 6a2 2 0 0 1 2-2h6l3 3h9a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2Z"/>
                        <rect x="1" y="9" width="22" height="11" rx="2" fill="var(--folder-front)"/>
                    </svg>
                    <span>{project.name}</span>
                    <span aria-hidden="true">→</span>
                </button>
            </h2>

            {/* Saved folder location */}
            <p className="home-path">{project.folderPath}</p>

            {/* External editor shortcut */}
            <a href={getVsCodeUrl(project.folderPath)}>
                Open in VS Code <span aria-hidden="true">↗</span>
            </a>
        </article>
    )
}
