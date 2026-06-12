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
import { useAuth } from '@/components/domain/auth/hooks/useAuth'
import { ROUTES } from '@/constants/routes.constants'
import type { UserRole } from '@/types/auth/auth.dto'

const { Title, Text } = Typography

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
  iconBg: 'bg-success-500/10',
  iconColor: 'text-success-500'
}

const ROLE_CARDS: Record<UserRole, ActionCard[]> = {
  MEMBER: [
    {
      title: 'Đăng ký thương hiệu',
      description: 'Nộp hồ sơ để trở thành đối tác chuỗi rạp chiếu phim',
      icon: <PlusCircle size={20} />,
      path: ROUTES.MANAGE.BRAND_KYB,
      iconBg: 'bg-brand/10 dark:bg-brand/20',
      iconColor: 'text-brand dark:text-brand-hover'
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
      iconBg: 'bg-purple-500/10 dark:bg-purple-500/20',
      iconColor: 'text-purple-600 dark:text-purple-400'
    },
    {
      title: 'Phòng chiếu',
      description: 'Cấu hình phòng chiếu và sơ đồ ghế ngồi',
      icon: <Map size={20} />,
      path: ROUTES.MANAGE.ROOMS,
      iconBg: 'bg-teal-500/10 dark:bg-teal-500/20',
      iconColor: 'text-teal-600 dark:text-teal-400'
    },
    {
      title: 'Sự kiện',
      description: 'Tạo và quản lý các sự kiện đặc biệt',
      icon: <CalendarDays size={20} />,
      path: ROUTES.MANAGE.EVENTS,
      iconBg: 'bg-orange-500/10 dark:bg-orange-500/20',
      iconColor: 'text-orange-600 dark:text-orange-400'
    }
  ],
  BRAND_ADMIN: [
    {
      title: 'Chi nhánh rạp',
      description: 'Quản lý toàn bộ hệ thống rạp của thương hiệu',
      icon: <Building2 size={20} />,
      path: ROUTES.MANAGE.CINEMAS,
      iconBg: 'bg-brand/10 dark:bg-brand/20',
      iconColor: 'text-brand dark:text-brand-hover'
    },
    {
      title: 'Phân phối phim',
      description: 'Chọn và phân phối phim cho các rạp trong hệ thống',
      icon: <Film size={20} />,
      path: ROUTES.MANAGE.MOVIES,
      iconBg: 'bg-violet-500/10 dark:bg-violet-500/20',
      iconColor: 'text-violet-600 dark:text-violet-400'
    },
    {
      title: 'Hồ sơ / KYB',
      description: 'Xem trạng thái và cập nhật tài liệu pháp lý',
      icon: <FileText size={20} />,
      path: ROUTES.MANAGE.KYB,
      iconBg: 'bg-amber-500/10 dark:bg-amber-500/20',
      iconColor: 'text-amber-600 dark:text-amber-400'
    },
    POS_CARD,
    {
      title: 'Suất chiếu',
      description: 'Quản lý lịch chiếu phim tại các rạp',
      icon: <Clapperboard size={20} />,
      path: ROUTES.MANAGE.SCREENINGS,
      iconBg: 'bg-purple-500/10 dark:bg-purple-500/20',
      iconColor: 'text-purple-600 dark:text-purple-400'
    }
  ],
  SUPER_ADMIN: [
    {
      title: 'Duyệt thương hiệu',
      description: 'Xét duyệt hồ sơ đăng ký thương hiệu mới',
      icon: <CheckSquare size={20} />,
      path: ROUTES.ADMIN.BRANDS,
      iconBg: 'bg-success-500/10',
      iconColor: 'text-success-500'
    },
    {
      title: 'Duyệt rạp chiếu (KYB)',
      description: 'Xét duyệt hồ sơ pháp lý của các thương hiệu',
      icon: <CheckSquare size={20} />,
      path: ROUTES.ADMIN.KYB,
      iconBg: 'bg-warning-500/10',
      iconColor: 'text-warning-500'
    },
    {
      title: 'Quản lý Phim',
      description: 'Thêm và quản lý danh mục phim toàn hệ thống',
      icon: <Film size={20} />,
      path: ROUTES.ADMIN.MOVIES,
      iconBg: 'bg-violet-500/10 dark:bg-violet-500/20',
      iconColor: 'text-violet-600 dark:text-violet-400'
    },
    {
      title: 'Chi nhánh rạp',
      description: 'Xem toàn bộ hệ thống rạp và chi nhánh',
      icon: <Building2 size={20} />,
      path: ROUTES.MANAGE.CINEMAS,
      iconBg: 'bg-brand/10 dark:bg-brand/20',
      iconColor: 'text-brand dark:text-brand-hover'
    },
    POS_CARD
  ]
}

export function DashboardView() {
  const navigate = useNavigate()
  const navigation = useNavigation()
  const { user, role } = useAuth()

  if (!user || !role || navigation.state === 'loading') {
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
            <Col key={i}>
              <Card className='h-full border border-border bg-transparent rounded-sm shadow-sm'>
                <div className='mb-4 h-10 w-10 rounded-sm ' />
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

  const cards = ROLE_CARDS[role] ?? []

  return (
    <div className='p-6'>
      <div className='mb-8'>
        <div className='mb-2 flex items-center gap-3'>
          <Title level={3} className='mb-0! leading-tight !text-text'>
            Xin chào, {user.fullName}
          </Title>
        </div>
        <Text type='secondary' className='text-sm !text-text-muted'>
          Chọn một mục bên dưới để bắt đầu.
        </Text>
      </div>

      <Row gutter={[16, 16]}>
        {cards.map((card) => (
          <Col key={`${role}-${card.path}`}>
            <Card
              hoverable
              className='group h-full cursor-pointer border border-border bg-transparent rounded-sm transition-all duration-150 hover:-translate-y-0.5 hover:border-brand hover:shadow-md'
              onClick={() => navigate(card.path)}
            >
              <div
                className={`mb-4 inline-flex h-10 w-10 items-center justify-center rounded-sm ${card.iconBg} ${card.iconColor}`}
              >
                {card.icon}
              </div>

              <p className='mb-1 text-sm font-semibold text-text group-hover:text-brand transition-colors'>
                {card.title}
              </p>
              <p className='text-xs leading-relaxed text-text-muted'>
                {card.description}
              </p>
            </Card>
          </Col>
        ))}
      </Row>
    </div>
  )
}
