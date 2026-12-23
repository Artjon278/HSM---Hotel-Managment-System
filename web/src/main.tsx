import '@fontsource-variable/figtree'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { BrowserRouter, Navigate, Route, Routes } from 'react-router'
import { PanelLayout } from './pages/PanelLayout'
import { SignIn } from './pages/SignIn'
import { Signup } from './pages/Signup'
import { SessionProvider, useSession } from './session'
import './style.css'

function Home() {
  const { me } = useSession()
  if (!me) return <Navigate to="/hyr" replace />
  return <Navigate to={me.businesses.length ? `/b/${me.businesses[0].id}` : '/regjistrohu'} replace />
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <SessionProvider>
      <BrowserRouter>
        <Routes>
          <Route path="/hyr" element={<SignIn />} />
          <Route path="/regjistrohu" element={<Signup />} />
          <Route path="/b/:businessId/*" element={<PanelLayout />} />
          <Route path="*" element={<Home />} />
        </Routes>
      </BrowserRouter>
    </SessionProvider>
  </StrictMode>,
)
