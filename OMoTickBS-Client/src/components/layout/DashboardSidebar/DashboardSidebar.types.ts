export interface LanguageOption {
  value: string
  label: string
  flag: string
}

export type ThemeMode = 'system' | 'dark' | 'light'

export interface DashboardSidebarFooterProps {
  email?: string | null
  fullName?: string | null
  onOpenNotifications: () => void
  onOpenOptions: () => void
}

export interface DashboardSidebarNotificationsModalProps {
  open: boolean
  onClose: () => void
}

export interface DashboardSidebarOptionsModalProps {
  language: string
  open: boolean
  themeMode: ThemeMode
  onChangeTheme: (value: ThemeMode) => void
  onOpenLanguageModal: () => void
  onClose: () => void
  onLogout: () => Promise<void>
}

export interface DashboardSidebarLanguageModalProps {
  language: string
  languageOptions: LanguageOption[]
  open: boolean
  onChangeLanguage: (value: string) => void
  onClose: () => void
}
