import { useMemo, useState } from 'react'
import { Modal, Button, Input } from 'antd'
import { MapPin, Navigation, Search } from 'lucide-react'
import { useLocationStore } from '@/store'
import { hanoiPict, danangPict, huePict, tphcmPict } from '@/assets'
import {
  ALPHABET_LIST,
  getLocationByName,
  searchWithActiveLetter
} from '@/constants/locations.constants'
import { useReverseGeocode } from './hooks/use-reverse-geocode'
import type { Location } from '@/types/location.types'
import { LetterButton } from '@/components/ui/LetterButton'
import { FamousLocCard } from '@/components/ui/FamousLocCard'

const FAMOUS_LOCATIONS = [
  {
    name: 'Hà Nội',
    image: hanoiPict
  },
  {
    name: 'TP. Hồ Chí Minh',
    image: tphcmPict
  },
  {
    name: 'Đà Nẵng',
    image: danangPict
  },
  {
    name: 'Thừa Thiên Huế',
    image: huePict
  }
]

export function LocationSelector() {
  const [isOpen, setIsOpen] = useState(false)
  const [search, setSearch] = useState('')
  const [activeLetter, setActiveLetter] = useState<string | null>(null)

  const { location: loc, setLocation } = useLocationStore()
  const { isLoadingLocation, handleUseCurrentLocation } = useReverseGeocode({
    setLocation,
    onCompleted: () => setIsOpen(false)
  })

  const filteredProvinces = useMemo(() => {
    return searchWithActiveLetter(search, activeLetter)
  }, [search, activeLetter])

  const handleSelectLocation = (selected: Location) => {
    setLocation(selected)
    setIsOpen(false)
  }

  return (
    <>
      <div
        className='flex items-center gap-2 cursor-pointer rounded-lg hover:bg-gray-50 px-2 py-1 transition-colors'
        onClick={() => setIsOpen(true)}
      >
        <div className='flex h-8 w-8 items-center justify-center rounded-full bg-blue-50 text-blue-600'>
          <MapPin size={18} />
        </div>
        <div className='flex flex-col text-sm'>
          <span className='font-bold text-gray-900 leading-tight'>
            {loc.province}
          </span>
          <span className='text-gray-500 text-xs leading-tight'>
            {loc.subDivision}
          </span>
        </div>
      </div>

      <Modal
        title={
          <div className='text-lg font-bold text-gray-900'>Chọn Địa Điểm</div>
        }
        open={isOpen}
        onCancel={() => setIsOpen(false)}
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
              {FAMOUS_LOCATIONS.map((l) => (
                <FamousLocCard
                  key={l.name + l.image}
                  loc={getLocationByName(l.name)}
                  locImage={l.image}
                  active={l.name === loc.province}
                  onSelect={handleSelectLocation}
                />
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
              <LetterButton
                label='TẤT CẢ'
                active={activeLetter === null}
                onClick={() => setActiveLetter(null)}
              />
              {ALPHABET_LIST.map((l) => (
                <LetterButton
                  key={l}
                  label={l}
                  active={activeLetter === l}
                  onClick={() => setActiveLetter(l)}
                />
              ))}
            </div>

            {/* List */}
            <div className='grid grid-cols-2 sm:grid-cols-3 gap-2 max-h-64 overflow-y-auto pr-2 custom-scrollbar'>
              {filteredProvinces.length > 0 ? (
                filteredProvinces.map((p) => (
                  <div
                    key={p.province}
                    className={`cursor-pointer px-3 py-2 rounded-lg text-sm font-medium transition-colors ${
                      loc.province === p.province
                        ? 'bg-blue-50 text-blue-600 font-bold'
                        : 'text-gray-700 hover:bg-gray-100'
                    }`}
                    onClick={() => handleSelectLocation(p)}
                  >
                    {p.province}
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
