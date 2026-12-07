import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter } from 'react-router'
import './index.css'
import App from './App.tsx'
import SessaoAtiva from './components/sessaoAtiva'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <BrowserRouter>
      <SessaoAtiva>
        <App />
      </SessaoAtiva>
    </BrowserRouter>
  </StrictMode>,
)
