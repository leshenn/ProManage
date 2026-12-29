import type { Project } from '../types/project'
import ProjectCard from './ProjectCard'

type ProjectListProps = {
    projects: Project[]
    onOpenProject: (project: Project) => void
}

/**
 * Displays all saved projects.
 */
export default function ProjectList({
    projects,
    onOpenProject
}: ProjectListProps) {

    if (projects.length === 0) {
        return (
            <section className="home-empty">
                <h2>No projects linked yet</h2>
                <p>Use <strong>Link a folder</strong> to add one project, or open <strong>Project Sources</strong> to scan a directory.</p>
            </section>
        )
    }

    return (
        <div className="home-grid">
            {projects.map(project => (
                <ProjectCard
                    key={project.id}
                    project={project}
                    onOpenProject={onOpenProject}
                />
            ))}
        </div>
    )
}
