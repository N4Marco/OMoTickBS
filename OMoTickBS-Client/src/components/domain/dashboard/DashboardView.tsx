import { useNavigate, useNavigation } from 'react-router-dom'
import { Card, Col, Row, Skeleton, Typography } from 'antd'
import {
  Building2,
  CalendarDays,
  CheckSquare,
  Clapperboard,
  FileText,
  Film,
  Map,
  PlusCircle,
  CreditCard
} from 'lucide-react'
import { useAuthStore, selectUser, selectUserRole } from '@/store'
import { ROUTES } from '@/constants/routes.constants'
import type { UserRole } from '@/types/auth.types'

const { Title, Text } = Typography

const ROLE_LABEL: Record<UserRole, string> = {
  MEMBER: 'Thành viên',
  TICKET_STAFF: 'Nhân viên bán vé',
  CINEMA_MANAGER: 'Quản lý Rạp',
  BRAND_ADMIN: 'Quản lý Thương hiệu',
  SUPER_ADMIN: 'Super Admin'
}

const ROLE_BADGE: Record<UserRole, string> = {
  MEMBER: 'bg-gray-100 text-gray-600',
  TICKET_STAFF: 'bg-emerald-50 text-emerald-700',
  CINEMA_MANAGER: 'bg-purple-50 text-purple-700',
  BRAND_ADMIN: 'bg-blue-50 text-blue-700',
  SUPER_ADMIN: 'bg-red-50 text-red-600'
}

interface ActionCard {
  title: string
  description: string
  icon: React.ReactNode
  path: string
  iconBg: string
  iconColor: string
}

const POS_CARD: ActionCard = {
  title: 'POS bán vé',
  description: 'Mở màn hình bán vé tại quầy cho nhân viên rạp',
  icon: <CreditCard size={20} />,
  path: ROUTES.MANAGE.POS,
  iconBg: 'bg-emerald-50',
  iconColor: 'text-emerald-600'
}

const ROLE_CARDS: Record<UserRole, ActionCard[]> = {
  MEMBER: [
    {
      title: 'Đăng ký thương hiệu',
      description: 'Nộp hồ sơ để trở thành đối tác chuỗi rạp chiếu phim',
      icon: <PlusCircle size={20} />,
      path: ROUTES.MANAGE.BRAND_ONBOARDING,
      iconBg: 'bg-blue-50',
      iconColor: 'text-blue-600'
    }
  ],
  TICKET_STAFF: [POS_CARD],
  CINEMA_MANAGER: [
    POS_CARD,
    {
      title: 'Suất chiếu',
      description: 'Quản lý lịch chiếu phim tại rạp',
      icon: <Clapperboard size={20} />,
      path: ROUTES.MANAGE.SCREENINGS,
      iconBg: 'bg-purple-50',
      iconColor: 'text-purple-600'
    },
    {
      title: 'Phòng chiếu',
      description: 'Cấu hình phòng chiếu và sơ đồ ghế ngồi',
      icon: <Map size={20} />,
      path: ROUTES.MANAGE.ROOMS,
      iconBg: 'bg-teal-50',
      iconColor: 'text-teal-600'
    },
    {
      title: 'Sự kiện',
      description: 'Tạo và quản lý các sự kiện đặc biệt',
      icon: <CalendarDays size={20} />,
      path: ROUTES.MANAGE.EVENTS,
      iconBg: 'bg-orange-50',
      iconColor: 'text-orange-600'
    }
  ],
  BRAND_ADMIN: [
    {
      title: 'Chi nhánh rạp',
      description: 'Quản lý toàn bộ hệ thống rạp của thương hiệu',
      icon: <Building2 size={20} />,
      path: ROUTES.MANAGE.CINEMAS,
      iconBg: 'bg-blue-50',
      iconColor: 'text-blue-600'
    },
    {
      title: 'Phân phối phim',
      description: 'Chọn và phân phối phim cho các rạp trong hệ thống',
      icon: <Film size={20} />,
      path: ROUTES.MANAGE.MOVIES,
      iconBg: 'bg-violet-50',
      iconColor: 'text-violet-600'
    },
    {
      title: 'Hồ sơ / KYB',
      description: 'Xem trạng thái và cập nhật tài liệu pháp lý',
      icon: <FileText size={20} />,
      path: ROUTES.MANAGE.KYB,
      iconBg: 'bg-yellow-50',
      iconColor: 'text-yellow-600'
    },
    POS_CARD,
    {
      title: 'Suất chiếu',
      description: 'Quản lý lịch chiếu phim tại các rạp',
      icon: <Clapperboard size={20} />,
      path: ROUTES.MANAGE.SCREENINGS,
      iconBg: 'bg-purple-50',
      iconColor: 'text-purple-600'
    }
  ],
  SUPER_ADMIN: [
    {
      title: 'Duyệt Brand',
      description: 'Xét duyệt hồ sơ đăng ký thương hiệu mới',
      icon: <CheckSquare size={20} />,
      path: ROUTES.ADMIN.BRANDS,
      iconBg: 'bg-green-50',
      iconColor: 'text-green-600'
    },
    {
      title: 'Duyệt KYB',
      description: 'Xét duyệt hồ sơ pháp lý của các thương hiệu',
      icon: <CheckSquare size={20} />,
      path: ROUTES.ADMIN.KYB,
      iconBg: 'bg-yellow-50',
      iconColor: 'text-yellow-600'
    },
    {
      title: 'Quản lý Phim',
      description: 'Thêm và quản lý danh mục phim toàn hệ thống',
      icon: <Film size={20} />,
      path: ROUTES.ADMIN.MOVIES,
      iconBg: 'bg-violet-50',
      iconColor: 'text-violet-600'
    },
    {
      title: 'Chi nhánh rạp',
      description: 'Xem toàn bộ hệ thống rạp và chi nhánh',
      icon: <Building2 size={20} />,
      path: ROUTES.MANAGE.CINEMAS,
      iconBg: 'bg-blue-50',
      iconColor: 'text-blue-600'
    },
    POS_CARD
  ]
}

