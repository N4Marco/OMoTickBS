import { useParams, useNavigate } from 'react-router-dom'
import { ROUTES } from '@/constants/routes.constants'

export function ArtistDetailView() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()

  return (
    <div className='grid grid-cols-[1fr_min(100%,56rem)_1fr] py-12 px-4'>
      <div className='col-start-2 w-full'>
        <button
          onClick={() => navigate(ROUTES.HOME)}
          className='mb-8 text-blue-500 hover:underline font-medium'
        >
          &larr; Về trang chủ
        </button>

        <div className='flex flex-col md:flex-row gap-8 items-start'>
          <div className='w-48 h-48 md:w-64 md:h-64 bg-pink-100 rounded-full flex-shrink-0 border-4 border-white shadow-lg flex items-center justify-center text-pink-400 font-bold text-2xl'>
            Avatar
          </div>

          <div className='flex-1 space-y-4'>
            <h1 className='text-4xl font-extrabold text-gray-900 capitalize'>
              {id?.replace('-', ' ')}
            </h1>
            <p className='text-gray-500 text-lg'>Diễn viên / Đạo diễn</p>
            <div className='bg-gray-50 p-6 rounded-xl border border-gray-100'>
              <h3 className='font-semibold text-gray-800 mb-2'>Tiểu sử</h3>
              <p className='text-gray-600 leading-relaxed'>
                Đây là nội dung placeholder mô tả thông tin tiểu sử, sự nghiệp
                và các giải thưởng nổi bật của nghệ sĩ {id?.replace('-', ' ')}.
                Các thông tin thực tế sẽ được load từ API sau này.
              </p>
            </div>

            <div>
              <h3 className='font-semibold text-gray-800 mb-4 mt-6'>
                Phim Đã Tham Gia
              </h3>
              <div className='grid grid-cols-2 md:grid-cols-3 gap-4'>
                {Array.from({ length: 3 }).map((_, i) => (
                  <div
                    key={i}
                    className='h-40 bg-indigo-50 rounded-lg flex items-center justify-center border border-indigo-100 text-indigo-400 font-medium text-sm'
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
