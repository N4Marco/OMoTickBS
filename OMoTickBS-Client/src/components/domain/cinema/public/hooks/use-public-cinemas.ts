import { useEffect, useMemo, useRef, useState } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useLocationStore } from '@/store/location.store'
import { getPublicCinemas } from '@/api/cinema.api'
import { QUERY_KEYS } from '@/constants/query-keys.constants'
import type { CinemaPublicSummaryResponse } from '@/types/cinema/cinema.dto'
import { selectParams } from '@/store/location.store'
import type { MapRef } from 'react-map-gl/mapbox'
import { MAPBOX_TOKEN } from '@/constants/env.constants'
import { useShallow } from 'zustand/react/shallow'
import { buildApiError, type ApiError } from '@/lib/error-handler'
import { AxiosError } from 'axios'
import { useError } from '@/hooks/use-error'

type RouteCoordinate = [number, number]

/**
 * Custom hook quản lý logic nghiệp vụ cho trang rạp chiếu phim công khai.
 */
export function usePublicCinemas() {
  const params = useLocationStore(useShallow(selectParams))
  const mapRef = useRef<MapRef>(null)
  const [selectedCinemaId, setSelectedCinemaId] = useState<string | null>(null)
  const [isRouting, setIsRouting] = useState(false)

  const { handleError } = useError()

  const {
    data: response,
    error: summaryError,
    isLoading
  } = useQuery<CinemaPublicSummaryResponse[], ApiError>({
    queryKey: QUERY_KEYS.cinemas.publicList(params.lat, params.lng),
    queryFn: () => getPublicCinemas({ lat: params.lat, lng: params.lng }),
    staleTime: 1000 * 60 * 5 // Cache trong 5 phút
  })

  // Theo dõi queryError bằng useEffect
  useEffect(() => {
    if (summaryError) handleError(summaryError)
  }, [summaryError, handleError])

  // Danh sách rạp sắp xếp rạp gần nhất lên đầu.
  const cinemas = useMemo(() => {
    if (!response) return []
    return [...response].sort((a, b) => (a.distance || 0) - (b.distance || 0))
  }, [response])

  // Trạng thái điều khiển khung nhìn của bản đồ (values gộp cả của Mapbox: (evt: ViewStateChangeEvent) => setViewState(evt.viewState))
  const [viewState, setViewState] = useState({
    latitude: params.lat,
    longitude: params.lng,
    zoom: 10
  })

  // Các coordinates trả về khi gọi api direction của Mapbox
  const [routeCoordinates, setRouteCoordinates] = useState<
    RouteCoordinate[] | null
  >()

  useEffect(() => {
    setViewState((prev) => ({
      ...prev,
      latitude: params.lat,
      longitude: params.lng,
      zoom: 10
    }))
    setSelectedCinemaId(null)
    setRouteCoordinates(null)
  }, [params.lat, params.lng])

  // Xử lý chọn rạp: Cập nhật ID được chọn và di chuyển tâm bản đồ tới rạp đó.
  const handleSelectCinema = (cinema: CinemaPublicSummaryResponse) => {
    setSelectedCinemaId(cinema.cinemaId)
    mapRef.current?.flyTo({
      center: [cinema.lng, cinema.lat],
      zoom: 14,
      duration: 1000
    })
  }

  // Vẽ tuyến đường từ vị trí hiện tại đến rạp được chọn trên bản đồ.
  const handleDrawRoute = async (cinema: CinemaPublicSummaryResponse) => {
    setSelectedCinemaId(cinema.cinemaId)
    setIsRouting(true)

    try {
      const url = `https://api.mapbox.com/directions/v5/mapbox/driving/${params.lng},${params.lat};${cinema.lng},${cinema.lat}?alternatives=false&geometries=geojson&overview=full&access_token=${MAPBOX_TOKEN}`
      const response = await fetch(url)

      if (!response.ok) {
        const err = new AxiosError('Route not found')
        err.response = {
          data: {
            success: false,
            data: null,
            error: { code: 'ERR_ROUTE_NOT_FOUND' }
          },
          status: response.status,
          statusText: response.statusText,
          headers: {},
          config: {}
        } as unknown as NonNullable<AxiosError['response']>
        throw err
      }

      const data = (await response.json()) as {
        routes?: Array<{ geometry?: { coordinates?: RouteCoordinate[] } }>
      }

      const coordinates = data.routes?.[0]?.geometry?.coordinates
      setRouteCoordinates(
        coordinates && coordinates.length > 1 ? coordinates : null
      )

      // Set góc nhìn từ góc trên bên trái đến dưới cùng bên phải có padding
      if (mapRef.current) {
        const minLng = Math.min(params.lng, cinema.lng)
        const minLat = Math.min(params.lat, cinema.lat)
        const maxLng = Math.max(params.lng, cinema.lng)
        const maxLat = Math.max(params.lat, cinema.lat)

        mapRef.current.fitBounds([minLng, minLat, maxLng, maxLat], {
          padding: 80,
          duration: 1200
        })
      }
    } catch (err: unknown) {
      handleError(buildApiError(err))
    } finally {
      setIsRouting(false)
    }
  }

  return {
    mapRef,
    isLoading,
    cinemas,
    params,
    selectedCinemaId,
    routeCoordinates,
    isRouting,
    viewState,
    setViewState,
    handleSelectCinema,
    handleDrawRoute
  }
}
