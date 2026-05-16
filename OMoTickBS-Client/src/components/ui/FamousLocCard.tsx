import type { Location } from '@/types/location.types'
import { CheckCircle2 } from 'lucide-react'

interface Props {
  loc: Location
  locImage: string
  active: boolean
  onSelect: (loc: Location) => void
}

export const FamousLocCard = ({ loc, locImage, active, onSelect }: Props) => (
  <div
    className={`relative cursor-pointer rounded-xl overflow-hidden border-2 transition-all ${
      active ? 'border-blue-500' : 'border-transparent'
    }`}
    onClick={() => onSelect(loc)}
  >
    <img
      src={locImage}
      alt={loc.province}
      className='w-full aspect-square object-cover'
    />
    <div className='absolute inset-0 bg-linear-to-t from-black/70 to-transparent' />
    <span className='absolute bottom-2 left-2 text-white text-xs font-bold'>
      {loc.province}
    </span>
    {active && (
      <CheckCircle2
        className='absolute top-2 right-2 text-blue-500'
        size={16}
      />
    )}
  </div>
)
