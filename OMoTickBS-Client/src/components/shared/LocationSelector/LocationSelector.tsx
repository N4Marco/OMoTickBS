import { useState } from 'react'
import { Modal, Button, Input } from 'antd'
import { MapPin, Navigation, Search, CheckCircle2 } from 'lucide-react'
import { useLocationStore } from '@/store'

// Mock Data for Famous Locations
const FAMOUS_LOCATIONS = [
  {
    id: 'hanoi',
    name: 'Hà Nội',
    image:
      'https://images.unsplash.com/photo-1599707367072-cd6ada2bc375?q=80&w=200&auto=format&fit=crop',
    lat: 21.028511,
    lng: 105.804817
  },
  {
    id: 'hcm',
    name: 'TP. Hồ Chí Minh',
    image:
      'https://images.unsplash.com/photo-1583417319070-4a69db38a482?q=80&w=200&auto=format&fit=crop',
    lat: 10.762622,
    lng: 106.660172
  },
  {
    id: 'danang',
    name: 'Đà Nẵng',
    image:
      'https://images.unsplash.com/photo-1559592413-7cec4d0cae2b?q=80&w=200&auto=format&fit=crop',
    lat: 16.054407,
    lng: 108.202167
  },
  {
    id: 'nhatrang',
    name: 'Khánh Hòa',
    image:
      'https://images.unsplash.com/photo-1582291585172-e6186b5deaf5?q=80&w=200&auto=format&fit=crop',
    lat: 12.238791,
    lng: 109.196749
  }
]

// Mock Alphabet Data
const ALPHABET = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ'.split('')

const PROVINCES = [
  { name: 'An Giang', letter: 'A', lat: 10.3711, lng: 105.4326 },
  { name: 'Bà Rịa - Vũng Tàu', letter: 'B', lat: 10.4952, lng: 107.1685 },
  { name: 'Bắc Giang', letter: 'B', lat: 21.2726, lng: 106.1953 },
  { name: 'Cà Mau', letter: 'C', lat: 9.1769, lng: 105.1524 },
  { name: 'Cần Thơ', letter: 'C', lat: 10.0452, lng: 105.7469 },
  { name: 'Đà Nẵng', letter: 'Đ', lat: 16.0544, lng: 108.2022 },
  { name: 'Đắk Lắk', letter: 'Đ', lat: 12.6667, lng: 108.0382 },
  { name: 'Hà Nội', letter: 'H', lat: 21.0285, lng: 105.8048 },
  { name: 'Hải Phòng', letter: 'H', lat: 20.8449, lng: 106.6881 },
  { name: 'TP. Hồ Chí Minh', letter: 'H', lat: 10.7626, lng: 106.6602 },
  { name: 'Khánh Hòa', letter: 'K', lat: 12.2388, lng: 109.1967 },
  { name: 'Lâm Đồng', letter: 'L', lat: 11.95, lng: 108.4333 },
  { name: 'Nghệ An', letter: 'N', lat: 19.3409, lng: 104.8569 },
  { name: 'Quảng Ninh', letter: 'Q', lat: 20.9505, lng: 107.0733 },
  { name: 'Thanh Hóa', letter: 'T', lat: 19.8067, lng: 105.7764 }
]

export function LocationSelector() {
  const [isOpen, setIsOpen] = useState(false)
  const [search, setSearch] = useState('')
  const [activeLetter, setActiveLetter] = useState<string | null>(null)

  const { province, subDivision, setLocation } = useLocationStore()

  const handleOpen = () => setIsOpen(true)
  const handleClose = () => setIsOpen(false)

  const handleSelectLocation = (name: string, lat: number, lng: number) => {
    // Trong thực tế, subDivision sẽ được xác định bằng API theo lat/lng
    // Ở đây ta mock tạm tên xã/huyện.
    const mockWard =
      name === 'Hà Nội'
        ? 'Quận Hoàn Kiếm'
        : name === 'TP. Hồ Chí Minh'
          ? 'Quận 1'
          : 'Trung tâm'
    setLocation(name, mockWard, lat, lng)
    handleClose()
  }

  const handleUseCurrentLocation = () => {
    if (navigator.geolocation) {
      navigator.geolocation.getCurrentPosition(
        (position) => {
          const lat = position.coords.latitude
          const lng = position.coords.longitude
          // Mock Reverse Geocoding
          setLocation('Vị trí hiện tại', 'Đang cập nhật...', lat, lng)
          handleClose()
        },
        () => {
          // Lỗi -> fallback về Hà Nội
          setLocation('Hà Nội', 'Quận Hoàn Kiếm', 21.028511, 105.804817)
          handleClose()
        }
      )
    } else {
      setLocation('Hà Nội', 'Quận Hoàn Kiếm', 21.028511, 105.804817)
      handleClose()
    }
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
            className='flex items-center justify-center font-semibold text-blue-600 border-blue-200 bg-blue-50 hover:bg-blue-100 hover:border-blue-300 h-12'
            onClick={handleUseCurrentLocation}
          >
            Sử dụng vị trí hiện tại của tôi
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
                    handleSelectLocation(loc.name, loc.lat, loc.lng)
                  }
                >
                  <img
                    src={loc.image}
                    alt={loc.name}
                    className='w-full aspect-square object-cover group-hover:scale-105 transition-transform duration-500'
                  />
                  <div className='absolute inset-0 bg-gradient-to-t from-black/80 via-black/20 to-transparent flex items-end p-3'>
                    <span className='text-white font-bold text-sm z-10'>
                      {loc.name}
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
            {!search && (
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
            )}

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
                    onClick={() => handleSelectLocation(p.name, p.lat, p.lng)}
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
