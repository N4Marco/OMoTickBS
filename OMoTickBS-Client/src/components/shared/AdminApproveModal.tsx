import { Modal, Button } from 'antd'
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
          <Button
            type='default'
            onClick={onCancel}
            className='rounded-sm shadow-lg'
          >
            Hủy
          </Button>
          <Button
            type='primary'
            onClick={onSubmit}
            loading={isApproving}
            className='rounded-sm shadow-lg'
          >
            {!isApproving && <Check className='w-4 h-4 mr-1.5' />}
            Xác nhận phê duyệt
          </Button>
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
