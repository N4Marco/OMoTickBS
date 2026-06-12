import { Link } from 'react-router-dom'
import { ROUTES } from '@/constants/routes.constants'

export default function Footer() {
  return (
    <footer className='mt-auto px-6 py-12 bg-surface border-t border-border'>
      <div className='mx-auto max-w-7xl grid grid-cols-1 gap-8 md:grid-cols-4'>
        {/* Brand section — sans logo */}
        <div className='space-y-4'>
          <p className='text-lg font-bold text-brand font-display'>OMoTickBS</p>
          <p className='text-sm leading-relaxed text-text-subtle'>
            Hệ thống đặt vé và quản lý rạp chiếu phim hiện đại hàng đầu Việt
            Nam. Mang lại trải nghiệm giải trí tuyệt vời nhất cho bạn.
          </p>
        </div>

        {/* Navigation Links */}
        <div>
          <h4 className='mb-4 text-xs font-bold uppercase tracking-wider text-brand font-mono'>
            Khám phá
          </h4>
          <ul className='list-none space-y-2.5 p-0'>
            {[
              { label: 'Phim đang chiếu', to: ROUTES.MOVIES.LIST },
              { label: 'Danh sách rạp', to: ROUTES.CINEMAS.LIST },
              { label: 'Chương trình thành viên', to: ROUTES.LOYALTY }
            ].map((item) => (
              <li key={item.to}>
                <Link
                  to={item.to}
                  className='text-sm no-underline transition-colors text-text-subtle hover:text-brand'
                >
                  {item.label}
                </Link>
              </li>
            ))}
          </ul>
        </div>

        {/* Partner Section */}
        <div>
          <h4 className='mb-4 text-xs font-bold uppercase tracking-wider text-brand font-mono'>
            Đối tác
          </h4>
          <ul className='list-none space-y-2.5 p-0'>
            {[
              { label: 'Đăng ký thương hiệu rạp', to: ROUTES.MANAGE.BRAND_KYB },
              { label: 'Cổng thông tin đối tác', to: ROUTES.AUTH.LOGIN }
            ].map((item) => (
              <li key={item.to}>
                <Link
                  to={item.to}
                  className='text-sm no-underline transition-colors text-text-subtle hover:text-brand'
                >
                  {item.label}
                </Link>
              </li>
            ))}
          </ul>
        </div>

        {/* Contact info */}
        <div>
          <h4 className='mb-4 text-xs font-bold uppercase tracking-wider text-brand font-mono'>
            Liên hệ
          </h4>
          <ul className='list-none space-y-2.5 p-0 text-sm text-text-subtle'>
            <li>Email: support@omotickbs.me</li>
            <li>Hotline: 0784223560 (8:00 - 22:00)</li>
            <li>Địa chỉ: 99 Nguyễn Chí Thanh, Đống Đa, Hà Nội</li>
          </ul>
        </div>
      </div>

      {/* Bottom bar */}
      <div className='mx-auto mt-10 max-w-7xl flex flex-col items-center justify-between gap-4 pt-6 text-xs sm:flex-row border-t border-border/50 text-text-subtle/70'>
        <p>© 2026 OMoTickBS. Bảo lưu mọi quyền.</p>
        <div className='flex gap-6'>
          {[
            { label: 'Điều khoản dịch vụ', href: '#' },
            { label: 'Chính sách bảo mật', href: '#' }
          ].map((item) => (
            <a
              key={item.label}
              href={item.href}
              className='no-underline transition-colors text-text-subtle/70 hover:text-brand'
            >
              {item.label}
            </a>
          ))}
        </div>
      </div>
    </footer>
  )
}
