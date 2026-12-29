import './homepage.css'
import { useEffect, useState } from 'react'
import { getProjects } from '../api/projectsApi'
import ProjectList from '../components/ProjectList'
import LinkFolderForm from '../components/LinkFolderForm'
import type { Project } from '../types/project'

type ProjectsPageProps = {
    onOpenProject: (project: Project) => void
}

export default function ProjectsPage(props: ProjectsPageProps) {
  const [showForm, setShowForm] = useState(false)
  const [projects, setProjects] = useState<Project[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [refreshKey, setRefreshKey] = useState(0)

  useEffect(() => {
    const controller = new AbortController()

    async function loadProjects() {
      setLoading(true)
      setError(null)

      try {
        const data = await getProjects(controller.signal)

        if (!controller.signal.aborted) {
          setProjects(data)
        }
      } catch {
        if (!controller.signal.aborted) {
          setError(
            'Could not load projects. Check that the backend is running.',
          )
        }
      } finally {
        if (!controller.signal.aborted) {
          setLoading(false)
        }
      }
    }

    void loadProjects()

    return () => controller.abort()
  }, [refreshKey])

  function handleFolderLinked() {
    setRefreshKey(current => current + 1)
  }

  return (
    <main className="home">
      {/* 1. Title, project count and folder form toggle */}
      <header className="home-header">
        <h1>
          My projects
          {!loading && !error && <span className="home-count">{projects.length}</span>}
        </h1>
        <button
          type="button"
          aria-expanded={showForm}
          aria-controls="home-link-form"
          onClick={() => setShowForm(open => !open)}
        >
          {showForm ? 'Close form' : '+ Link a folder'}
        </button>
      </header>

      {/* 2. Edit the fields and instructions in LinkFolderForm.tsx */}
      <section id="home-link-form" hidden={!showForm}>
        <LinkFolderForm onLinked={handleFolderLinked} />
      </section>

      {/* 3. Loading and error messages */}
      {loading && <p role="status">Loading projects…</p>}
      {error && <p role="alert">{error}</p>}

      {/* 4. Project grid and empty state */}
      {!loading && !error && (
        <ProjectList projects={projects} onOpenProject={props.onOpenProject} />
      )}
    </main>
  )
}
