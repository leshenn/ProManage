import { useState } from 'react'
import type { FormEvent } from 'react'
import { linkFolder } from '../api/projectsApi'

type LinkFolderFormProps = {
  onLinked: () => void
}

export default function LinkFolderForm({
  onLinked,
}: LinkFolderFormProps) {
  const [folderPath, setFolderPath] = useState('')
  const [name, setName] = useState('')
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [success, setSuccess] = useState(false)

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()

    if (saving) {
      return
    }

    setError(null)
    setSuccess(false)

    const trimmedPath = folderPath.trim()

    if (!trimmedPath) {
      setError('Enter a folder path.')
      return
    }

    setSaving(true)

    try {
      await linkFolder({
        folderPath: trimmedPath,
        name: name.trim(),
      })

      setFolderPath('')
      setName('')
      setSuccess(true)
      onLinked()
    } catch (error) {
      setError(
        error instanceof Error
          ? error.message
          : 'Could not link the folder.',
      )
    } finally {
      setSaving(false)
    }
  }

  return (
    <section aria-labelledby="link-folder-heading">
      <h2 id="link-folder-heading">Link a project folder</h2>

      <form onSubmit={handleSubmit}>
        <fieldset disabled={saving}>
          <div>
            <label htmlFor="folder-path">Folder path</label>
            <input
              id="folder-path"
              type="text"
              value={folderPath}
              onChange={event => setFolderPath(event.target.value)}
              placeholder="D:\ClientWork\Website"
              required
            />
          </div>

          <div>
            <label htmlFor="project-name">
              Project name (optional)
            </label>
            <input
              id="project-name"
              type="text"
              value={name}
              onChange={event => setName(event.target.value)}
              aria-describedby="project-name-help"
            />
            <p id="project-name-help">
              Leave blank to use the folder name.
            </p>
          </div>

          <button type="submit">
            {saving ? 'Linking…' : 'Link folder'}
          </button>
        </fieldset>

        {error && <p role="alert">{error}</p>}
        {success && <p role="status">Folder linked successfully.</p>}
      </form>
    </section>
  )
}