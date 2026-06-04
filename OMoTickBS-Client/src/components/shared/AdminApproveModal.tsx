import { Modal, Spin } from 'antd'
import { Check } from 'lucide-react'

interface AdminApproveModalProps {
  open: boolean
  onCancel: () => void
  onSubmit: () => Promise<void>
  isApproving: boolean
  title: string
  description: string | React.ReactNode
}

export const AdminApproveModal = ({
  open,
  onCancel,
  onSubmit,
  isApproving,
  title,
  description
}: AdminApproveModalProps) => {
  return (
    <Modal
      title={
        <div className='flex items-center gap-2 border-b border-border pb-3 font-bold text-text'>
          <Check className='h-5 w-5 text-brand' />
          {title}
        </div>
      }
      open={open}
      onCancel={onCancel}
      footer={
        <div className='flex justify-end gap-3 pt-4 border-t border-border'>
          <button
            type='button'
            onClick={onCancel}
            className='btn-secondary rounded-sm px-6 py-2 shadow-lg'
          >
            Hủy
          </button>
          <button
            type='button'
            onClick={onSubmit}
            disabled={isApproving}
            className='btn-primary rounded-sm px-6 py-2 shadow-lg'
          >
            {isApproving ? (
              <Spin size='small' className='text-white mr-1.5' />
            ) : (
              <Check className='w-4 h-4' />
            )}
            Xác nhận phê duyệt
          </button>
        </div>
      }
      className='max-w-md'
    >
      <div className='py-2'>
        <p className='text-sm text-text leading-relaxed'>{description}</p>
      </div>
    </Modal>
  )
}
