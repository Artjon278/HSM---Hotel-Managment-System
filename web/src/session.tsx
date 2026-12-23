import { createContext, useCallback, useContext, useEffect, useState, type ReactNode } from 'react'
import { api, ApiError, type Me, type SignupOptions } from './api'
import { Message } from './ui'

interface Session {
  options: SignupOptions
  /** null when nobody is signed in. */
  me: Me | null
  refresh: () => Promise<void>
  signOut: () => Promise<void>
}

const SessionContext = createContext<Session | null>(null)

export function useSession(): Session {
  const session = useContext(SessionContext)
  if (!session) throw new Error('useSession needs a SessionProvider')
  return session
}

async function loadMe(): Promise<Me | null> {
  try {
    return await api<Me>('GET', '/me')
  } catch (e) {
    if (e instanceof ApiError && e.status === 401) return null
    throw e
  }
}

export function SessionProvider({ children }: { children: ReactNode }) {
  const [options, setOptions] = useState<SignupOptions>()
  const [me, setMe] = useState<Me | null>(null)
  const [error, setError] = useState('')

  const start = useCallback(async () => {
    setError('')
    try {
      const [loadedOptions, loadedMe] = await Promise.all([api<SignupOptions>('GET', '/signup-options'), loadMe()])
      document.title = loadedOptions.productName
      setMe(loadedMe)
      setOptions(loadedOptions)
    } catch (e) {
      setError((e as Error).message)
    }
  }, [])

  useEffect(() => { void start() }, [start])

  const refresh = useCallback(async () => setMe(await loadMe()), [])
  const signOut = useCallback(async () => {
    await api('POST', '/session/end')
    setMe(null)
  }, [])

  if (error) {
    return (
      <main className="center">
        <Message>{error}</Message>
        <button className="button" onClick={() => void start()}>Provo përsëri</button>
      </main>
    )
  }
  if (!options) return null
  return <SessionContext value={{ options, me, refresh, signOut }}>{children}</SessionContext>
}
