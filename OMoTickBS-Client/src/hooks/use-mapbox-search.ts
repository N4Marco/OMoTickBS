import { useState, useCallback } from 'react'
import { MAPBOX_TOKEN } from '@/constants/env.constants'
import { AxiosError } from 'axios'
import { buildApiError } from '@/lib/error-handler'
import { useError } from '@/hooks/use-error'

export interface MapboxGeocodingFeature {
  id: string
  place_name: string
  text: string
  geometry: {
    type: 'Point'
    coordinates: [number, number] // [lng, lat]
  }
  context?: Array<{
    id: string
    text: string
  }>
}

export function useMapboxSearch() {
  const { handleError } = useError()
  const [query, setQuery] = useState('')
  const [suggestions, setSuggestions] = useState<MapboxGeocodingFeature[]>([])
  const [isLoading, setIsLoading] = useState(false)
  const [hasSearched, setHasSearched] = useState(false)

  const handleSearch = useCallback(
    async (searchQuery: string) => {
      const trimmed = searchQuery.trim()
      if (trimmed.length < 3) {
        setSuggestions([])
        setHasSearched(false)
        return
      }

      setIsLoading(true)
      setHasSearched(true)
      try {
        const url = `https://api.mapbox.com/geocoding/v5/mapbox.places/${encodeURIComponent(
          trimmed
        )}.json?access_token=${MAPBOX_TOKEN}&country=VN&limit=5`
        const res = await fetch(url)
        if (!res.ok) {
          const err = new AxiosError('Failed to fetch suggestions')
          err.response = {
            data: {
              success: false,
              data: null,
              error: { code: 'ERR_INTERNAL' }
            },
            status: res.status,
            statusText: res.statusText,
            headers: {},
            config: {}
          } as unknown as NonNullable<AxiosError['response']>
          throw err
        }
        const data = (await res.json()) as {
          features?: MapboxGeocodingFeature[]
        }
        setSuggestions(data.features || [])
      } catch (error) {
        setSuggestions([])
        handleError(buildApiError(error))
      } finally {
        setIsLoading(false)
      }
    },
    [handleError]
  )

  const clearSearch = useCallback(() => {
    setQuery('')
    setSuggestions([])
    setHasSearched(false)
  }, [])

  return {
    query,
    setQuery,
    suggestions,
    setSuggestions,
    isLoading,
    hasSearched,
    handleSearch,
    clearSearch
  }
}
