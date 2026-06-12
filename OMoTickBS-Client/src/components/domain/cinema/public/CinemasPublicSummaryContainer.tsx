import {
  Marker,
  Source,
  Layer,
  type ViewStateChangeEvent
} from 'react-map-gl/mapbox'
import { Navigation, Loader2, MapPin } from 'lucide-react'
import defaultCinemaAvatar from '@/assets/images/default-cinema-avatar.png'
import { MapboxMap } from '@/components/layout/MapboxMap'
import { usePublicCinemas } from './hooks/use-public-cinemas'

/**
 * Component hiển thị danh sách rạp chiếu phim công khai kèm bản đồ tương tác.
 */
export function CinemasPublicSummaryContainer() {
  const {
    mapRef,
    params,
    isLoading,
    cinemas,
    selectedCinemaId,
    routeCoordinates,
    isRouting,
    viewState,
    setViewState,
    handleSelectCinema,
    handleDrawRoute
  } = usePublicCinemas()

  return (
    <div className='flex h-[calc(100vh-64px)] w-full overflow-hidden bg-bg text-text'>
      {/* Cột trái: Danh sách rạp */}
      <div className='relative z-10 flex w-1/2 flex-col bg-bg border-r border-border'>
        <div className='py-4 px-10 border-b border-border'>
          <h1 className='mb-1 text-xl font-semibold text-text tracking-tight'>
            Tìm kiếm các rạp chiếu cùng tỉnh
          </h1>
        </div>

        <div className='show-scrollbar flex-1 space-y-3 overflow-y-auto py-4 px-10'>
          {isLoading && (
            <div className='flex flex-col items-center justify-center py-12 text-text-subtle'>
              <Loader2 className='mb-2 h-8 w-8 animate-spin text-brand' />
              <span>Đang tải danh sách rạp...</span>
            </div>
          )}

          {!isLoading &&
            cinemas.map((cinema) => (
              <div
                key={cinema.cinemaId}
                className={`flex cursor-pointer items-center gap-4 rounded-sm border p-4 transition-all duration-200 ${
                  selectedCinemaId === cinema.cinemaId
                    ? 'bg-brand-subtle border-brand/40 shadow-xs'
                    : 'bg-surface/50 border-border hover:bg-surface'
                }`}
                onClick={() => handleSelectCinema(cinema)}
              >
                <img
                  src={cinema.logoUrl || defaultCinemaAvatar}
                  alt={cinema.name}
                  className='h-16 w-16 rounded-full object-cover border-2 border-brand/20'
                />
                <div className='flex-1 flex flex-col justify-between'>
                  <div>
                    <h3 className='text-base font-semibold text-text'>
                      {cinema.name}
                    </h3>
                    <p className='mt-0.5 line-clamp-1 text-sm leading-relaxed text-text-subtle'>
                      {cinema.address}
                    </p>
                  </div>
                  <div className='mt-1.5 flex items-center justify-between'>
                    {cinema.distance ? (
                      <div className='flex w-fit items-center gap-1 rounded-full px-2 py-0.5 text-xs font-semibold bg-success-50 text-success-700 border border-success-700/20'>
                        <Navigation size={12} />
                        Cách bạn {cinema.distance.toFixed(1)} km
                      </div>
                    ) : null}
                    {/* Nút chỉ đường */}
                    <button
                      className='cursor-pointer flex items-center gap-1 rounded-sm px-3 py-1 text-xs font-semibold bg-brand-subtle text-brand border border-brand/20 transition-all hover:opacity-80'
                      onClick={(e) => {
                        e.stopPropagation()
                        handleDrawRoute(cinema)
                      }}
                    >
                      {isRouting && selectedCinemaId === cinema.cinemaId ? (
                        <Loader2 size={12} className='animate-spin' />
                      ) : (
                        <MapPin size={12} />
                      )}
                      {isRouting && selectedCinemaId === cinema.cinemaId
                        ? 'Đang vẽ...'
                        : 'Chỉ đường'}
                    </button>
                  </div>
                </div>
              </div>
            ))}
          {!isLoading && cinemas.length === 0 && (
            <div className='py-12 text-center text-text-subtle'>
              Không tìm thấy rạp nào ở khu vực này.
            </div>
          )}
        </div>
      </div>

      {/* Cột phải: Bản đồ Mapbox */}
      <div className='relative w-1/2 bg-surface'>
        <MapboxMap
          ref={mapRef}
          latitude={viewState.latitude}
          longitude={viewState.longitude}
          zoom={viewState.zoom}
          onMove={(evt: ViewStateChangeEvent) => setViewState(evt.viewState)}
        >
          {/* Marker vị trí của người dùng */}
          <Marker longitude={params.lng} latitude={params.lat} anchor='bottom'>
            <div className='relative flex items-center justify-center'>
              <div className='absolute h-8 w-8 animate-ping rounded-full bg-brand opacity-30' />
              <div className='relative rounded-full p-1.5 shadow-lg bg-brand border-2 border-white/30'>
                <Navigation size={16} className='text-bg fill-current' />
              </div>
            </div>
          </Marker>

          {/* Markers danh sách các rạp */}
          {cinemas.map((cinema) => {
            const isSelected = selectedCinemaId === cinema.cinemaId
            return (
              <Marker
                key={cinema.cinemaId}
                longitude={cinema.lng}
                latitude={cinema.lat}
                anchor='bottom'
                onClick={(e) => {
                  e.originalEvent.stopPropagation()
                  handleSelectCinema(cinema)
                }}
              >
                <div
                  className={`cursor-pointer transition-transform duration-300 ${
                    isSelected
                      ? 'z-50 scale-125'
                      : 'z-10 scale-100 hover:scale-110'
                  }`}
                >
                  <div
                    className={`flex h-10 w-10 items-center justify-center rounded-full border-2 shadow-md backdrop-blur-xs ${
                      isSelected
                        ? 'bg-brand/90 border-brand'
                        : 'bg-surface/85 border-brand/30'
                    }`}
                  >
                    <img
                      src={cinema.logoUrl || defaultCinemaAvatar}
                      alt={cinema.name}
                      className={`h-8 w-8 rounded-full object-cover ${isSelected ? 'opacity-90' : ''}`}
                    />
                  </div>
                  {/* Pin tail */}
                  <div
                    className='mx-auto mt-0.5 h-0 w-0 border-l-[6px] border-r-[6px] border-t-8 border-l-transparent border-r-transparent'
                    style={{
                      borderTopColor: isSelected
                        ? 'var(--brand)'
                        : 'var(--border-strong)'
                    }}
                  />
                </div>
              </Marker>
            )
          })}

          {routeCoordinates && routeCoordinates.length > 1 && (
            <Source
              id='cinema-route'
              type='geojson'
              data={{
                type: 'Feature',
                properties: {},
                geometry: {
                  type: 'LineString',
                  coordinates: routeCoordinates
                }
              }}
            >
              <Layer
                id='cinema-route-line'
                type='line'
                paint={{
                  'line-color': '#0ea5e9',
                  'line-width': 5,
                  'line-opacity': 0.85
                }}
              />
            </Source>
          )}
        </MapboxMap>
      </div>
    </div>
  )
}
