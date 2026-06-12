import { Modal, Input, Button } from 'antd'
import { AlertCircle } from 'lucide-react'
import { useState } from 'react'

const { TextArea } = Input

interface AdminRejectModalProps {
  open: boolean
  onCancel: () => void
  onSubmit: (reason: string) => Promise<void>
  isRejecting: boolean
  title: string
  description: string
  presets: string[]
}

export const AdminRejectModal = ({
  open,
  onCancel,
  onSubmit,
  isRejecting,
  title,
  description,
  presets
}: AdminRejectModalProps) => {
  const [rejectReason, setRejectReason] = useState('')

  const handleSubmit = async () => {
    await onSubmit(rejectReason)
  }

  return (
    <Modal
      title={
        <div className='flex items-center gap-2 border-b border-border pb-3 font-bold text-text'>
          <AlertCircle className='h-5 w-5 text-error-500' />
          {title}
        </div>
      }
      open={open}
      onCancel={onCancel}
      afterClose={() => setRejectReason('')}
      footer={null}
      className='glacier-modal max-w-md'
    >
      <div className='py-4 space-y-4'>
        <p className='text-sm text-text-muted leading-relaxed'>{description}</p>

        <div>
          <span className='block text-xs font-bold text-text-subtle uppercase tracking-wider mb-2'>
            Lý do mẫu nhanh
          </span>
          <div className='flex flex-wrap gap-2'>
            {presets.map((preset, idx) => (
              <button
                key={idx}
                type='button'
                onClick={() => setRejectReason(preset)}
                className='text-left text-xs border border-border-strong hover:text-brand rounded-sm p-2 transition-colors leading-relaxed text-text-muted cursor-pointer'
              >
                {preset}
              </button>
            ))}
          </div>
        </div>

        <TextArea
          rows={3}
          value={rejectReason}
          onChange={(e) => setRejectReason(e.target.value)}
          placeholder='Nhập chi tiết lý do từ chối...'
          className='rounded-sm focus:border-brand bg-bg text-text border-border mb-4'
        />

        <div className='flex justify-end gap-3 pt-4 border-t border-border mt-4'>
          <Button
            type='default'
            onClick={onCancel}
            className='rounded-sm shadow-lg'
          >
            Hủy
          </Button>
          <Button
            type='primary'
            danger
            onClick={handleSubmit}
            disabled={!rejectReason.trim()}
            loading={isRejecting}
            className='rounded-sm shadow-lg'
          >
            Xác nhận từ chối
          </Button>
        </div>
      </div>
    </Modal>
  )
}
