import type { Project } from '../types/project'
import ProjectCard from './ProjectCard'

type ProjectListProps = {
  projects: Project[]
}

export default function ProjectList({ projects }: ProjectListProps) {
  if (projects.length === 0) {
    return <p>No projects linked yet.</p>
  }

  return (
    <div>
      {projects.map(project => (
        <ProjectCard key={project.id} project={project} />
      ))}
    </div>
  )
}