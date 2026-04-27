import { Modal } from 'antd'
import { Bell } from 'lucide-react'
import type { DashboardSidebarNotificationsModalProps } from './DashboardSidebar.types'

export function DashboardSidebarNotificationsModal({
  open,
  onClose
}: DashboardSidebarNotificationsModalProps) {
  return (
    <Modal
      open={open}
      onCancel={onClose}
      footer={null}
      title='Notifications'
      centered
      width={420}
    >
      <div className='space-y-3 pt-2'>
        <div className='rounded-2xl border border-neutral-200 bg-neutral-50 p-4'>
          <div className='mb-2 flex items-center gap-3'>
            <div className='flex h-10 w-10 items-center justify-center rounded-full bg-blue-100 text-blue-600'>
              <Bell size={18} />
            </div>
            <div>
              <p className='text-sm font-semibold text-neutral-800'>
                No new notifications
              </p>
              <p className='text-xs text-neutral-500'>
                Updates and alerts will appear here.
              </p>
            </div>
          </div>
        </div>
      </div>
    </Modal>
  )
}
