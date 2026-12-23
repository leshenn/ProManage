import { useState } from "react";
import type { FormEvent } from "react";
import { addProjectSource } from "../api/projectSourcesApi";
import type { ProjectSource } from '../types/projectSource'

type AddSourceFormProps = {
  onSourceAdded: (source: ProjectSource) => void
}

export default function AddSourceForm({
    onSourceAdded,
}: AddSourceFormProps) {
    const [directoryPath, setDirectoryPath] = useState('')
    const [loading, setLoading] = useState(false)
    const [error, setError] = useState<string | null>(null)
    const [receivedPath, setReceivedPath] = useState<string | null>(null)

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault()

        if (loading) return
        
        setError(null)
        setReceivedPath(null)

        if(!directoryPath.trim()) {
            setError('Please enter a directory path.')
            return
        }

        setLoading(true)

        try {
            const response = await addProjectSource({
                directoryPath: directoryPath.trim(),
            })

            onSourceAdded(response)

            setReceivedPath(response.directoryPath)
            setDirectoryPath('')

            } catch (error) {
            setError(
                error instanceof Error
                ? error.message
                : 'Something went Wrong.'
            )
        } finally {
            setLoading(false)
        }
    }

    return (
        <section>
            <form onSubmit={handleSubmit}>
                <div>
                    <label htmlFor="directoryPath">
                        Directory Path
                    </label>

                    <input id="directoryPath"
                           type="text"
                           placeholder="C:\Projects"
                           value={directoryPath}
                           onChange={event => setDirectoryPath(event.target.value)}
                           disabled={loading}
                           maxLength={2048}
                           required
                    />
                </div>

                <button type="submit" disabled={loading}>
                    {loading ? "Submitting..." : 'Add Directory'}
                </button>
            </form>

            {error && <p role="alert">{error}</p>}

            {receivedPath && (
                <p role="status">
                    Directory received: {receivedPath}
                </p>
            )}
        </section>
    )
}