import { DEFAULT_LOCATION } from '@/constants/locations.constants'
import type { Location, ReverseGeocodeParams } from '@/types/location.types'
import { create } from 'zustand'
import { persist } from 'zustand/middleware'

/**
 * Store quản lý trạng thái vị trí người dùng.
 */
interface LocationState {
  location: Location

  setLocation: (location: Location) => void
}

/**
 * Lưu tỉnh, thành phố và vị trí cụ thể.
 */
export const useLocationStore = create<LocationState>()(
  persist(
    (set) => ({
      location: DEFAULT_LOCATION,

      setLocation: (location: Location) => set({ location })
    }),
    { name: 'location-storage' }
  )
)

// Selector helpers
export const selectLocProvince = (state: LocationState) =>
  state.location.province
export const selectSubdivision = (state: LocationState) =>
  state.location.subDivision
export const selectParams = (state: LocationState) =>
  ({
    lat: state.location.lat,
    lng: state.location.lng
  }) as ReverseGeocodeParams
