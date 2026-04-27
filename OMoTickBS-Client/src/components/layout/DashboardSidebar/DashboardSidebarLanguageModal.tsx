import { Modal } from 'antd'
import { Check, Languages } from 'lucide-react'
import type { DashboardSidebarLanguageModalProps } from './DashboardSidebar.types'

export function DashboardSidebarLanguageModal({
  language,
  languageOptions,
  open,
  onChangeLanguage,
  onClose
}: DashboardSidebarLanguageModalProps) {
  return (
    <Modal
      open={open}
      onCancel={onClose}
      footer={null}
      title='Chọn ngôn ngữ'
      closable={false}
      mask={false}
      width={300}
      centered
      zIndex={1100}
      wrapClassName='[&_.ant-modal]:pb-0'
    >
      <div className='space-y-2 pt-2'>
        {languageOptions.map((option) => (
          <button
            key={option.value}
            type='button'
            onClick={() => {
              onChangeLanguage(option.value)
              onClose()
            }}
            className='flex w-full items-center gap-3 rounded-xl px-3 py-2 text-left transition hover:bg-neutral-50'
          >
            <span className='flex h-8 w-8 items-center justify-center rounded-full bg-neutral-100 text-xs font-semibold text-neutral-700'>
              {option.flag}
            </span>
            <div className='flex-1'>
              <p className='text-sm font-medium text-neutral-800'>
                {option.label}
              </p>
              <p className='text-xs text-neutral-400'>Chưa áp dụng</p>
            </div>
            {language === option.value ? (
              <Check size={16} className='text-blue-600' />
            ) : null}
          </button>
        ))}

        <div className='rounded-xl border border-neutral-200 bg-neutral-50 p-3 text-xs text-neutral-500'>
          <div className='mb-1 flex items-center gap-2 text-neutral-700'>
            <Languages size={14} />
            <span className='font-medium'>Ngôn ngữ hệ thống hiện tại</span>
          </div>
          <p>
            Toàn bộ giao diện đang hiển thị bằng tiếng Việt. Thiết lập này chưa
            được áp dụng.
          </p>
        </div>
      </div>
    </Modal>
  )
}
