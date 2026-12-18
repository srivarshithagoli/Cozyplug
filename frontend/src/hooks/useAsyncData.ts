import { useCallback, useEffect, useState } from 'react'
import { errorMessage } from '../utils/errors.ts'

export interface AsyncDataState<T> {
  data: T | null
  loading: boolean
  error: string | null
  reload: () => void
}

export function useAsyncData<T>(loader: () => Promise<T>): AsyncDataState<T> {
  const [state, setState] = useState<{ data: T | null; loading: boolean; error: string | null }>({
    data: null,
    loading: true,
    error: null,
  })
  const [reloadToken, setReloadToken] = useState(0)

  useEffect(() => {
    let cancelled = false

    loader()
      .then((data) => {
        if (!cancelled) setState({ data, loading: false, error: null })
      })
      .catch((error: unknown) => {
        if (!cancelled) setState({ data: null, loading: false, error: errorMessage(error) })
      })

    return () => {
      cancelled = true
    }
  }, [loader, reloadToken])

  const reload = useCallback(() => {
    setState((previous) => ({ data: previous.data, loading: true, error: null }))
    setReloadToken((token) => token + 1)
  }, [])

  return { ...state, reload }
}
