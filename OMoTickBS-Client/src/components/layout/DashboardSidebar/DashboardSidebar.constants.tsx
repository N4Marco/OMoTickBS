import { Link } from 'react-router-dom'
import {
  Film,
  Building2,
  CalendarDays,
  FileText,
  Clapperboard,
  CheckSquare,
  Map,
  CreditCard
} from 'lucide-react'
import { ROUTES } from '@/constants/routes.constants'
import type { UserRole } from '@/types/auth.types'
import type { LanguageOption, ThemeMode } from './DashboardSidebar.types'

export type DashboardMenuItem = {
  key: string
  icon: React.ReactNode
  label: React.ReactNode
  children?: DashboardMenuItem[]
}

export const ROLE_LABELS: Record<UserRole, string> = {
  MEMBER: 'Thành viên',
  TICKET_STAFF: 'Nhân viên bán vé',
  CINEMA_MANAGER: 'Quản lý Rạp',
  BRAND_ADMIN: 'Quản lý Brand',
  SUPER_ADMIN: 'Super Admin'
}

export const LANGUAGE_OPTIONS: LanguageOption[] = [
  { value: 'vi', label: 'Vi', flag: 'VN' },
  { value: 'en', label: 'En', flag: 'GB' },
  { value: 'ja', label: 'Ja', flag: 'JP' },
  { value: 'ko', label: 'Ko', flag: 'KR' }
]

export const THEME_OPTIONS: Array<{ value: ThemeMode; label: string }> = [
  { value: 'system', label: 'System' },
  { value: 'dark', label: 'Dark' },
  { value: 'light', label: 'Light' }
]

export const buildNavItems = (
  role: UserRole | undefined
): DashboardMenuItem[] => {
  const posItems: DashboardMenuItem[] = [
    {
      key: ROUTES.MANAGE.POS,
      icon: <CreditCard size={16} />,
      label: <Link to={ROUTES.MANAGE.POS}>POS bán vé</Link>
    }
  ]

  const cinemaOpsItems: DashboardMenuItem[] = [
    {
      key: ROUTES.MANAGE.SCREENINGS,
      icon: <Clapperboard size={16} />,
      label: <Link to={ROUTES.MANAGE.SCREENINGS}>Suất chiếu</Link>
    },
    {
      key: ROUTES.MANAGE.ROOMS,
      icon: <Map size={16} />,
      label: <Link to={ROUTES.MANAGE.ROOMS}>Phòng chiếu</Link>
    },
    {
      key: ROUTES.MANAGE.EVENTS,
      icon: <CalendarDays size={16} />,
      label: <Link to={ROUTES.MANAGE.EVENTS}>Sự kiện</Link>
    }
  ]

  const brandItems: DashboardMenuItem[] = [
    {
      key: ROUTES.MANAGE.CINEMAS,
      icon: <Building2 size={16} />,
      label: <Link to={ROUTES.MANAGE.CINEMAS}>Chi nhánh rạp</Link>
    },
    {
      key: ROUTES.MANAGE.MOVIES,
      icon: <Film size={16} />,
      label: <Link to={ROUTES.MANAGE.MOVIES}>Phim brand</Link>
    },
    {
      key: ROUTES.MANAGE.KYB,
      icon: <FileText size={16} />,
      label: <Link to={ROUTES.MANAGE.KYB}>Hồ sơ / KYB</Link>
    }
  ]

  const adminItems: DashboardMenuItem[] = [
    {
      key: ROUTES.ADMIN.BRANDS,
      icon: <CheckSquare size={16} />,
      label: <Link to={ROUTES.ADMIN.BRANDS}>Duyệt Brand</Link>
    },
    {
      key: ROUTES.ADMIN.KYB,
      icon: <CheckSquare size={16} />,
      label: <Link to={ROUTES.ADMIN.KYB}>Duyệt KYB</Link>
    },
    {
      key: ROUTES.ADMIN.MOVIES,
      icon: <Film size={16} />,
      label: <Link to={ROUTES.ADMIN.MOVIES}>Quản lý Phim</Link>
    }
  ]

  if (role === 'TICKET_STAFF') {
    return posItems
  }

  if (role === 'CINEMA_MANAGER') {
    return [...posItems, ...cinemaOpsItems]
  }

  if (role === 'BRAND_ADMIN') {
    return [...brandItems, ...cinemaOpsItems]
  }

  if (role === 'SUPER_ADMIN') {
    return [...adminItems, ...brandItems, ...cinemaOpsItems]
  }

  return []
}
