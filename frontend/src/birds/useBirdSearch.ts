import { useEffect, useState } from 'react'
import type { Bird } from '../api/birdsApi'

type BirdSearch<T extends Bird> = {
  birds: T[]
  isLoading: boolean
  error: unknown
  reload: () => void
}

export function useBirdSearch<T extends Bird>(
  searchBirds: (search?: string) => Promise<T[]>,
  search: string,
  enabled = true,
): BirdSearch<T> {
  const [birds, setBirds] = useState<T[]>([])
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState<unknown>(null)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    if (!enabled) {
      setIsLoading(false)
      return
    }

    let active = true
    setIsLoading(true)
    setError(null)
    const timeoutId = window.setTimeout(() => {
      searchBirds(search.trim() || undefined)
        .then((result) => {
          if (active) setBirds(result)
        })
        .catch((requestError: unknown) => {
          if (active) setError(requestError)
        })
        .finally(() => {
          if (active) setIsLoading(false)
        })
    }, 300)

    return () => {
      active = false
      window.clearTimeout(timeoutId)
    }
  }, [enabled, reloadKey, search, searchBirds])

  return {
    birds,
    isLoading,
    error,
    reload: () => setReloadKey((key) => key + 1),
  }
}
