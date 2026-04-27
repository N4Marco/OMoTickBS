import { create } from 'zustand'
import { persist } from 'zustand/middleware'

interface LocationState {
  province: string
  subDivision: string
  lat: number
  lng: number
  setLocation: (
    province: string,
    subDivision: string,
    lat: number,
    lng: number
  ) => void
}

export const useLocationStore = create<LocationState>()(
  persist(
    (set) => ({
      province: 'Hà Nội',
      subDivision: 'Quận Hoàn Kiếm',
      lat: 21.028511,
      lng: 105.804817,
      setLocation: (province, subDivision, lat, lng) =>
        set({ province, subDivision, lat, lng })
    }),
    { name: 'location-storage' }
  )
)
