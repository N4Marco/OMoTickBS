import { useState, useMemo } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useLocationStore } from '@/store'
import { getPublicCinemas } from '@/api/cinema.api'
import { QUERY_KEYS } from '@/constants/query-keys.constants'
import type { PublicCinemaResponse } from '@/types/cinema.types'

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
    queryFn: () => getPublicCinemas(lat, lng).then((res) => res.data),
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

  return {
    province,
    lat,
    lng,
    cinemas,
    isLoading,
    error: error ? (error as Error).message : null,
    selectedCinemaId,
    viewState,
    setViewState,
    handleSelectCinema
  }
}
