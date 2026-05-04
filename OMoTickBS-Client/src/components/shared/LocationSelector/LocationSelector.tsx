import { useState } from 'react'
import { Modal, Button, Input } from 'antd'
import { MapPin, Navigation, Search, CheckCircle2 } from 'lucide-react'
import { useLocationStore } from '@/store'
import { hanoiPict, danangPict, huePict, tphcmPict } from '@/assets'
import { PROVINCES } from '@/constants/provinces.constants'
import { useReverseGeocode } from './hooks/use-reverse-geocode'

const FAMOUS_LOCATIONS = [
  {
    id: 'hanoi',
    name: 'Hà Nội',
    subDivision: 'Quận Hoàn Kiếm',
    image: hanoiPict,
    lat: 21.028511,
    lng: 105.804817
  },
  {
    id: 'hcm',
    name: 'TP. Hồ Chí Minh',
    subDivision: 'Quận 1',
    image: tphcmPict,
    lat: 10.762622,
    lng: 106.660172
  },
  {
    id: 'danang',
    name: 'Đà Nẵng',
    subDivision: 'Quận Hải Châu',
    image: danangPict,
    lat: 16.054407,
    lng: 108.202167
  },
  {
    id: 'hue',
    name: 'Thừa Thiên Huế',
    subDivision: 'Phường Vĩnh Ninh',
    displayName: 'Huế',
    image: huePict,
    lat: 16.4637,
    lng: 107.5909
  }
]

const ALPHABET = [...new Set(PROVINCES.map((p) => p.letter))].sort((a, b) =>
  a.localeCompare(b, 'vi')
)

