import { useEffect, useState } from 'react'
import ProjectList from './features/projects/components/ProjectList'
import { projects } from './features/projects/data/projects'

import './App.css'

function App() {
  // Test Connection
  // const [message, setMessage] = useState('Connecting to backend...')

  // useEffect(() => {
  //   fetch('/api/test')
  //     .then(response => {
  //       if (!response.ok) {
  //         throw new Error('Backend request failed!')
  //       }

  //       return response.text()
  //     })
  //     .then(data => setMessage(data))
  //     .catch(error => {
  //       console.error(error)
  //       setMessage('Failed to connect to the backend!')
  //     })
  // }, [])

  

  return (
    <main>
      <h1>My Projects</h1>
      <ProjectList projects = {projects} />
    </main>
  )
}

export default App
