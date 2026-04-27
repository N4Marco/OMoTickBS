import { Tooltip } from 'antd'
import { Bell, Ellipsis } from 'lucide-react'
import type { DashboardSidebarFooterProps } from './DashboardSidebar.types'

export function DashboardSidebarFooter({
  email,
  fullName,
  onOpenNotifications,
  onOpenOptions
}: DashboardSidebarFooterProps) {
  return (
    <div className='mt-auto border-t border-neutral-200 p-4'>
      <div className='flex items-center gap-2'>
        <div className='flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-blue-100 text-xs font-semibold text-blue-700'>
          {fullName?.charAt(0).toUpperCase() ?? '?'}
        </div>
        <div className='min-w-0 flex-1'>
          <p className='truncate text-sm font-medium leading-tight text-gray-800'>
            {fullName}
          </p>
          <p className='truncate text-xs text-gray-400'>{email}</p>
        </div>
        <div className='flex items-center gap-2'>
          <Tooltip title='Options' placement='top'>
            <button
              type='button'
              onClick={onOpenOptions}
              aria-label='Open options'
              className='cursor-pointer flex h-8 w-8 items-center justify-center rounded-full border border-neutral-200 bg-white text-neutral-600 transition hover:border-blue-200 hover:bg-blue-50 hover:text-blue-600'
            >
              <Ellipsis size={12} />
            </button>
          </Tooltip>
          <Tooltip title='Notifications' placement='top'>
            <button
              type='button'
              onClick={onOpenNotifications}
              aria-label='Open notifications'
              className='cursor-pointer flex h-8 w-8 items-center justify-center rounded-full border border-neutral-200 bg-white text-neutral-600 transition hover:border-blue-200 hover:bg-blue-50 hover:text-blue-600'
            >
              <Bell size={12} />
            </button>
          </Tooltip>
        </div>
      </div>
    </div>
  )
}
