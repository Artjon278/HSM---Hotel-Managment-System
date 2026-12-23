import { useCallback, useEffect, useState } from 'react'
import { Link, Navigate, NavLink, Route, Routes, useLocation, useNavigate, useParams } from 'react-router'
import { api, ApiError, type Panel } from '../api'
import { menuFor, ROLES } from '../menu'
import { useSession } from '../session'
import { Message } from '../ui'
import { Catalogue } from './Catalogue'
import { Clients } from './Clients'
import { People } from './People'
import { Settings } from './Settings'
import { Today } from './Today'

export function PanelLayout() {
  const { businessId } = useParams()
  // The key drops everything of one business before showing another.
  return <BusinessPanel key={businessId} businessId={businessId!} />
}

function BusinessPanel({ businessId }: { businessId: string }) {
  const { me, options, refresh, signOut } = useSession()
  const navigate = useNavigate()
  const { pathname } = useLocation()
  const [panel, setPanel] = useState<Panel>()
  const [error, setError] = useState('')
  const [menuOpen, setMenuOpen] = useState(false)

  const reload = useCallback(async () => {
    try {
      setPanel(await api<Panel>('GET', `/businesses/${businessId}`))
      setError('')
    } catch (e) {
      if (e instanceof ApiError && e.status === 401) await refresh()
      else setError((e as Error).message)
    }
  }, [businessId, refresh])

  // Reading it again on every page keeps the menu and the first steps up to date.
  useEffect(() => { void reload(); setMenuOpen(false) }, [reload, pathname])

  if (!me) return <Navigate to="/hyr" replace />
  if (error && !panel) {
    return (
      <main className="center">
        <Message>{error}</Message>
        <Link className="button" to="/">Kthehu në fillim</Link>
      </main>
    )
  }
  if (!panel) return null

  const base = `/b/${businessId}`
  const menu = menuFor(panel)
  const shown = (path: string) => menu.some((item) => item.path === path)
  const trialDays = Math.ceil((Date.parse(panel.trialEndsAt) - Date.now()) / 86_400_000)

  return (
    <div className="panel">
      <aside className={menuOpen ? 'open' : undefined}>
        <div className="aside-top">
          <span className="brand">{options.productName}</span>
          <button className="menu-button" aria-expanded={menuOpen} onClick={() => setMenuOpen(!menuOpen)}>Menuja</button>
        </div>
        <div className="aside-body">
          {me.businesses.length > 1 ? (
            <select aria-label="Biznesi" value={businessId} onChange={(e) => navigate(`/b/${e.target.value}`)}>
              {me.businesses.map((business) => <option key={business.id} value={business.id}>{business.name}</option>)}
            </select>
          ) : <p className="business-name">{panel.name}</p>}
          <nav aria-label="Menuja">
            {menu.map((item) => (
              <NavLink key={item.path} to={item.path ? `${base}/${item.path}` : base} end>
                {item.label}{!item.built && <small>së shpejti</small>}
              </NavLink>
            ))}
          </nav>
          <div className="account">
            <p>{me.name}<small>{ROLES[panel.role]}</small></p>
            <Link to="/regjistrohu">Shto një biznes</Link>
            <button onClick={() => void signOut()}>Dil</button>
          </div>
        </div>
      </aside>
      <main>
        {trialDays > 0 && <p className="trial">Prova falas: edhe {trialDays} ditë</p>}
        <Routes>
          <Route index element={<Today panel={panel} base={base} />} />
          {shown('klientet') && <Route path="klientet" element={<Clients base={`/businesses/${businessId}`} />} />}
          <Route path="katalogu" element={<Catalogue panel={panel} />} />
          {shown('njerezit') && <Route path="njerezit" element={<People base={`/businesses/${businessId}`} />} />}
          {shown('cilesimet') && (
            <Route path="cilesimet" element={<Settings panel={panel} onSaved={async () => { await Promise.all([reload(), refresh()]) }} />} />
          )}
          {menu.filter((item) => !item.built).map((item) => (
            <Route key={item.path} path={item.path} element={<Later title={item.label} />} />
          ))}
          <Route path="*" element={<Navigate to={base} replace />} />
        </Routes>
      </main>
    </div>
  )
}

function Later({ title }: { title: string }) {
  return (
    <>
      <h1>{title}</h1>
      <p className="empty">Kjo pjesë po ndërtohet dhe do të hapet këtu.</p>
    </>
  )
}