function SkeletonGrid() {
  return (
    <div>
      <Skeleton
        active
        title={{ width: '35%' }}
        paragraph={{ rows: 1, width: '20%' }}
        className='mb-8'
      />
      <Row gutter={[16, 16]}>
        {[1, 2, 3, 4].map((i) => (
          <Col key={i} xs={24} sm={12} lg={8} xl={6}>
            <Card className='h-full border border-gray-100'>
              <div className='mb-4 h-10 w-10 rounded-lg' />
              <Skeleton
                active
                title={{ width: '60%' }}
                paragraph={{ rows: 1, width: '80%' }}
              />
            </Card>
          </Col>
        ))}
      </Row>
    </div>
  )
}

export function DashboardView() {
  const navigate = useNavigate()
  const navigation = useNavigation()
  const user = useAuthStore(selectUser)
  const role = useAuthStore(selectUserRole)

  if (!user || !role || navigation.state === 'loading') {
    return <SkeletonGrid />
  }

  const cards = ROLE_CARDS[role] ?? []

  return (
    <div>
      <div className='mb-8'>
        <div className='mb-2 flex items-center gap-3'>
          <Title level={3} className='mb-0! leading-tight'>
            Xin chào, {user.fullName}
          </Title>
          <span
            className={`inline-block rounded-full px-2.5 py-0.5 text-xs font-medium ${ROLE_BADGE[role]}`}
          >
            {ROLE_LABEL[role]}
          </span>
        </div>
        <Text type='secondary' className='text-sm'>
          Chọn một mục bên dưới để bắt đầu.
        </Text>
      </div>

      <Row gutter={[16, 16]}>
        {cards.map((card) => (
          <Col key={`${role}-${card.path}`} xs={24} sm={12} lg={8} xl={6}>
            <Card
              hoverable
              className='group h-full cursor-pointer border border-gray-200 bg-white transition-all duration-150 hover:-translate-y-0.5 hover:border-blue-200 hover:shadow-md'
              onClick={() => navigate(card.path)}
            >
              <div
                className={`mb-4 inline-flex h-10 w-10 items-center justify-center rounded-xl ${card.iconBg} ${card.iconColor}`}
              >
                {card.icon}
              </div>

              <p className='mb-1 text-sm font-semibold text-gray-900'>
                {card.title}
              </p>
              <p className='text-xs leading-relaxed text-gray-500'>
                {card.description}
              </p>
            </Card>
          </Col>
        ))}
      </Row>
    </div>
  )
}
