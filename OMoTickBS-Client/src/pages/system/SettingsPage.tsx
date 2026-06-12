import { useState } from 'react'
import { useAuth } from '@/components/domain/auth/hooks/useAuth'
import { Typography } from 'antd'
import { ManagerProfileContainer } from '@/components/domain/user/profile/manager/ManagerProfileContainer'

const { Title, Text } = Typography

export default function SettingsPage() {
  const { role } = useAuth()
  const isSuperAdmin = role === 'SUPER_ADMIN'

  type TabKey = 'profile' | 'preferences' | 'appearance'

  const [activeTab, setActiveTab] = useState<TabKey>(
    isSuperAdmin ? 'preferences' : 'profile'
  )

  const tabs = [
    ...(isSuperAdmin
      ? []
      : [
          {
            key: 'profile' as TabKey,
            label: 'Hồ sơ quản trị'
          }
        ]),
    { key: 'preferences' as TabKey, label: 'Preferences' },
    { key: 'appearance' as TabKey, label: 'Appearance' }
  ]

  return (
    <div className='mx-auto space-y-2 py-2 px-8'>
      <div>
        <Title level={3} className='!m-0 text-text'>
          Cài đặt
        </Title>
        <p className='text-text-muted mt-1'>
          Quản lý cài đặt tài khoản và tùy chọn của bạn.
        </p>
      </div>

      <div className='flex gap-2 p-1  border border-border rounded-sm w-fit'>
        {tabs.map((tab) => (
          <button
            key={tab.key}
            onClick={() => setActiveTab(tab.key)}
            className={`cursor-pointer px-4 py-1 text-sm font-medium rounded-sm transition-colors ${
              activeTab === tab.key
                ? 'bg-bg text-text shadow-sm'
                : 'text-text-muted hover:text-text hover:bg-bg/50'
            }`}
          >
            {tab.label}
          </button>
        ))}
      </div>

      <div className='w-full'>
        {activeTab === 'profile' && !isSuperAdmin && (
          <ManagerProfileContainer />
        )}
        {activeTab === 'preferences' && (
          <div className='flex h-64 w-full items-center justify-center rounded-sm border border-dashed border-border '>
            <div className='text-center'>
              <Title level={4} className='!m-0 text-text'>
                Preferences
              </Title>
              <Text className='text-text-muted mt-2'>
                Page under construction.
              </Text>
            </div>
          </div>
        )}
        {activeTab === 'appearance' && (
          <div className='flex h-64 w-full items-center justify-center rounded-sm border border-dashed border-border '>
            <div className='text-center'>
              <Title level={4} className='!m-0 text-text'>
                Appearance
              </Title>
              <Text className='text-text-muted mt-2'>
                Page under construction.
              </Text>
            </div>
          </div>
        )}
      </div>
    </div>
  )
}
