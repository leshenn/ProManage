import { useEffect, useState } from 'react'
import AddSourceForm from '../components/AddSourceForm'
import ProjectSourceList from '../components/ProjectSourceList'
import { getProjectSources } from '../api/projectSourcesApi'
import type { ProjectSource } from '../types/projectSource'

export default function ProjectSourcesPage() {

    const [sources, setSources] = useState<ProjectSource[]>([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState<string | null>(null)

    useEffect(() => {
        const controller = new AbortController()

        async function loadSources() {
            try {
                const data = await getProjectSources(controller.signal)

                if (!controller.signal.aborted) {
                    setSources(data)
                }
            } catch {
                if (!controller.signal.aborted) {
                    setError('Unable to load project sources.')
                }
            } finally {
                if (!controller.signal.aborted) {
                    setLoading(false)
                }
            }
        }

        void loadSources()

        return () => controller.abort()
    }, [])

    function handleSourceAdded(source: ProjectSource) {
        setSources(current => [...current, source])
    }

    return (
        <main>
            <h1>Project Sources</h1>

            <p>Add a directory containing your projects.</p>

            {loading && <p>Loading directories...</p>}

            {error && <p role="alert">{error}</p>}

            {!loading && !error && (
                <>
                    <AddSourceForm onSourceAdded={handleSourceAdded} />

                    <ProjectSourceList sources={sources} />
                </>
            )}

        </main>
    )
}