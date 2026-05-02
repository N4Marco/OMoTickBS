import React from 'react'
import { Table, Tag, Button, Space, Modal, Input, Typography } from 'antd'
import {
  EyeOutlined,
  CheckCircleOutlined,
  CloseCircleOutlined
} from '@ant-design/icons'
import { useAdminBrands } from './hooks/use-admin-brands'
import type { BrandSummaryResponse, BrandStatus } from '@/types/brand.types'

const { Title, Text, Paragraph } = Typography

/**
 * Component hiển thị màn hình duyệt hồ sơ thương hiệu dành cho Super Admin.
 * Hiển thị danh sách, lọc theo trạng thái, xem chi tiết và cho phép duyệt/từ chối.
 */
export const AdminBrandsContainer = () => {
  const {
    currentPage,
    setCurrentPage,
    pageSize,
    setPageSize,
    statusFilter,
    setStatusFilter,
    data,
    isLoading,
    brandDetail,
    isDetailLoading,
    isDetailModalVisible,
    handleSelectBrand,
    handleCloseDetailModal,
    isRejectModalVisible,
    setIsRejectModalVisible,
    rejectReason,
    setRejectReason,
    approveMutation,
    rejectMutation,
    handleApprove,
    handleRejectClick,
    submitReject
  } = useAdminBrands()

  const columns = [
    {
      title: 'Tên thương hiệu',
      dataIndex: 'name',
      key: 'name',
      render: (text: string) => <Text strong>{text}</Text>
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
      title: 'Số tài liệu',
      dataIndex: 'documentCount',
      key: 'documentCount'
    },
    {
      title: 'Hành động',
      key: 'action',
      render: (_: unknown, record: BrandSummaryResponse) => (
        <Space size='middle'>
          <Button
            type='primary'
            icon={<EyeOutlined />}
            onClick={() => handleSelectBrand(record.brandId)}
          >
            Xem chi tiết
          </Button>
        </Space>
      )
    }
  ]

  return (
    <div className='p-6'>
      <div className='mb-6 flex items-center justify-between'>
        <Title level={3} style={{ margin: 0 }}>
          Duyệt Hồ Sơ Thương Hiệu
        </Title>
      </div>

      <div className='mb-4 flex gap-2'>
        <Tag.CheckableTag
          checked={statusFilter === undefined}
          onChange={() => setStatusFilter(undefined)}
        >
          Tất cả
        </Tag.CheckableTag>
        <Tag.CheckableTag
          checked={statusFilter === 'PENDING'}
          onChange={() => setStatusFilter('PENDING')}
        >
          Chờ duyệt
        </Tag.CheckableTag>
        <Tag.CheckableTag
          checked={statusFilter === 'ACTIVE'}
          onChange={() => setStatusFilter('ACTIVE')}
        >
          Đã duyệt
        </Tag.CheckableTag>
      </div>

      <Table
        columns={columns}
        dataSource={data?.content || []}
        rowKey='brandId'
        loading={isLoading}
        pagination={{
          current: currentPage + 1,
          pageSize,
          total: data?.totalElements || 0,
          onChange: (page, size) => {
            setCurrentPage(page - 1)
            setPageSize(size)
          }
        }}
      />

      <Modal
        title='Chi Tiết Hồ Sơ Thương Hiệu'
        open={isDetailModalVisible}
        onCancel={handleCloseDetailModal}
        width={800}
        footer={
          brandDetail?.status === 'PENDING'
            ? [
                <Button
                  key='reject'
                  danger
                  icon={<CloseCircleOutlined />}
                  onClick={handleRejectClick}
                  loading={rejectMutation.isPending}
                >
                  Từ chối
                </Button>,
                <Button
                  key='approve'
                  type='primary'
                  icon={<CheckCircleOutlined />}
                  onClick={handleApprove}
                  loading={approveMutation.isPending}
                >
                  Duyệt
                </Button>
              ]
            : [
                <Button key='close' onClick={handleCloseDetailModal}>
                  Đóng
                </Button>
              ]
        }
      >
        {isDetailLoading ? (
          <p>Đang tải...</p>
        ) : brandDetail ? (
          <div className='flex flex-col gap-4'>
            <div className='flex gap-4'>
              {brandDetail.logoUrl && (
                <img
                  src={brandDetail.logoUrl}
                  alt='Logo'
                  className='h-24 w-24 rounded-lg border object-cover'
                />
              )}
              <div>
                <Title level={4}>{brandDetail.name}</Title>
                <Tag color='processing'>{brandDetail.status}</Tag>
                <Paragraph className='mt-2 text-gray-500'>
                  {brandDetail.description}
                </Paragraph>
              </div>
            </div>

            <div>
              <Title level={5}>Tài Liệu Pháp Lý</Title>
              {brandDetail.documents && brandDetail.documents.length > 0 ? (
                <div className='grid gap-4 md:grid-cols-2'>
                  {brandDetail.documents.map((doc) => (
                    <div key={doc.id} className='rounded-lg border p-4'>
                      <Text strong>{doc.documentType}</Text>
                      <br />
                      <Text type='secondary'>
                        Trạng thái: {doc.verificationStatus}
                      </Text>
                      <div className='mt-2 flex flex-wrap gap-2'>
                        {doc.fileUrls.map((url, idx) => (
                          <a
                            key={idx}
                            href={url}
                            target='_blank'
                            rel='noreferrer'
                            className='text-blue-500 hover:underline'
                          >
                            Xem tài liệu {idx + 1}
                          </a>
                        ))}
                      </div>
                    </div>
                  ))}
                </div>
              ) : (
                <Text type='secondary'>Không có tài liệu</Text>
              )}
            </div>
          </div>
        ) : (
          <p>Không tìm thấy thông tin</p>
        )}
      </Modal>

      <Modal
        title='Lý do từ chối'
        open={isRejectModalVisible}
        onOk={submitReject}
        onCancel={() => setIsRejectModalVisible(false)}
        confirmLoading={rejectMutation.isPending}
      >
        <Input.TextArea
          rows={4}
          value={rejectReason}
          onChange={(e) => setRejectReason(e.target.value)}
          placeholder='Nhập lý do từ chối để đối tác có thể cập nhật lại...'
        />
      </Modal>
    </div>
  )
}
