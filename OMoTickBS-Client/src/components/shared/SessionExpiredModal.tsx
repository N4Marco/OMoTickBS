import { Modal } from 'antd'
import { LogIn, Clock } from 'lucide-react'
import { useAuthStore, selectSessionExpired } from '@/store/auth.store'

export default function SessionExpiredModal() {
  const sessionExpired = useAuthStore(selectSessionExpired)

  const handleOk = () => {
    // Reset state và bật AuthModal
    useAuthStore.getState().setSessionExpired(false)
    useAuthStore.getState().setAuthModalOpen(true)
  }

  return (
    <Modal
      open={sessionExpired === true}
      closable={false}
      keyboard={false}
      mask={{ closable: false }}
      footer={null}
      width={420}
      centered
    >
      <div className='flex flex-col items-center text-center py-4 px-2 gap-5 text-text'>
        <div className='flex h-16 w-16 items-center justify-center rounded-sm border border-brand/20 shadow-xs'>
          <Clock className='h-8 w-8 text-brand' />
        </div>
        <div className='space-y-2'>
          <h2 className='text-lg font-bold text-text'>
            Phiên đăng nhập đã hết hạn
          </h2>
          <p className='text-sm leading-relaxed max-w-xs text-text-muted'>
            Để bảo mật tài khoản, phiên làm việc của bạn đã hết hạn. Vui lòng
            đăng nhập lại để tiếp tục.
          </p>
        </div>
        <button
          onClick={handleOk}
          className='w-full flex items-center justify-center gap-2 font-semibold text-sm px-6 py-2.5 rounded-sm bg-surface text-brand border border-brand hover:opacity-85 active:opacity-75 transition-opacity cursor-pointer'
        >
          <LogIn className='h-4 w-4' />
          Đăng nhập lại
        </button>
      </div>
    </Modal>
  )
}
