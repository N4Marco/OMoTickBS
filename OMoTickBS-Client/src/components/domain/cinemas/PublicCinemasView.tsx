import { useRef } from 'react'
import {
  Map,
  Marker,
  type MapRef,
  type ViewStateChangeEvent
} from 'react-map-gl/mapbox'
import { Navigation, Loader2 } from 'lucide-react'
import { usePublicCinemas } from './hooks/use-public-cinemas'

/**
 * Token truy cập Mapbox mặc định.
 * Ưu tiên lấy từ biến môi trường VITE_MAPBOX_TOKEN.
 */
const MAPBOX_TOKEN =
  import.meta.env.VITE_MAPBOX_TOKEN ||
  'pk.eyJ1IjoibWFwYm94IiwiYSI6ImNpejY4M29iazA2Z2gycXA4N2pmbDZmangifQ.-g_vE53SD2WrJ6tFX7QHmA'

/**
 * Component hiển thị danh sách rạp chiếu phim công khai kèm bản đồ tương tác.
 * Cho phép người dùng xem rạp gần mình và định vị trên Mapbox.
 */
export function PublicCinemasView() {
  // Sử dụng custom hook để lấy dữ liệu rạp và trạng thái điều khiển bản đồ
  const {
    province,
    lat,
    lng,
    cinemas,
    isLoading,
    error,
    selectedCinemaId,
    viewState,
    setViewState,
    handleSelectCinema
  } = usePublicCinemas()

  // Ref điều khiển instance bản đồ Mapbox
  const mapRef = useRef<MapRef>(null)

  const defaultLogo =
    'https://ui-avatars.com/api/?name=C+N&background=random&color=fff'

  return (
    <div className='flex h-[calc(100vh-64px)] w-full overflow-hidden bg-gray-50'>
      {/* Cột trái: Danh sách rạp */}
      <div className='relative z-10 flex w-1/2 flex-col border-r border-gray-200 bg-white shadow-sm'>
        <div className='border-b border-gray-100 p-4'>
          <h1 className='mb-1 text-xl font-bold text-gray-900'>
            Hệ thống rạp chiếu phim
          </h1>
          <p className='text-sm text-gray-500'>
            Hiển thị các rạp phim tại{' '}
            <strong className='text-blue-600'>{province}</strong>
          </p>
        </div>

        <div className='custom-scrollbar flex-1 space-y-3 overflow-y-auto p-4'>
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
                  src={cinema.logo || defaultLogo}
                  alt={cinema.name}
                  className='h-16 w-16 rounded-full border-2 border-white object-cover shadow-sm'
                />
                <div className='flex-1'>
                  <h3 className='text-base font-bold text-gray-900'>
                    {cinema.name}
                  </h3>
                  <p className='mt-0.5 line-clamp-1 text-sm leading-relaxed text-gray-500'>
                    {cinema.address}
                  </p>
                  <div className='mt-1.5 flex w-fit items-center gap-1 rounded-full bg-emerald-50 px-2 py-0.5 text-xs font-semibold text-emerald-600'>
                    <Navigation size={12} />
                    Cách bạn {cinema.distance.toFixed(1)} km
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
          mapStyle='mapbox://styles/mapbox/light-v11'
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
                      src={cinema.logo || defaultLogo}
                      alt={cinema.name}
                      className={`h-8 w-8 rounded-full object-cover ${
                        isSelected ? 'opacity-90' : ''
                      }`}
                    />
                  </div>
                  {/* Pin tail */}
                  <div
                    className={`mx-auto mt-0.5 h-0 w-0 border-l-[6px] border-r-[6px] border-t-[8px] border-l-transparent border-r-transparent ${
                      isSelected ? 'border-t-blue-600' : 'border-t-white'
                    }`}
                  ></div>
                </div>
              </Marker>
            )
          })}
        </Map>

        {/* Overlay trợ giúp */}
        <div className='pointer-events-none absolute bottom-4 right-4 rounded-lg border border-gray-200 bg-white/90 px-3 py-2 text-xs font-medium text-gray-600 shadow-sm backdrop-blur-sm'>
          Bản đồ rạp chiếu phim OMoTick
        </div>
      </div>

      <style
        dangerouslySetInnerHTML={{
          __html: `
        .custom-scrollbar::-webkit-scrollbar { width: 6px; }
        .custom-scrollbar::-webkit-scrollbar-track { background: transparent; }
        .custom-scrollbar::-webkit-scrollbar-thumb { background: #cbd5e1; border-radius: 4px; }
        .custom-scrollbar::-webkit-scrollbar-thumb:hover { background: #94a3b8; }
      `
        }}
      />
    </div>
  )
}
