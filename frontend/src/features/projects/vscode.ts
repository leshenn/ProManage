export function getVsCodeUrl(folderPath: string): string {
  const normalizedPath = folderPath.replaceAll('\\', '/')

  const encodedPath = normalizedPath
    .split('/')
    .map((segment, index) => {
      if (index === 0 && /^[a-zA-Z]:$/.test(segment)) {
        return segment
      }

      return encodeURIComponent(segment)
    })
    .join('/')

  return `vscode://file/${encodedPath}`
}