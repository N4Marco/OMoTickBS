import { Table, Tag, Button, Typography } from 'antd'
import { PlusOutlined, EditOutlined, EyeOutlined } from '@ant-design/icons'
import { useNavigate } from 'react-router-dom'
import { ROUTES } from '@/constants/routes.constants'
import { useBrandOnboardingStatus } from './hooks/use-brand-onboarding-status'
import type { BrandStatus, BrandSummaryResponse } from '@/types/brand.types'

const { Title, Paragraph } = Typography

/**
 * Component hiển thị danh sách các hồ sơ thương hiệu đã đăng ký của đối tác.
 * Cho phép đối tác theo dõi trạng thái, xem chi tiết hoặc tiếp tục chỉnh sửa hồ sơ.
 */
export const BrandOnboardingStatusContainer = () => {
  const navigate = useNavigate()
  const { data, isLoading } = useBrandOnboardingStatus()

  const columns = [
    {
      title: 'Tên thương hiệu',
      dataIndex: 'name',
      key: 'name',
      render: (text: string) => <span className='font-semibold'>{text}</span>
    },
    {
      title: 'Trạng thái',
      dataIndex: 'status',
      key: 'status',
      render: (status: BrandStatus) => {
        const color =
          status === 'PENDING'
            ? 'processing'
            : status === 'ACTIVE'
              ? 'success'
              : status === 'REJECTED'
                ? 'error'
                : 'default'
        return <Tag color={color}>{status}</Tag>
      }
    },
    {
      title: 'Ngày tạo',
      dataIndex: 'createdAt',
      key: 'createdAt',
      render: (date: string) => new Date(date).toLocaleDateString('vi-VN')
    },
    {
      title: 'Hành động',
      key: 'action',
      render: (_: unknown, record: BrandSummaryResponse) => {
        if (record.status === 'DRAFT' || record.status === 'REJECTED') {
          return (
            <Button
              type='link'
              icon={<EditOutlined />}
              onClick={() =>
                navigate(
                  `${ROUTES.MANAGE.BRAND_ONBOARDING}?id=${record.brandId}`
                )
              }
            >
              Chỉnh sửa
            </Button>
          )
        }
        return (
          <Button
            type='link'
            icon={<EyeOutlined />}
            onClick={() =>
              navigate(`${ROUTES.MANAGE.BRAND_ONBOARDING}?id=${record.brandId}`)
            }
          >
            Xem hồ sơ
          </Button>
        )
      }
    }
  ]

  return (
    <div className='p-6 md:p-12 max-w-5xl mx-auto'>
      <div className='mb-8 flex items-center justify-between'>
        <div>
          <Title level={2} style={{ margin: 0 }}>
            Trạng thái hồ sơ đăng ký
          </Title>
          <Paragraph type='secondary' className='mt-2'>
            Theo dõi quá trình xét duyệt các thương hiệu bạn đã đăng ký.
          </Paragraph>
        </div>
        <Button
          type='primary'
          icon={<PlusOutlined />}
          size='large'
          onClick={() => navigate(ROUTES.MANAGE.BRAND_ONBOARDING)}
        >
          Đăng ký thương hiệu mới
        </Button>
      </div>

      <div className='rounded-xl border bg-white shadow-sm'>
        <Table
          columns={columns}
          dataSource={data?.content || []}
          rowKey='brandId'
          loading={isLoading}
          pagination={false}
        />
      </div>
    </div>
  )
}
