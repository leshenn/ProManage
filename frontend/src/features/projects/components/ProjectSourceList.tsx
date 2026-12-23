import type { ProjectSource } from "../types/projectSource";
import ProjectSourceCard from './ProjectSourceCard'

type ProjectSourceListProps = {
    sources: ProjectSource[]
}

export default function ProjectSourceList({
    sources,
}: ProjectSourceListProps) {
    
    if(sources.length === 0) {
        return <p>No  Directories registered yet.</p>
    }

    return (
        <section>
            <h2>Registered Directories</h2>

            <ul>
                {sources.map(source => (
                    <li key={source.id}>
                        <ProjectSourceCard source={source} />
                    </li>
                ))}
            </ul>
        </section>
    )
}