import { useMemo, useState } from 'react'
import { Modal, Button, Input } from 'antd'
import { MapPin, Navigation, Search } from 'lucide-react'
import { useLocationStore } from '@/store/location.store'
import hanoiPict from '@/assets/images/geo-locations/hanoi-location.jpg'
import danangPict from '@/assets/images/geo-locations/danang-location.jpg'
import huePict from '@/assets/images/geo-locations/hue-location.jpg'
import tphcmPict from '@/assets/images/geo-locations/tphcm-location.jpg'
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
  { name: 'Hà Nội', image: hanoiPict },
  { name: 'TP. Hồ Chí Minh', image: tphcmPict },
  { name: 'Đà Nẵng', image: danangPict },
  { name: 'Thừa Thiên Huế', image: huePict }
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
      {/* Trigger button */}
      <div
        className='flex items-center gap-2 cursor-pointer rounded-sm transition-colors hover:bg-brand-subtle'
        onClick={() => setIsOpen(true)}
      >
        <div className='flex h-8 w-8 items-center justify-center rounded-full bg-brand-subtle text-brand'>
          <MapPin size={18} />
        </div>
        <div className='flex flex-col text-sm max-w-45 sm:max-w-55'>
          <span className='font-bold leading-tight truncate text-text'>
            {loc.province}
          </span>
          <span
            className='text-xs leading-tight truncate text-text-subtle'
            title={loc.subDivision}
          >
            {loc.subDivision}
          </span>
        </div>
      </div>

      <Modal
        title={<div className='text-lg font-bold text-text'>Chọn Địa Điểm</div>}
        open={isOpen}
        onCancel={() => setIsOpen(false)}
        footer={null}
        width={700}
        centered
        className='location-modal'
      >
        <div className='py-4 space-y-6'>
          {/* Current location button */}
          <Button
            type='dashed'
            block
            size='large'
            icon={
              <Navigation
                size={18}
                className={
                  isLoadingLocation ? 'animate-bounce text-brand' : 'text-brand'
                }
              />
            }
            loading={isLoadingLocation}
            disabled={!!loc.isCurrentLocation || isLoadingLocation}
            className={`flex items-center justify-center font-semibold h-12 transition-all relative overflow-hidden ${
              isLoadingLocation
                ? 'border-brand/40 bg-brand-subtle text-brand'
                : loc.isCurrentLocation
                  ? 'text-text-subtle border-border  cursor-not-allowed'
                  : 'text-text-muted border-border hover:border-brand hover:text-brand  hover:bg-brand-subtle'
            }`}
            onClick={handleUseCurrentLocation}
          >
            {isLoadingLocation ? (
              <span>Đang xác định vị trí hiện tại...</span>
            ) : loc.isCurrentLocation ? (
              <span className='truncate px-2' title={loc.province}>
                Vị trí hiện tại: {loc.province}
              </span>
            ) : (
              'Sử dụng vị trí hiện tại của tôi'
            )}
          </Button>

          {/* Famous locations */}
          <section>
            <h3 className='text-sm font-semibold mb-3 uppercase tracking-wider text-brand'>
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

          {/* Province list */}
          <section>
            <div className='flex items-center justify-between mb-3'>
              <h3 className='text-sm font-semibold uppercase tracking-wider text-brand'>
                Danh sách Tỉnh/Thành
              </h3>
              <Input
                prefix={<Search size={16} className='text-text-subtle' />}
                placeholder='Tìm nhanh...'
                className='w-48'
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                allowClear
              />
            </div>

            {/* Alphabet filter */}
            <div className='flex flex-wrap gap-1 mb-4 p-2 rounded-sm bg-surface border border-border'>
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

            {/* Province grid */}
            <div className='grid grid-cols-2 sm:grid-cols-3 gap-2 max-h-64 overflow-y-auto pr-2 custom-scrollbar'>
              {filteredProvinces.length > 0 ? (
                filteredProvinces.map((p) => (
                  <div
                    key={p.province}
                    className={`cursor-pointer px-3 py-2 rounded-sm text-sm font-medium transition-colors ${
                      loc.province === p.province
                        ? 'bg-brand-subtle text-brand font-bold'
                        : 'text-text-muted hover:bg-brand-subtle/50 hover:text-brand'
                    }`}
                    onClick={() => handleSelectLocation(p)}
                  >
                    {p.province}
                  </div>
                ))
              ) : (
                <div className='col-span-full py-8 text-center text-sm text-text-subtle'>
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
        .custom-scrollbar { scrollbar-width: thin; scrollbar-color: var(--brand) var(--bg-subtle); }
        .custom-scrollbar::-webkit-scrollbar { display: block; width: 6px; }
        .custom-scrollbar::-webkit-scrollbar-track { background: var(--bg-subtle); border-radius: 4px; }
        .custom-scrollbar::-webkit-scrollbar-thumb { background: var(--brand); opacity: 0.3; border-radius: 4px; }
        .custom-scrollbar::-webkit-scrollbar-thumb:hover { opacity: 0.5; }
      `
        }}
      />
    </>
  )
}
