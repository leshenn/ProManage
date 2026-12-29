import type { ProjectSource } from '../types/projectSource'
import { useState } from 'react'
import { scanProjectSource, addProjects } from '../api/projectSourcesApi'
import type { ScannedFolder } from '../types/project'

type ProjectSourceCardProps = {
    source: ProjectSource
}

export default function ProjectSourceCard(props: ProjectSourceCardProps) {

    // State
    const [folders, setFolders] = useState<ScannedFolder[]>([])
    const [selectedFolders, setSelectedFolders] = useState<string[]>([])
    const [loading, setLoading] = useState(false)
    const [error, setError] = useState<string | null>(null)
    const [hasScanned, setHasScanned] = useState(false)
    const [saving, setSaving] = useState(false)
    const [success, setSuccess] = useState<string | null>(null)

    // Scan the selected project source
    async function handleScan() {
        setLoading(true)
        setError(null)
        setFolders([])
        setSuccess(null)
        setSelectedFolders([])
        setHasScanned(false)

        try {
            const data = await scanProjectSource(props.source.id)

            setFolders(data)
            setHasScanned(true)

        } catch (error) {
            setError(
                error instanceof Error
                    ? error.message
                    : 'Unable to scan directory.'
            )
        } finally {
            setLoading(false)
        }
    }

    // Select or deselect an individual folder
    function handleFolderSelection(folderId: string, checked: boolean) {
        if (checked) {
            setSelectedFolders(current => [...current, folderId])
        } else {
            setSelectedFolders(current =>
                current.filter(id => id !== folderId)
            )
        }
    }

    // Select or deselect all folders
    function handleSelectAll(checked: boolean) {
        if (checked) {
            setSelectedFolders(folders.map(folder => folder.id))
        } else {
            setSelectedFolders([])
        }
    }

    // Retrieve the complete objects of the selected projects
    async function handleAddSelectedProjects() {
        if (selectedFolders.length === 0 || saving) {
            return
        }

        setSaving(true)
        setError(null)
        setSuccess(null)

        try {
            const selectedProjects = folders.filter(folder =>
                selectedFolders.includes(folder.id)
            )

            const folderPaths = selectedProjects.map(
                folder => folder.folderPath
            )

            await addProjects(props.source.id, {
                folderPaths
            })

            setSuccess('Selected projects saved successfully.')
            setSelectedFolders([])

        } catch (error) {
            setError(
                error instanceof Error
                    ? error.message
                    : 'Unable to add selected projects.'
            )
        } finally {
            setSaving(false)
        }
    }

    return (
        <article>

            <h3>{props.source.directoryPath}</h3>

            <button
                type="button"
                onClick={handleScan}
                disabled={loading || saving}
            >
                {loading ? 'Scanning...' : hasScanned ? 'Rescan' : 'Scan'}
            </button>

            {/* Error message */}
            {error && (
                <p role="alert">{error}</p>
            )}

            {/* Empty directory message */}
            {hasScanned && !loading && !error && folders.length === 0 && (
                <p>No project folders found.</p>
            )}

            {/* Discovered project folders */}
            {folders.length > 0 && (
                <section>

                    {/* Select all checkbox */}
                    <label>
                        <input
                            type="checkbox"
                            checked={selectedFolders.length === folders.length}
                            onChange={event =>
                                handleSelectAll(event.target.checked)
                            }
                        />

                        Select All
                    </label>

                    {/* Individual folder checkboxes */}
                    <ul>
                        {folders.map(folder => (
                            <li key={folder.id}>
                                <label>
                                    <input
                                        type="checkbox"
                                        disabled={saving}
                                        checked={selectedFolders.includes(folder.id)}
                                        onChange={event =>
                                            handleFolderSelection(
                                                folder.id,
                                                event.target.checked
                                            )
                                        }
                                    />

                                    {folder.name}
                                </label>
                            </li>
                        ))}
                    </ul>

                    {/* Selection count */}
                    <p>
                        {selectedFolders.length} of {folders.length} projects selected
                    </p>

                    {/* Add selected projects */}
                    <button
                        type="button"
                        onClick={handleAddSelectedProjects}
                        disabled={selectedFolders.length === 0}
                    >
                        Add Selected Projects
                    </button>

                </section>
            )}

        </article>
    )
}