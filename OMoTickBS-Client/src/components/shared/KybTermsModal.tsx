import { Modal, Button } from 'antd'

interface KybTermsModalProps {
  open: boolean
  onClose: () => void
}

export const KybTermsModal = ({ open, onClose }: KybTermsModalProps) => {
  return (
    <Modal
      title={
        <span className='text-brand font-bold font-display'>
          Điều khoản và Điều kiện OMoTick
        </span>
      }
      open={open}
      onOk={onClose}
      onCancel={onClose}
      footer={[
        <Button
          key='ok'
          type='primary'
          onClick={onClose}
          className='rounded-sm cursor-pointer'
        >
          Đã hiểu
        </Button>
      ]}
      className='[&_.ant-modal-content]:bg-bg! [&_.ant-modal-content]:text-text! [&_.ant-modal-content]:border! [&_.ant-modal-content]:border-border! [&_.ant-modal-header]:bg-bg! [&_.ant-modal-header]:text-text! [&_.ant-modal-body]:bg-bg! [&_.ant-modal-body]:text-text! [&_.ant-modal-close]:text-text-muted! hover:[&_.ant-modal-close]:text-text! rounded-sm'
    >
      <div className='max-h-96 overflow-y-auto pr-2 text-text show-scrollbar'>
        <h4 className='font-bold mb-2 text-text'>1. Chấp thuận điều khoản</h4>
        <p className='text-sm text-text-muted mb-4'>
          Bằng việc nộp hồ sơ, bạn đồng ý cung cấp thông tin chính xác và chịu
          trách nhiệm trước pháp luật về tính hợp lệ của các tài liệu này.
        </p>
        <h4 className='font-bold mb-2 text-text'>2. Trách nhiệm của OMoTick</h4>
        <p className='text-sm text-text-muted mb-4'>
          Hệ thống OMoTick sẽ bảo mật thông tin của đối tác và chỉ sử dụng cho
          mục đích thẩm định phê duyệt.
        </p>
        <h4 className='font-bold mb-2 text-text'>3. Thời gian thẩm định</h4>
        <p className='text-sm text-text-muted'>
          Hồ sơ sẽ được phản hồi trong vòng 3-5 ngày làm việc kể từ khi nộp
          thành công.
        </p>
      </div>
    </Modal>
  )
}
