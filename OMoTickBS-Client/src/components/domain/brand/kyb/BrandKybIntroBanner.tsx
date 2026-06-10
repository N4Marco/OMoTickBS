import { Link } from 'react-router-dom'
import { Button } from 'antd'
import { ShieldCheck, Building2, FileText } from 'lucide-react'
import { ROUTES } from '@/constants/routes.constants'

interface BrandKybIntroBannerProps {
  isAuthenticated: boolean
  onStart: () => void
}

/**
 * Banner giới thiệu đăng ký đối tác thương hiệu rạp chiếu phim trên hệ thống OMoTick.
 */
export const BrandKybIntroBanner = ({
  isAuthenticated,
  onStart
}: BrandKybIntroBannerProps) => {
  return (
    <div className='min-h-[calc(100vh-64px)] bg-bg py-12 px-4 sm:px-6 lg:px-8 flex items-center justify-center'>
      <div className='max-w-3xl w-full bg-surface border border-border rounded-sm shadow-sm overflow-hidden'>
        {/* Header Gradient */}
        <div className='bg-linear-to-br from-brand-hover via-brand to-tertiary p-8 sm:p-12 text-white text-center relative overflow-hidden'>
          <div className='relative z-10 space-y-4 max-w-2xl mx-auto'>
            <span className='inline-flex items-center gap-1.5 bg-white/20 text-white px-3 py-1 rounded-full text-xs font-bold uppercase tracking-wider border border-white/10 backdrop-blur-sm'>
              <ShieldCheck className='h-4 w-4' /> Chương trình đối tác OMoTick
            </span>
            <h1 className='text-2xl sm:text-4xl font-bold tracking-tight font-display'>
              Đăng ký Thương hiệu Rạp chiếu phim
            </h1>
            <p className='text-white/90 text-sm sm:text-base leading-relaxed'>
              Trở thành đối tác chính thức của OMoTick để tiếp cận hàng triệu
              khách hàng, tối ưu hóa quy trình bán vé và vận hành rạp chiếu phim
              chuyên nghiệp.
            </p>
          </div>
          <div className='absolute inset-0 bg-[radial-gradient(circle_at_top_right,rgba(255,255,255,0.15),transparent_50%)]' />
        </div>

        {/* Highlights Grid */}
        <div className='p-8 sm:p-12 space-y-8 bg-transparent'>
          <div className='grid grid-cols-1 md:grid-cols-3 gap-6'>
            <div className='flex flex-col items-center text-center p-5 rounded-sm border border-border /50 hover: transition-all duration-200'>
              <div className='h-10 w-10 rounded-sm bg-brand-subtle text-brand flex items-center justify-center mb-4'>
                <Building2 className='h-5 w-5' />
              </div>
              <h3 className='font-bold text-text text-sm mb-2'>
                1. Đăng ký thương hiệu
              </h3>
              <p className='text-[11px] text-text-muted leading-relaxed'>
                Thiết lập thông tin thương hiệu, tải lên logo và mô tả ngắn gọn
                về chuỗi rạp chiếu của bạn.
              </p>
            </div>

            <div className='flex flex-col items-center text-center p-5 rounded-sm border border-border /50 hover: transition-all duration-200'>
              <div className='h-10 w-10 rounded-sm bg-warning-50 text-warning-700 flex items-center justify-center mb-4 border border-warning-500/10'>
                <FileText className='h-5 w-5' />
              </div>
              <h3 className='font-bold text-text text-sm mb-2'>
                2. Xác minh pháp lý
              </h3>
              <p className='text-[11px] text-text-muted leading-relaxed'>
                Cung cấp các giấy tờ pháp lý như Đăng ký doanh nghiệp và Giấy
                phép để đảm bảo tính xác thực.
              </p>
            </div>

            <div className='flex flex-col items-center text-center p-5 rounded-sm border border-border /50 hover: transition-all duration-200'>
              <div className='h-10 w-10 rounded-sm bg-success-50 text-success-700 flex items-center justify-center mb-4 border border-success-500/10'>
                <ShieldCheck className='h-5 w-5' />
              </div>
              <h3 className='font-bold text-text text-sm mb-2'>
                3. Xét duyệt hồ sơ
              </h3>
              <p className='text-[11px] text-text-muted leading-relaxed'>
                Đội ngũ quản trị OMoTick sẽ tiếp nhận, đối soát thông tin và phê
                duyệt hồ sơ của bạn nhanh chóng.
              </p>
            </div>
          </div>

          {/* Action Area */}
          <div className='flex flex-col sm:flex-row items-center justify-center gap-4 pt-6 border-t border-border w-full'>
            {isAuthenticated ? (
              <Button
                type='primary'
                size='large'
                onClick={onStart}
                className='h-11 px-8 font-semibold rounded-sm bg-brand hover:bg-brand-hover border-none shadow-sm hover:shadow-md transition-all duration-200 cursor-pointer text-white'
              >
                Bắt đầu đăng ký đối tác
              </Button>
            ) : (
              <div className='flex flex-col items-center gap-4 max-w-md w-full'>
                <p className='text-xs text-text-muted font-medium text-center'>
                  Bạn cần đăng nhập bằng tài khoản đối tác để có thể đăng ký và
                  quản lý thương hiệu rạp chiếu phim trên hệ thống OMoTick.
                </p>
                <div className='flex gap-3 w-full justify-center'>
                  <Link to={ROUTES.AUTH.LOGIN} className='flex-1 max-w-40'>
                    <Button
                      type='primary'
                      size='large'
                      className='w-full rounded-sm bg-brand hover:bg-brand-hover border-none cursor-pointer text-white'
                    >
                      Đăng nhập ngay
                    </Button>
                  </Link>
                  <Link to={ROUTES.AUTH.REGISTER} className='flex-1 max-w-40'>
                    <Button
                      size='large'
                      className='w-full rounded-sm bg-surface border-border text-brand hover: hover:text-brand-hover cursor-pointer'
                    >
                      Tạo tài khoản mới
                    </Button>
                  </Link>
                </div>
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  )
}
