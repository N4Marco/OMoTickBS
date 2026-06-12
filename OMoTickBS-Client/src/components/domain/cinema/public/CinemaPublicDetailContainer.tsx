import { ArrowLeft } from 'lucide-react'
import { Button } from 'antd'
import { useNavigate } from 'react-router-dom'
import { ROUTES } from '@/constants/routes.constants'

export default function CinemaPublicDetailContainer() {
  const navigate = useNavigate()

  return (
    <div className='min-h-[calc(100vh-64px)] bg-bg px-4 py-12'>
      <div className='max-w-4xl mx-auto'>
        <Button
          type='link'
          icon={<ArrowLeft className='h-4 w-4' />}
          onClick={() => navigate(ROUTES.CINEMAS.LIST)}
          className='mb-6 flex items-center gap-1 text-text-muted hover:text-brand p-0 cursor-pointer'
        >
          Quay lại danh sách rạp
        </Button>
        <div className='bg-surface border border-border rounded-sm p-8 text-center shadow-sm'>
          <h2 className='text-2xl font-bold text-brand mb-2 font-display'>
            Chi tiết rạp chiếu phim
          </h2>
          <p className='text-text-muted max-w-md mx-auto'>
            Trang chi tiết lịch chiếu và thông tin rạp đang được phát triển. Vui
            lòng quay lại sau!
          </p>
        </div>
      </div>
    </div>
  )
}
