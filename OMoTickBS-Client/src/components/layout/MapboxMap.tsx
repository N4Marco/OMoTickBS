import React, {
  forwardRef,
  useRef,
  useState,
  useEffect,
  useCallback
} from 'react'
import {
  Map as ReactMap,
  NavigationControl,
  type ViewStateChangeEvent,
  type MapRef,
  type MapMouseEvent
} from 'react-map-gl/mapbox'
import { MAPBOX_TOKEN } from '@/constants/env.constants'
import { Search, Loader2, MapPin } from 'lucide-react'
import {
  useMapboxSearch,
  type MapboxGeocodingFeature
} from '@/hooks/use-mapbox-search'
import { useResizeObserver } from '@/hooks/use-resize-observer'
import 'mapbox-gl/dist/mapbox-gl.css'

const getProvinceName = (feature: MapboxGeocodingFeature): string => {
  if (!feature.context) return ''
  const region = feature.context.find((c) => c.id.startsWith('region'))
  if (region) return region.text
  const place = feature.context.find((c) => c.id.startsWith('place'))
  if (place) return place.text
  return ''
}

interface MapboxMapProps {
  latitude: number
  longitude: number
  zoom?: number
  onMove?: (evt: ViewStateChangeEvent) => void
  onClick?: (evt: MapMouseEvent) => void
  children?: React.ReactNode
  className?: string
  mapStyle?: string
  showSearch?: boolean
  onSearchSelect?: (
    lat: number,
    lng: number,
    address: string,
    provinceName: string
  ) => void
}

export const MapboxMap = forwardRef<MapRef, MapboxMapProps>(
  (
    {
      latitude,
      longitude,
      zoom = 10,
      onMove,
      onClick,
      children,
      className = '',
      mapStyle = 'mapbox://styles/mapbox/standard',
      showSearch = false,
      onSearchSelect
    },
    ref
  ) => {
    const containerRef = useRef<HTMLDivElement>(null)
    const internalMapRef = useRef<MapRef | null>(null)
    const [showDropdown, setShowDropdown] = useState(false)

    const {
      query,
      setQuery,
      suggestions,
      isLoading,
      hasSearched,
      handleSearch
    } = useMapboxSearch()

    const [viewState, setViewState] = useState({
      latitude,
      longitude,
      zoom
    })

    const [prevCoord, setPrevCoord] = useState({ latitude, longitude, zoom })
    if (
      latitude !== prevCoord.latitude ||
      longitude !== prevCoord.longitude ||
      zoom !== prevCoord.zoom
    ) {
      setPrevCoord({ latitude, longitude, zoom })
      setViewState({ latitude, longitude, zoom })
    }

    // Ẩn dropdown khi click ra ngoài vùng tìm kiếm
    useEffect(() => {
      const handleClickOutside = (event: MouseEvent) => {
        if (
          containerRef.current &&
          !containerRef.current.contains(event.target as Node)
        ) {
          setShowDropdown(false)
        }
      }
      document.addEventListener('mousedown', handleClickOutside)
      return () => {
        document.removeEventListener('mousedown', handleClickOutside)
      }
    }, [])

    // Đồng bộ mapRef giữa internal và external
    const setRef = useCallback(
      (node: MapRef | null) => {
        internalMapRef.current = node
        if (typeof ref === 'function') {
          ref(node)
        } else if (ref) {
          ref.current = node
        }
      },
      [ref]
    )

    // Hàm xử lý search submit
    const triggerSearch = async () => {
      if (query.trim().length >= 3) {
        await handleSearch(query)
        setShowDropdown(true)
      }
    }

    // Cũng xử lý search submit nhưng là enter
    const handleKeyDown = (e: React.KeyboardEvent<HTMLInputElement>) => {
      if (e.key === 'Enter') {
        e.preventDefault()
        triggerSearch()
      }
    }

    // Hàm xử lý khi chọn option trong list vị trí gợi ý
    const handleSelectSuggestion = (item: MapboxGeocodingFeature) => {
      const [lng, lat] = item.geometry.coordinates

      internalMapRef.current?.flyTo({
        center: [lng, lat],
        zoom: 16,
        duration: 1500
      })

      const province = getProvinceName(item)
      onSearchSelect?.(lat, lng, item.place_name, province)

      setQuery(item.place_name)
      setShowDropdown(false)
    }

    // Tự động resize map khi container bọc ngoài thay đổi kích thước
    const handleResize = useCallback(() => {
      // mapbox-gl cần một chút delay để nhận diện đúng kích thước mới
      requestAnimationFrame(() => {
        internalMapRef.current?.resize()
      })
    }, [])

    const resizeRef = useResizeObserver(handleResize)

    return (
      <div className={`relative h-full w-full ${className}`} ref={resizeRef}>
        {showSearch && (
          <div
            ref={containerRef}
            className='absolute left-4 top-4 z-10 w-80 max-w-[calc(100%-2rem)] rounded-sm border border-border bg-surface/95 p-1.5 shadow-md backdrop-blur-sm transition-all duration-200 focus-within:border-brand/50 focus-within:shadow-lg'
          >
            <div className='flex items-center gap-1.5'>
              <input
                type='text'
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                onKeyDown={handleKeyDown}
                placeholder='Tìm kiếm địa chỉ, khu vực...'
                className='flex-1 bg-transparent px-2.5 py-1.5 text-xs text-text outline-none placeholder:text-text-subtle'
              />
              <button
                type='button'
                onClick={triggerSearch}
                disabled={isLoading || query.trim().length < 3}
                className='flex h-7 w-7 items-center justify-center rounded-sm bg-brand text-white transition-all hover:bg-brand-hover cursor-pointer'
              >
                {isLoading ? (
                  <Loader2 size={14} className='animate-spin' />
                ) : (
                  <Search size={14} />
                )}
              </button>
            </div>

            {showDropdown && !isLoading && hasSearched && (
              <div className='absolute left-0 right-0 top-full mt-1.5 max-h-60 overflow-y-auto rounded-sm border border-border bg-surface py-1.5 shadow-lg z-50'>
                {suggestions.length === 0 ? (
                  <div className='px-4 py-3 text-center text-xs text-text-subtle font-medium'>
                    Không tìm thấy địa điểm nào phù hợp
                  </div>
                ) : (
                  suggestions.map((item) => (
                    <button
                      key={item.id}
                      type='button'
                      className='flex w-full items-start gap-2.5 px-4 py-2.5 text-left text-xs text-text-muted hover:/50 transition-colors cursor-pointer'
                      onClick={() => handleSelectSuggestion(item)}
                    >
                      <MapPin
                        size={14}
                        className='mt-0.5 shrink-0 text-text-subtle'
                      />
                      <span className='line-clamp-2'>{item.place_name}</span>
                    </button>
                  ))
                )}
              </div>
            )}
          </div>
        )}

        <ReactMap
          ref={setRef}
          {...viewState}
          onMove={(evt) => {
            setViewState(evt.viewState)
            onMove?.(evt)
          }}
          onClick={onClick}
          mapStyle={mapStyle}
          mapboxAccessToken={MAPBOX_TOKEN}
        >
          <NavigationControl position='top-right' />
          {children}
        </ReactMap>
      </div>
    )
  }
)

MapboxMap.displayName = 'MapboxMap'