export function LocationSelector() {
  const [isOpen, setIsOpen] = useState(false)
  const [search, setSearch] = useState('')
  const [activeLetter, setActiveLetter] = useState<string | null>(null)
  const { province, subDivision, setLocation } = useLocationStore()
  const { isLoadingLocation, handleUseCurrentLocation } = useReverseGeocode({
    setLocation,
    onCompleted: () => setIsOpen(false)
  })

  const handleOpen = () => setIsOpen(true)
  const handleClose = () => setIsOpen(false)

  const handleSelectLocation = (
    name: string,
    subDivision: string,
    lat: number,
    lng: number
  ) => {
    setLocation(name, subDivision, lat, lng)
    handleClose()
  }

  const filteredProvinces = PROVINCES.filter((p) => {
    const matchSearch = p.name.toLowerCase().includes(search.toLowerCase())
    const matchLetter = activeLetter ? p.letter === activeLetter : true
    return matchSearch && matchLetter
  })

  return (
    <>
      <div
        className='flex items-center gap-2 cursor-pointer rounded-lg hover:bg-gray-50 px-2 py-1 transition-colors'
        onClick={handleOpen}
      >
        <div className='flex h-8 w-8 items-center justify-center rounded-full bg-blue-50 text-blue-600'>
          <MapPin size={18} />
        </div>
        <div className='flex flex-col text-sm'>
          <span className='font-bold text-gray-900 leading-tight'>
            {province}
          </span>
          <span className='text-gray-500 text-xs leading-tight'>
            {subDivision}
          </span>
        </div>
      </div>

      <Modal
        title={
          <div className='text-lg font-bold text-gray-900'>Chọn Địa Điểm</div>
        }
        open={isOpen}
        onCancel={handleClose}
        footer={null}
        width={700}
        centered
        className='location-modal'
      >
        <div className='py-4 space-y-6'>
          {/* Nút dùng vị trí hiện tại */}
          <Button
            type='dashed'
            block
            size='large'
            icon={<Navigation size={18} />}
            loading={isLoadingLocation}
            className='flex items-center justify-center font-semibold text-blue-600 border-blue-200 bg-blue-50 hover:bg-blue-100 hover:border-blue-300 h-12'
            onClick={handleUseCurrentLocation}
          >
            {isLoadingLocation
              ? 'Đang tìm vị trí...'
              : 'Sử dụng vị trí hiện tại của tôi'}
          </Button>

          {/* Các địa điểm nổi bật */}
          <section>
            <h3 className='text-sm font-semibold text-gray-500 mb-3 uppercase tracking-wider'>
              Địa điểm phổ biến
            </h3>
            <div className='grid grid-cols-2 sm:grid-cols-4 gap-3'>
              {FAMOUS_LOCATIONS.map((loc) => (
                <div
                  key={loc.id}
                  className={`relative group cursor-pointer overflow-hidden rounded-xl border-2 transition-all ${
                    province === loc.name
                      ? 'border-blue-500 shadow-sm'
                      : 'border-transparent hover:shadow-md'
                  }`}
                  onClick={() =>
                    handleSelectLocation(
                      loc.name,
                      loc.subDivision,
                      loc.lat,
                      loc.lng
                    )
                  }
                >
                  <img
                    src={loc.image}
                    alt={loc.name}
                    className='w-full aspect-square object-cover group-hover:scale-105 transition-transform duration-500'
                  />
                  <div className='absolute inset-0 bg-linear-to-t from-black/80 via-black/20 to-transparent flex items-end p-3'>
                    <span className='text-white font-bold text-sm z-10'>
                      {loc.displayName ?? loc.name}
                    </span>
                  </div>
                  {province === loc.name && (
                    <div className='absolute top-2 right-2 bg-blue-500 text-white rounded-full p-0.5 shadow-sm'>
                      <CheckCircle2 size={16} />
                    </div>
                  )}
                </div>
              ))}
            </div>
          </section>

          {/* Tìm kiếm & Danh sách Tỉnh/Thành */}
          <section>
            <div className='flex items-center justify-between mb-3'>
              <h3 className='text-sm font-semibold text-gray-500 uppercase tracking-wider'>
                Danh sách Tỉnh/Thành
              </h3>
              <Input
                prefix={<Search size={16} className='text-gray-400' />}
                placeholder='Tìm nhanh...'
                className='w-48'
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                allowClear
              />
            </div>

            {/* Filter Alphabet */}
            <div className='flex flex-wrap gap-1 mb-4 p-2 bg-gray-50 rounded-lg'>
              <div
                className={`cursor-pointer px-2 py-1 text-xs font-semibold rounded transition-colors ${
                  activeLetter === null
                    ? 'bg-blue-100 text-blue-600'
                    : 'text-gray-600 hover:bg-gray-200'
                }`}
                onClick={() => setActiveLetter(null)}
              >
                TẤT CẢ
              </div>
              {ALPHABET.map((letter) => {
                const hasItems = PROVINCES.some((p) => p.letter === letter)
                if (!hasItems) return null
                return (
                  <div
                    key={letter}
                    className={`cursor-pointer px-2 py-1 text-xs font-semibold rounded transition-colors ${
                      activeLetter === letter
                        ? 'bg-blue-100 text-blue-600'
                        : 'text-gray-600 hover:bg-gray-200'
                    }`}
                    onClick={() =>
                      setActiveLetter(activeLetter === letter ? null : letter)
                    }
                  >
                    {letter}
                  </div>
                )
              })}
            </div>

            {/* List */}
            <div className='grid grid-cols-2 sm:grid-cols-3 gap-2 max-h-64 overflow-y-auto pr-2 custom-scrollbar'>
              {filteredProvinces.length > 0 ? (
                filteredProvinces.map((p) => (
                  <div
                    key={p.name}
                    className={`cursor-pointer px-3 py-2 rounded-lg text-sm font-medium transition-colors ${
                      province === p.name
                        ? 'bg-blue-50 text-blue-600 font-bold'
                        : 'text-gray-700 hover:bg-gray-100'
                    }`}
                    onClick={() =>
                      handleSelectLocation(p.name, p.subDivision, p.lat, p.lng)
                    }
                  >
                    {p.name}
                  </div>
                ))
              ) : (
                <div className='col-span-full py-8 text-center text-gray-400 text-sm'>
                  Không tìm thấy kết quả phù hợp.
                </div>
              )}
            </div>
          </section>
        </div>
      </Modal>

      <style
        dangerouslySetInnerHTML={{
          __html: `
        .custom-scrollbar::-webkit-scrollbar { width: 6px; }
        .custom-scrollbar::-webkit-scrollbar-track { background: #f1f5f9; border-radius: 4px; }
        .custom-scrollbar::-webkit-scrollbar-thumb { background: #cbd5e1; border-radius: 4px; }
        .custom-scrollbar::-webkit-scrollbar-thumb:hover { background: #94a3b8; }
      `
        }}
      />
    </>
  )
}
