import { useParams, useNavigate } from 'react-router-dom'
import { ROUTES } from '@/constants/routes.constants'

export function ArtistDetailContainer() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()

  return (
    <div className='grid grid-cols-[1fr_min(100%,56rem)_1fr] py-12 px-4'>
      <div className='col-start-2 w-full'>
        <button
          onClick={() => navigate(ROUTES.HOME)}
          className='mb-8 font-medium text-brand transition-colors hover:opacity-80'
        >
          ← Về trang chủ
        </button>

        <div className='flex flex-col md:flex-row gap-8 items-start'>
          {/* Avatar placeholder */}
          <div
            className='w-48 h-48 md:w-64 md:h-64 rounded-full shrink-0 flex items-center justify-center text-2xl font-bold border-3 border-brand/30 text-brand'
            style={{
              background:
                'linear-gradient(135deg, var(--brand-subtle) 0%, rgba(14, 165, 233, 0.2) 100%)'
            }}
          >
            Avatar
          </div>

          <div className='flex-1 space-y-4'>
            <h1 className='text-4xl font-bold capitalize text-text tracking-tight'>
              {id?.replace('-', ' ')}
            </h1>
            <p className='text-lg text-text-subtle'>Diễn viên / Đạo diễn</p>

            {/* Bio section */}
            <div className='p-6 rounded-sm bg-surface border border-border'>
              <h3 className='font-semibold mb-2 text-text'>Tiểu sử</h3>
              <p className='leading-relaxed text-text-muted'>
                Đây là nội dung placeholder mô tả thông tin tiểu sử, sự nghiệp
                và các giải thưởng nổi bật của nghệ sĩ {id?.replace('-', ' ')}.
                Các thông tin thực tế sẽ được load từ API sau này.
              </p>
            </div>

            {/* Films section */}
            <div>
              <h3 className='font-semibold mb-4 mt-6 text-text'>
                Phim Đã Tham Gia
              </h3>
              <div className='grid grid-cols-2 md:grid-cols-3 gap-4'>
                {Array.from({ length: 3 }).map((_, i) => (
                  <div
                    key={i}
                    className='h-40 rounded-sm flex items-center justify-center font-medium text-sm bg-brand-subtle border border-brand/10 text-text-subtle'
                  >
                    Phim {i + 1}
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}
