import { useCallback, useEffect, useState } from 'react'
import { api } from './api'

/** Loads a list and lets a page load it again. An older answer never replaces a newer one. */
export function useList<T>(path: string) {
  const [items, setItems] = useState<T[]>()
  const [error, setError] = useState('')
  const [version, setVersion] = useState(0)

  useEffect(() => {
    let current = true
    api<T[]>('GET', path).then(
      (loaded) => { if (current) { setItems(loaded); setError('') } },
      (e: Error) => { if (current) setError(e.message) },
    )
    return () => { current = false }
  }, [path, version])

  return { items, error, reload: useCallback(() => setVersion((v) => v + 1), []) }
}
