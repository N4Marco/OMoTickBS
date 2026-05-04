import { useRef } from 'react'
import {
  Map,
  Marker,
  Source,
  Layer,
  type MapRef,
  type ViewStateChangeEvent
} from 'react-map-gl/mapbox'
import { Navigation, Loader2, MapPin } from 'lucide-react'
import { usePublicCinemas } from './hooks/use-public-cinemas'
import { defaultCinemaAvatar } from '@/assets'
import 'mapbox-gl/dist/mapbox-gl.css'

const MAPBOX_TOKEN = import.meta.env.VITE_MAPBOX_TOKEN

/**
 * Component hiển thị danh sách rạp chiếu phim công khai kèm bản đồ tương tác.
 */
export function PublicCinemasView() {
  const {
    province,
    lat,
    lng,
    cinemas,
    isLoading,
    error,
    selectedCinemaId,
    routeCoordinates,
    isRouting,
    viewState,
    setViewState,
    handleSelectCinema,
    handleDrawRoute
  } = usePublicCinemas()

  const mapRef = useRef<MapRef>(null)

  return (
    <div className='flex h-[calc(100vh-64px)] w-full overflow-hidden bg-gray-50'>
      {/* Cột trái: Danh sách rạp */}
      <div className='relative z-10 flex w-1/2 flex-col border-r border-gray-200 bg-white shadow-sm'>
        <div className='border-b border-gray-100 py-4 px-10'>
          <h1 className='mb-1 text-xl font-bold text-gray-900'>
            Tìm kiếm các rạp chiếu cùng tỉnh
          </h1>
          <p className='text-sm text-gray-500'>
            Hiển thị các rạp phim tại{' '}
            <strong className='text-blue-600'>{province}</strong>
          </p>
        </div>

        <div className='custom-scrollbar flex-1 space-y-3 overflow-y-auto py-4 px-10'>
          {isLoading && (
            <div className='flex flex-col items-center justify-center py-12 text-gray-400'>
              <Loader2 className='mb-2 h-8 w-8 animate-spin text-blue-500' />
              <span>Đang tải danh sách rạp...</span>
            </div>
          )}

          {error && !isLoading && (
            <div className='py-12 text-center text-red-500'>{error}</div>
          )}

          {!isLoading &&
            !error &&
            cinemas.map((cinema) => (
              <div
                key={cinema.cinemaId}
                className={`flex cursor-pointer items-center gap-4 rounded-xl border p-4 transition-all duration-200 ${
                  selectedCinemaId === cinema.cinemaId
                    ? 'border-blue-500 bg-blue-50/50 shadow-md ring-1 ring-blue-500'
                    : 'border-gray-100 hover:border-blue-300 hover:bg-gray-50 hover:shadow-sm'
                }`}
                onClick={() => handleSelectCinema(cinema)}
              >
                <img
                  src={cinema.logo || defaultCinemaAvatar}
                  alt={cinema.name}
                  className='h-16 w-16 rounded-full border-2 border-white object-cover shadow-sm'
                />
                <div className='flex-1 flex flex-col justify-between'>
                  <div>
                    <h3 className='text-base font-bold text-gray-900'>
                      {cinema.name}
                    </h3>
                    <p className='mt-0.5 line-clamp-1 text-sm leading-relaxed text-gray-500'>
                      {cinema.address}
                    </p>
                  </div>
                  <div className='mt-1.5 flex items-center justify-between'>
                    <div className='flex w-fit items-center gap-1 rounded-full bg-emerald-50 px-2 py-0.5 text-xs font-semibold text-emerald-600'>
                      <Navigation size={12} />
                      Cách bạn {cinema.distance.toFixed(1)} km
                    </div>
                    <button
                      className='cursor-pointer flex items-center gap-1 rounded-lg bg-blue-50 px-3 py-1 text-xs font-semibold text-blue-600 transition-colors hover:bg-blue-100 hover:text-blue-700'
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
          {!isLoading && !error && cinemas.length === 0 && (
            <div className='py-12 text-center text-gray-400'>
              Không tìm thấy rạp nào ở khu vực này.
            </div>
          )}
        </div>
      </div>

      {/* Cột phải: Bản đồ Mapbox */}
      <div className='relative w-1/2 bg-gray-200'>
        <Map
          ref={mapRef}
          {...viewState}
          onMove={(evt: ViewStateChangeEvent) => setViewState(evt.viewState)}
          mapStyle='mapbox://styles/mapbox/standard'
          mapboxAccessToken={MAPBOX_TOKEN}
        >
          {/* Marker vị trí của người dùng */}
          <Marker longitude={lng} latitude={lat} anchor='bottom'>
            <div className='relative flex items-center justify-center'>
              <div className='absolute h-8 w-8 animate-ping rounded-full bg-blue-500 opacity-30'></div>
              <div className='relative rounded-full border-2 border-white bg-blue-600 p-1.5 shadow-lg'>
                <Navigation size={16} fill='white' />
              </div>
            </div>
          </Marker>

          {/* Markers danh sách các rạp */}
          {cinemas.map((cinema) => {
            const isSelected = selectedCinemaId === cinema.cinemaId
            return (
              <Marker
                key={cinema.cinemaId}
                longitude={cinema.longitude}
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
                    className={`flex h-10 w-10 items-center justify-center rounded-full border-2 shadow-md ${
                      isSelected
                        ? 'border-white bg-blue-600 shadow-blue-500/50'
                        : 'border-gray-200 bg-white'
                    }`}
                  >
                    <img
                      src={cinema.logo || defaultCinemaAvatar}
                      alt={cinema.name}
                      className={`h-8 w-8 rounded-full object-cover ${
                        isSelected ? 'opacity-90' : ''
                      }`}
                    />
                  </div>
                  {/* Pin tail */}
                  <div
                    className={`mx-auto mt-0.5 h-0 w-0 border-l-[6px] border-r-[6px] border-t-8 border-l-transparent border-r-transparent ${
                      isSelected ? 'border-t-blue-600' : 'border-t-white'
                    }`}
                  ></div>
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
                  'line-color': '#2563eb',
                  'line-width': 5,
                  'line-opacity': 0.85
                }}
              />
            </Source>
          )}
        </Map>

        {/* Overlay trợ giúp */}
        <div className='pointer-events-none absolute bottom-6 right-4 rounded-lg border border-gray-200 bg-white/90 px-3 py-2 text-xs font-medium text-gray-600 shadow-sm backdrop-blur-sm'>
          Bản đồ rạp chiếu phim OMoTick
        </div>
      </div>
    </div>
  )
}
