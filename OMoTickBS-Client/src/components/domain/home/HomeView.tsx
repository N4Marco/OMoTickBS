import { InfiniteCarousel } from '@/components/shared/InfiniteCarousel/InfiniteCarousel'
import { useNavigate } from 'react-router-dom'
import { ROUTES } from '@/constants/routes.constants'
import { useLocationStore } from '@/store/location.store'
import type { ReactNode } from 'react'

// ─── Mock data placeholders ─────────────────────────────────────────────────
const FEATURED_MOVIES = Array.from({ length: 6 }).map((_, i) => (
  <div
    key={`featured-${i}`}
    className='relative h-64 w-full overflow-hidden rounded-sm bg-surface border border-border shadow-sm'
  >
    {/* Gradient shimmer placeholder */}
    <div className='absolute inset-0 bg-linear-to-br from-brand-subtle to-tertiary-subtle' />
    <div className='absolute inset-0 flex flex-col items-center justify-end p-4'>
      <div className='mb-2 h-2 w-3/4 rounded-full bg-neutral-200' />
      <div className='h-2 w-1/2 rounded-full bg-neutral-100' />
    </div>
    <div className='absolute top-3 right-3 rounded-full bg-brand-subtle px-2 py-0.5 text-xs font-semibold text-brand border border-brand/20'>
      Phim {i + 1}
    </div>
  </div>
))

const NEARBY_MOVIES = Array.from({ length: 4 }).map((_, i) => (
  <div
    key={`nearby-${i}`}
    className='group relative overflow-hidden rounded-sm bg-surface border border-border shadow-sm transition-transform hover:-translate-y-1'
  >
    {/* Movie poster placeholder */}
    <div className='h-44 w-full bg-linear-to-br from-brand-subtle to-tertiary-subtle' />
    <div className='p-3'>
      <div className='h-2 w-3/4 rounded-full mb-1.5 bg-neutral-200' />
      <div className='h-2 w-1/2 rounded-full bg-neutral-100' />
    </div>
    <div className='absolute inset-0 rounded-sm bg-brand-subtle border border-brand/20 opacity-0 transition-opacity group-hover:opacity-100' />
  </div>
))

const ONGOING_EVENTS = Array.from({ length: 3 }).map((_, i) => (
  <div
    key={`event-${i}`}
    className='group flex items-center gap-4 rounded-sm bg-surface border border-border shadow-sm p-4 transition-all hover:-translate-y-0.5'
  >
    <div className='h-20 w-20 shrink-0 rounded-sm bg-linear-to-br from-tertiary-subtle to-brand-subtle border border-tertiary-subtle' />
    <div className='flex-1 min-w-0'>
      <h4 className='font-semibold truncate text-text'>Sự kiện {i + 1}</h4>
      <p className='mt-1 text-sm leading-relaxed text-text-muted'>
        Chi tiết sự kiện đang diễn ra với nhiều ưu đãi hấp dẫn.
      </p>
      <span className='mt-2 inline-block rounded-full bg-tertiary-subtle px-2 py-0.5 text-xs font-medium text-tertiary border border-tertiary-subtle'>
        Đang diễn ra
      </span>
    </div>
  </div>
))

const ARTISTS = Array.from({ length: 10 }).map((_, i) => ({
  id: `artist-${i + 1}`,
  name: `Nghệ sĩ ${i + 1}`
}))

// ─── Section header component ────────────────────────────────────────────────
function SectionTitle({ children }: { children: ReactNode }) {
  return (
    <h2 className='text-xl font-semibold tracking-tight text-text'>
      {children}
    </h2>
  )
}

// ─── Main view ────────────────────────────────────────────────────────────────
export function HomeView() {
  const navigate = useNavigate()
  const {
    location: { province, subDivision }
  } = useLocationStore()

  return (
    <div className='grid grid-cols-[1fr_min(100%,64rem)_1fr] gap-y-10 px-4 py-8 *:col-start-2'>
      {/* 1. Phim Nổi Bật */}
      <section className='space-y-4'>
        <SectionTitle>Phim Nổi Bật</SectionTitle>
        <InfiniteCarousel items={FEATURED_MOVIES} itemWidth={300} gap={16} />
      </section>

      {/* 2. Top Phim Gần Bạn */}
      <section className='space-y-4'>
        <div className='flex items-end justify-between'>
          <SectionTitle>Top Phim Gần Bạn</SectionTitle>
          <span className='flex items-center gap-1 text-sm font-medium cursor-pointer text-brand transition-opacity hover:opacity-80'>
            📍
            <strong>{`${subDivision}, ${province}`}</strong>
          </span>
        </div>
        <div className='grid grid-cols-2 gap-4 md:grid-cols-4'>
          {NEARBY_MOVIES}
        </div>
      </section>

      {/* 3. Sự Kiện Đang Diễn Ra */}
      <section className='space-y-4'>
        <SectionTitle>Sự Kiện Đang Diễn Ra</SectionTitle>
        <div className='flex flex-col gap-3'>{ONGOING_EVENTS}</div>
      </section>

      {/* 4. Banner Cài App — Glacier style */}
      <section>
        <div className='relative w-full overflow-hidden rounded-sm bg-linear-to-br from-brand-subtle via-surface to-tertiary-subtle border border-border px-8 py-12 text-center shadow-sm'>
          {/* Glow orbs */}
          <div className='pointer-events-none absolute -top-16 -right-16 h-48 w-48 rounded-full bg-brand-subtle blur-3xl' />
          <div className='pointer-events-none absolute -bottom-16 -left-16 h-48 w-48 rounded-full bg-tertiary-subtle blur-3xl' />

          <div className='relative z-10'>
            <h3 className='text-2xl font-semibold tracking-tight text-text md:text-3xl'>
              Tải Ứng Dụng Ngay
            </h3>
            <p className='mt-2 text-sm text-text-muted md:text-base'>
              Nhận ngay voucher 50K cho lần đặt vé đầu tiên trên App
            </p>
            <button className='mt-6 rounded-sm bg-brand-subtle px-6 py-2.5 text-sm font-semibold text-brand border border-brand/20 transition-all hover:bg-brand/10'>
              Cài đặt App
            </button>
          </div>
        </div>
      </section>

      {/* 5. Nghệ Sĩ Nổi Bật */}
      <section className='space-y-4'>
        <SectionTitle>Nghệ Sĩ Nổi Bật</SectionTitle>
        <InfiniteCarousel
          items={ARTISTS.map((artist) => (
            <div
              key={artist.id}
              className='group flex cursor-pointer flex-col items-center pointer-events-auto'
              onClick={() => navigate(ROUTES.ARTIST.DETAIL(artist.id))}
            >
              <div className='mb-3 h-28 w-28 rounded-full bg-linear-to-br from-tertiary-subtle to-brand-subtle border-2 border-tertiary-subtle transition-all group-hover:scale-105 group-hover:border-tertiary shadow-sm' />
              <span className='text-sm font-medium text-text-muted transition-colors group-hover:text-brand'>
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
