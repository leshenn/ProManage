import { useState } from 'react'
import ProjectsPage from './features/projects/pages/ProjectsPage'
import ProjectSourcesPage from './features/projects/pages/ProjectSourcesPage'
import ProjectExplorerPage from './features/explorer/pages/ProjectExplorerPage'
import type { Project } from './features/projects/types/project'

import './App.css'

type Page = 'projects' | 'sources' | 'explorer'

export default function App() {

    // Remember the current page and selected project.
    const [currentPage, setCurrentPage] = useState<Page>('projects')
    const [selectedProject, setSelectedProject] = useState<Project | null>(null)

    // Open the explorer for the selected project.
    function handleOpenProject(project: Project) {
        setSelectedProject(project)
        setCurrentPage('explorer')
    }

    // Return to the projects page.
    function handleBackToProjects() {
        setSelectedProject(null)
        setCurrentPage('projects')
    }

    return (
        <>
            <nav>
                <button
                    type="button"
                    onClick={handleBackToProjects}
                >
                    My Projects
                </button>

                <button
                    type="button"
                    onClick={() => setCurrentPage('sources')}
                >
                    Project Sources
                </button>
            </nav>

            {/* Projects page */}
            {currentPage === 'projects' && (
                <ProjectsPage onOpenProject={handleOpenProject} />
            )}

            {/* Project sources page */}
            {currentPage === 'sources' && (
                <ProjectSourcesPage />
            )}

            {/* Project explorer page */}
            {currentPage === 'explorer' && selectedProject && (
                <ProjectExplorerPage
                    project={selectedProject}
                    onBack={handleBackToProjects}
                />
            )}
        </>
    )
}