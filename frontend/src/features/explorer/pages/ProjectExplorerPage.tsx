import { getVsCodeUrl } from '../../projects/utils/vscode'
import './explorer.css'
import { useEffect, useState } from 'react'
import { getDirectoryContents } from '../api/explorerApi'
import type { ExplorerEntry } from '../types/explorerEntry'
import type { Project } from '../../projects/types/project'

/**
 * Receives the selected project and a function
 * for returning to the projects page.
 */
type ProjectExplorerPageProps = {
    project: Project
    onBack: () => void
}

/**
 * Allows users to navigate the files and directories
 * within a saved project.
 */
export default function ProjectExplorerPage(
    props: ProjectExplorerPageProps
) {

    // State
    const [currentPath, setCurrentPath] = useState('')
    const [entries, setEntries] = useState<ExplorerEntry[]>([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState<string | null>(null)

    // Retrieve directory contents whenever the project
    // or current directory changes.
    useEffect(() => {
        const controller = new AbortController()

        async function loadContents() {
            setLoading(true)
            setError(null)

            try {
                const data = await getDirectoryContents(
                    props.project.id,
                    currentPath,
                    controller.signal
                )

                if (!controller.signal.aborted) {
                    setEntries(data)
                }

            } catch (error) {
                if (!controller.signal.aborted) {
                    setError(
                        error instanceof Error
                            ? error.message
                            : 'Unable to load directory contents.'
                    )
                }
            } finally {
                if (!controller.signal.aborted) {
                    setLoading(false)
                }
            }
        }

        void loadContents()

        return () => controller.abort()

    }, [props.project.id, currentPath])

    // Navigate into a selected directory.
    function handleOpenDirectory(entry: ExplorerEntry) {
        if (!entry.directory) {
            return
        }

        setCurrentPath(entry.relativePath)
    }

    // Navigate one directory backwards.
    function handleParentDirectory() {
        const pathSegments = currentPath.split('/')

        pathSegments.pop()

        setCurrentPath(pathSegments.join('/'))
    }

    // Return to the root directory of the project.
    function handleReturnToRoot() {
        setCurrentPath('')
    }

    const folders = entries.filter(entry => entry.directory).length
    const files = entries.length - folders
    const segments = currentPath.split('/').filter(Boolean)

    return (
        <main className="explorer">
            <button type="button" className="ex-back" onClick={props.onBack}>
                ← Back to Projects
            </button>
            <header className="ex-header">
                <div>
                    <h1>{props.project.name}</h1>
                    <p>{props.project.folderPath}</p>
                </div>
                <a href={getVsCodeUrl(props.project.folderPath)}>Open in VS Code ↗</a>
            </header>

            <section className="ex-panel" aria-label="Project explorer" aria-busy={loading}>
                <div className="ex-toolbar">
                    <button type="button" className="ex-up" title="Parent directory"
                        aria-label="Parent directory" disabled={!currentPath}
                        onClick={handleParentDirectory}>↑</button>
                    <div className="ex-path" role="navigation" aria-label="Current directory">
                        <button type="button" onClick={handleReturnToRoot}
                            aria-current={!currentPath ? 'page' : undefined}>
                            {props.project.name}
                        </button>
                        {segments.map((segment, index) => {
                            const path = segments.slice(0, index + 1).join('/')
                            return (
                                <span key={path}>
                                    <span aria-hidden="true">/</span>
                                    <button type="button" onClick={() => setCurrentPath(path)}
                                        aria-current={path === currentPath ? 'page' : undefined}>
                                        {segment}
                                    </button>
                                </span>
                            )
                        })}
                    </div>
                </div>
                {loading && <p role="status">Loading directory…</p>}
                {error && <p role="alert">{error}</p>}
                {!loading && !error && (entries.length === 0
                    ? <p className="ex-empty">This directory is empty.</p>
                    : <>
                        <div className="ex-columns" aria-hidden="true">
                            <span>Name</span><span>Type</span>
                        </div>
                        <ul aria-label="Directory contents">
                            {entries.map(entry => (
                                <li key={entry.relativePath}>
                                    {entry.directory ? (
                                        <button className="ex-row" type="button"
                                            onClick={() => handleOpenDirectory(entry)}>
                                            <svg viewBox="0 0 24 24" aria-hidden="true">
                                                <path fill="#3970cd" d="M1 6a2 2 0 0 1 2-2h6l3 3h9a2 2 0 0 1 2 2v9a2 2 0 0 1-2 2H3a2 2 0 0 1-2-2Z"/>
                                                <rect x="1" y="9" width="22" height="11" rx="2" fill="#699df5"/>
                                            </svg>
                                            <span>{entry.name}</span>
                                            <small>Folder</small>
                                            <span aria-hidden="true">›</span>
                                        </button>
                                    ) : (
                                        <div className="ex-row">
                                            <svg viewBox="0 0 24 24" aria-hidden="true" fill="none"
                                                stroke="currentColor" strokeWidth="1.6" strokeLinejoin="round">
                                                <path d="M5 2h9l5 5v15H5z M14 2v6h5 M8 12h8 M8 16h6"/>
                                            </svg>
                                            <span>{entry.name}</span>
                                            <small>File</small>
                                        </div>
                                    )}
                                </li>
                            ))}
                        </ul>
                        <footer>
                            {folders} {folders === 1 ? 'folder' : 'folders'} · {files} {files === 1 ? 'file' : 'files'}
                        </footer>
                    </>
                )}
            </section>
        </main>
    )
}
