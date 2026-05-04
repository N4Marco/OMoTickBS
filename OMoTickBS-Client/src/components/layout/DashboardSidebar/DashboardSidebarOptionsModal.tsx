import { Modal } from 'antd'
import {
  CircleHelp,
  House,
  IdCard,
  Languages,
  LogOut,
  MessageSquareMore,
  Palette
} from 'lucide-react'
import { THEME_OPTIONS } from './DashboardSidebar.constants'
import type { DashboardSidebarOptionsModalProps } from './DashboardSidebar.types'

const optionRowClass =
  'flex w-full items-center gap-3 rounded-xl px-3 py-2 text-left transition hover:bg-neutral-50'

export function DashboardSidebarOptionsModal({
  language,
  open,
  themeMode,
  onChangeTheme,
  onOpenLanguageModal,
  onClose,
  onLogout
}: DashboardSidebarOptionsModalProps) {
  return (
    <Modal
      open={open}
      onCancel={onClose}
      footer={null}
      title='Tùy chọn'
      centered
      width={440}
    >
      <div className='space-y-5 pt-2'>
        <section className='space-y-1'>
          <p className='px-3 text-xs font-semibold uppercase tracking-[0.16em] text-neutral-400'>
            Thông tin cá nhân
          </p>
          <button type='button' className={optionRowClass}>
            <House size={18} className='text-neutral-500' />
            <span className='flex-1 text-sm font-medium text-neutral-700'>
              Trang cá nhân
            </span>
          </button>
          <button type='button' className={optionRowClass}>
            <IdCard size={18} className='text-neutral-500' />
            <span className='flex-1 text-sm font-medium text-neutral-700'>
              Quản lý thông tin
            </span>
          </button>
        </section>

        <section className='space-y-1'>
          <p className='px-3 text-xs font-semibold uppercase tracking-[0.16em] text-neutral-400'>
            Cài đặt hệ thống
          </p>
          <div className={optionRowClass}>
            <Palette size={18} className='text-neutral-500' />
            <span className='flex-1 text-sm font-medium text-neutral-700'>
              Giao diện
            </span>
            <div className='flex items-center rounded-full bg-neutral-100 p-1'>
              {THEME_OPTIONS.map((option) => (
                <button
                  key={option.value}
                  type='button'
                  onClick={() => onChangeTheme(option.value)}
                  className={`rounded-full px-3 py-1 text-xs font-medium transition ${
                    themeMode === option.value
                      ? 'bg-white text-blue-600 shadow-sm'
                      : 'text-neutral-500 hover:text-neutral-700'
                  }`}
                >
                  {option.label}
                </button>
              ))}
            </div>
          </div>

          <div className={optionRowClass}>
            <Languages size={18} className='text-neutral-500' />
            <span className='flex-1 text-sm font-medium text-neutral-700'>
              Ngôn ngữ
            </span>
            <button
              type='button'
              onClick={onOpenLanguageModal}
              className='rounded-full border border-neutral-200 px-3 py-1 text-xs font-medium text-neutral-700 transition hover:border-blue-200 hover:bg-blue-50 hover:text-blue-600'
            >
              {language.toUpperCase()}
            </button>
          </div>
          <p className='px-3 text-xs text-neutral-400'>
            Hệ thống hiện đang hiển thị hoàn toàn bằng tiếng Việt. Các thiết lập
            dưới đây hiện chưa áp dụng.
          </p>
        </section>

        <section className='space-y-1 border-t border-neutral-100 pt-4'>
          <button type='button' className={optionRowClass}>
            <CircleHelp size={18} className='text-neutral-500' />
            <span className='flex-1 text-sm font-medium text-neutral-700'>
              Trợ giúp
            </span>
          </button>
          <button type='button' className={optionRowClass}>
            <MessageSquareMore size={18} className='text-neutral-500' />
            <span className='flex-1 text-sm font-medium text-neutral-700'>
              Góp ý
            </span>
          </button>
          <button
            type='button'
            onClick={() => void onLogout()}
            className={`${optionRowClass} text-red-500 hover:bg-red-50`}
          >
            <LogOut size={18} className='text-red-500' />
            <span className='flex-1 text-sm font-medium'>Đăng xuất</span>
          </button>
        </section>
      </div>
    </Modal>
  )
}
