import { InfiniteCarousel } from '@/components/shared/InfiniteCarousel/InfiniteCarousel'
import { useNavigate } from 'react-router-dom'
import { ROUTES } from '@/constants/routes.constants'
import { useLocationStore } from '@/store'

const FEATURED_MOVIES = Array.from({ length: 6 }).map((_, i) => (
  <div
    key={`featured-${i}`}
    className='h-64 w-full bg-blue-100 rounded-xl flex items-center justify-center font-bold text-blue-500 shadow-md'
  >
    Phim Nổi Bật {i + 1}
  </div>
))

const NEARBY_MOVIES = Array.from({ length: 4 }).map((_, i) => (
  <div
    key={`nearby-${i}`}
    className='h-48 bg-emerald-50 rounded-lg flex flex-col items-center justify-center p-4 border border-emerald-100 text-emerald-600'
  >
    <div className='w-full h-32 bg-emerald-200 rounded mb-2'></div>
    <span className='font-semibold text-sm'>Phim Gần Đây {i + 1}</span>
  </div>
))

const ONGOING_EVENTS = Array.from({ length: 3 }).map((_, i) => (
  <div
    key={`event-${i}`}
    className='h-32 bg-orange-50 rounded-lg flex items-center p-4 border border-orange-100 text-orange-600'
  >
    <div className='w-24 h-24 bg-orange-200 rounded-md mr-4 shrink-0'></div>
    <div>
      <h4 className='font-bold'>Sự kiện {i + 1}</h4>
      <p className='text-sm mt-1 text-orange-500/80'>
        Chi tiết sự kiện đang diễn ra với nhiều ưu đãi hấp dẫn.
      </p>
    </div>
  </div>
))

const ARTISTS = Array.from({ length: 10 }).map((_, i) => ({
  id: `artist-${i + 1}`,
  name: `Nghệ sĩ ${i + 1}`
}))

export function HomeView() {
  const navigate = useNavigate()
  const {
    location: { province, subDivision }
  } = useLocationStore()

  return (
    <div className='grid grid-cols-[1fr_min(100%,64rem)_1fr] gap-y-12 px-4 py-8 *:col-start-2'>
      {/* 1. Phim Nổi Bật Slider */}
      <section>
        <h2 className='text-2xl font-bold mb-4 text-gray-800'>Phim Nổi Bật</h2>
        <InfiniteCarousel items={FEATURED_MOVIES} itemWidth={300} gap={16} />
      </section>

      {/* 2. Top Phim Gần Bạn */}
      <section>
        <div className='flex justify-between items-end mb-4'>
          <h2 className='text-2xl font-bold text-gray-800'>Top Phim Gần Bạn</h2>
          <span className='text-sm text-blue-500 font-medium flex items-center cursor-pointer hover:underline'>
            Vị trí hiện tại:
            <strong className='ml-1'>{`${subDivision}, ${province}`}</strong>
          </span>
        </div>
        <div className='grid grid-cols-2 md:grid-cols-4 gap-4'>
          {NEARBY_MOVIES}
        </div>
      </section>

      {/* 3. Sự Kiện Đang Diễn Ra */}
      <section>
        <h2 className='text-2xl font-bold mb-4 text-gray-800'>
          Sự Kiện Đang Diễn Ra
        </h2>
        <div className='flex flex-col gap-4'>{ONGOING_EVENTS}</div>
      </section>

      {/* 4. Banner Cài App */}
      <section>
        <div className='w-full h-40 md:h-64 bg-linear-to-r from-purple-500 to-indigo-600 rounded-2xl flex items-center justify-center text-white shadow-lg p-6 relative overflow-hidden'>
          <div className='absolute -right-10 -top-10 w-48 h-48 bg-white/10 rounded-full blur-2xl'></div>
          <div className='absolute -left-10 -bottom-10 w-48 h-48 bg-white/10 rounded-full blur-2xl'></div>
          <div className='text-center z-10'>
            <h3 className='text-xl md:text-3xl font-extrabold mb-2'>
              Tải Ứng Dụng Ngay!
            </h3>
            <p className='text-white/80 md:text-lg mb-4'>
              Nhận ngay voucher 50K cho lần đặt vé đầu tiên trên App
            </p>
            <button className='bg-white text-indigo-600 px-6 py-2 rounded-full font-bold shadow hover:bg-gray-50 transition'>
              Cài Đặt App
            </button>
          </div>
        </div>
      </section>

      {/* 5. Nghệ Sĩ Nổi Bật Slider */}
      <section>
        <h2 className='text-2xl font-bold mb-4 text-gray-800'>
          Nghệ Sĩ Nổi Bật
        </h2>
        <InfiniteCarousel
          items={ARTISTS.map((artist) => (
            <div
              key={artist.id}
              className='flex flex-col items-center cursor-pointer group pointer-events-auto'
              onClick={() => navigate(ROUTES.ARTIST.DETAIL(artist.id))}
            >
              <div className='w-32 h-32 rounded-full bg-pink-100 border-4 border-white shadow-md group-hover:border-pink-200 transition-colors mb-3 flex items-center justify-center text-pink-400 font-bold'>
                Avatar
              </div>
              <span className='font-semibold text-gray-700 group-hover:text-pink-600 transition-colors'>
                {artist.name}
              </span>
            </div>
          ))}
          itemWidth={140}
          gap={24}
        />
      </section>
    </div>
  )
}
