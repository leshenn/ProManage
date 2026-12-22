import { useState } from 'react'
import ProjectsPage from './features/projects/pages/projectsPage'
import ProjectSourcesPage from './features/projects/pages/ProjectSourcesPage'

import './App.css'

type Page = 'projects' | 'sources'

export default function App() {
  const [currentPage, setCurrectPage] = useState<Page>('projects')
  
  return (
    <>
      <nav>
        <button onClick={() => setCurrectPage('projects')}>
          My Projects
        </button>

        <button onClick={() => setCurrectPage('sources')}>
          Project Sources
        </button>
      </nav>

      {currentPage === 'projects' && <ProjectsPage />}

      {currentPage === 'sources' && <ProjectSourcesPage />}
    </>
  )
}