import { useState, useMemo } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useLocationStore } from '@/store'
import { getPublicCinemas } from '@/api/cinema.api'
import { QUERY_KEYS } from '@/constants/query-keys.constants'
import { extractErrorMessage } from '@/lib/error-handler'
import type { PublicCinemaResponse } from '@/types/cinema.types'

const MAPBOX_TOKEN = import.meta.env.VITE_MAPBOX_TOKEN

type RouteCoordinate = [number, number]

/**
 * Tính toán khoảng cách giữa hai điểm tọa độ (Haversine Formula).
 * @returns Khoảng cách theo đơn vị km.
 */
function calculateDistance(
  lat1: number,
  lon1: number,
  lat2: number,
  lon2: number
) {
  const R = 6371 // Bán kính trái đất (km)
  const dLat = (lat2 - lat1) * (Math.PI / 180)
  const dLon = (lon2 - lon1) * (Math.PI / 180)
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos(lat1 * (Math.PI / 180)) *
    Math.cos(lat2 * (Math.PI / 180)) *
    Math.sin(dLon / 2) *
    Math.sin(dLon / 2)
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
  return R * c
}

/**
 * Interface mở rộng từ PublicCinemaResponse để bao gồm khoảng cách tính toán.
 */
export interface CinemaWithDistance extends PublicCinemaResponse {
  distance: number
}

/**
 * Custom hook quản lý logic nghiệp vụ cho trang rạp chiếu phim công khai.
 * Sử dụng TanStack Query để quản lý server state.
 */
export function usePublicCinemas() {
  const { province, lat, lng } = useLocationStore()
  const [selectedCinemaId, setSelectedCinemaId] = useState<string | null>(null)
  const [routeCoordinates, setRouteCoordinates] = useState<
    RouteCoordinate[] | null
  >(null)
  const [isRouting, setIsRouting] = useState(false)

  /**
   * Sử dụng useQuery để fetch dữ liệu rạp từ backend.
   * Tự động cache và refetch khi province thay đổi.
   */
  const {
    data: response,
    isLoading,
    error
  } = useQuery({
    queryKey: QUERY_KEYS.cinemas.publicList(lat, lng),
    queryFn: () => getPublicCinemas({ lat, lng }),
    staleTime: 1000 * 60 * 5 // Cache trong 5 phút
  })

  // Trạng thái điều khiển khung nhìn của bản đồ
  const [viewState, setViewState] = useState({
    latitude: lat,
    longitude: lng,
    zoom: 12
  })

  /**
   * Đồng bộ vị trí bản đồ khi tọa độ trung tâm của tỉnh đổi (vị trí gốc).
   * Sử dụng derived state logic để cập nhật viewState.
   */
  const [prevLatLng, setPrevLatLng] = useState({ lat, lng })
  if (lat !== prevLatLng.lat || lng !== prevLatLng.lng) {
    setPrevLatLng({ lat, lng })
    setViewState({
      latitude: lat,
      longitude: lng,
      zoom: 12
    })
    setSelectedCinemaId(null)
    setRouteCoordinates(null)
  }

  /**
   * Tính toán khoảng cách thực tế và sắp xếp rạp gần nhất lên đầu.
   */
  const cinemas = useMemo<CinemaWithDistance[]>(() => {
    const rawData = response?.data ?? []
    const withDistance = rawData.map((c) => ({
      ...c,
      distance: calculateDistance(lat, lng, c.lat, c.longitude)
    }))
    return withDistance.sort((a, b) => a.distance - b.distance)
  }, [response?.data, lat, lng])

  /**
   * Xử lý chọn rạp: Cập nhật ID được chọn và di chuyển tâm bản đồ tới rạp đó.
   */
  const handleSelectCinema = (
    cinema: CinemaWithDistance | PublicCinemaResponse
  ) => {
    setSelectedCinemaId(cinema.cinemaId)
    setViewState((prev) => ({
      ...prev,
      latitude: cinema.lat,
      longitude: cinema.longitude,
      zoom: 14
    }))
  }

  /**
   * Vẽ tuyến đường từ vị trí hiện tại đến rạp được chọn trên bản đồ.
   */
  const handleDrawRoute = async (
    cinema: CinemaWithDistance | PublicCinemaResponse
  ) => {
    setSelectedCinemaId(cinema.cinemaId)
    setIsRouting(true)

    const fallbackRoute: RouteCoordinate[] = [
      [lng, lat],
      [cinema.longitude, cinema.lat]
    ]

    try {
      const url = `https://api.mapbox.com/directions/v5/mapbox/driving/${lng},${lat};${cinema.longitude},${cinema.lat}?alternatives=false&geometries=geojson&overview=full&access_token=${MAPBOX_TOKEN}`
      const response = await fetch(url)

      if (!response.ok) {
        throw new Error('Failed to get route from Mapbox Directions API')
      }

      const data = (await response.json()) as {
        routes?: Array<{ geometry?: { coordinates?: RouteCoordinate[] } }>
      }

      const coordinates = data.routes?.[0]?.geometry?.coordinates
      setRouteCoordinates(
        coordinates && coordinates.length > 1 ? coordinates : fallbackRoute
      )
    } catch {
      setRouteCoordinates(fallbackRoute)
    } finally {
      setViewState((prev) => ({
        ...prev,
        latitude: (lat + cinema.lat) / 2,
        longitude: (lng + cinema.longitude) / 2,
        zoom: 10
      }))
      setIsRouting(false)
    }
  }

  return {
    province,
    lat,
    lng,
    cinemas,
    isLoading,
    error: error ? extractErrorMessage(error) : null,
    selectedCinemaId,
    routeCoordinates,
    isRouting,
    viewState,
    setViewState,
    handleSelectCinema,
    handleDrawRoute
  }
}
