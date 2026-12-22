import { useEffect, useState } from 'react'
import { getProjects } from '../api/projectsApi'
import ProjectList from '../components/ProjectList'
import LinkFolderForm from '../components/LinkFolderForm'
import type { Project } from '../types/project'

export default function ProjectsPage() {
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
            'Could not load folders. Check that the backend is running and the configured directory exists.',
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
    <main>
      <h1>My projects</h1>

      <LinkFolderForm onLinked={handleFolderLinked} />

      {loading && <p role="status">Loading folders…</p>}
      {error && <p role="alert">{error}</p>}

      {!loading && !error && (
        <ProjectList projects={projects} />
      )}
    </main>
  )
}