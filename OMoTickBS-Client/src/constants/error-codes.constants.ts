export const ERROR_CODES = {
  // Auth
  ERR_UNAUTHORIZED: 'ERR_UNAUTHORIZED',
  ERR_FORBIDDEN: 'ERR_FORBIDDEN',
  ERR_TOKEN_EXPIRED: 'ERR_TOKEN_EXPIRED',
  ERR_INVALID_CREDENTIALS: 'ERR_INVALID_CREDENTIALS',
  ERR_EMAIL_ALREADY_EXISTS: 'ERR_EMAIL_ALREADY_EXISTS',

  // Booking / Seat
  ERR_SEAT_ALREADY_HELD: 'ERR_SEAT_ALREADY_HELD',
  ERR_SEAT_NOT_AVAILABLE: 'ERR_SEAT_NOT_AVAILABLE',
  ERR_BOOKING_EXPIRED: 'ERR_BOOKING_EXPIRED',
  ERR_BOOKING_NOT_FOUND: 'ERR_BOOKING_NOT_FOUND',

  // Payment
  ERR_PAYMENT_FAILED: 'ERR_PAYMENT_FAILED',
  ERR_PAYMENT_ALREADY_PROCESSED: 'ERR_PAYMENT_ALREADY_PROCESSED',

  // KYB / Cinema
  ERR_KYB_INVALID_STATE: 'ERR_KYB_INVALID_STATE',
  ERR_CINEMA_NOT_ACTIVE: 'ERR_CINEMA_NOT_ACTIVE',
  ERR_ROOM_CONFLICT: 'ERR_ROOM_CONFLICT',

  // Movie
  ERR_MOVIE_NOT_FOUND: 'ERR_MOVIE_NOT_FOUND',
  ERR_MOVIE_NOT_ASSIGNED: 'ERR_MOVIE_NOT_ASSIGNED',

  // Loyalty / Voucher
  ERR_INSUFFICIENT_POINTS: 'ERR_INSUFFICIENT_POINTS',
  ERR_VOUCHER_INVALID: 'ERR_VOUCHER_INVALID',
  ERR_VOUCHER_EXPIRED: 'ERR_VOUCHER_EXPIRED',

  // Common
  ERR_VALIDATION: 'ERR_VALIDATION',
  ERR_NOT_FOUND: 'ERR_NOT_FOUND',
  ERR_CONFLICT: 'ERR_CONFLICT',
  ERR_INTERNAL: 'ERR_INTERNAL'
} as const

export type ErrorCode = (typeof ERROR_CODES)[keyof typeof ERROR_CODES]

const DEFAULT_ERROR_MESSAGE = 'Đã xảy ra lỗi. Vui lòng thử lại.'

const ERROR_MESSAGES: Record<ErrorCode, string> = {
  [ERROR_CODES.ERR_UNAUTHORIZED]: 'Vui lòng đăng nhập để tiếp tục.',
  [ERROR_CODES.ERR_FORBIDDEN]: 'Bạn không có quyền thực hiện thao tác này.',
  [ERROR_CODES.ERR_TOKEN_EXPIRED]:
    'Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.',
  [ERROR_CODES.ERR_INVALID_CREDENTIALS]: 'Email hoặc mật khẩu không đúng.',
  [ERROR_CODES.ERR_EMAIL_ALREADY_EXISTS]: 'Email đã được sử dụng.',
  [ERROR_CODES.ERR_SEAT_ALREADY_HELD]:
    'Ghế đã được người khác giữ. Vui lòng chọn ghế khác.',
  [ERROR_CODES.ERR_SEAT_NOT_AVAILABLE]: 'Ghế không còn khả dụng.',
  [ERROR_CODES.ERR_BOOKING_EXPIRED]: 'Đơn đặt vé đã hết hạn.',
  [ERROR_CODES.ERR_BOOKING_NOT_FOUND]: 'Không tìm thấy đơn đặt vé.',
  [ERROR_CODES.ERR_PAYMENT_FAILED]: 'Thanh toán thất bại. Vui lòng thử lại.',
  [ERROR_CODES.ERR_PAYMENT_ALREADY_PROCESSED]: 'Giao dịch đã được xử lý.',
  [ERROR_CODES.ERR_KYB_INVALID_STATE]:
    'Thao tác không hợp lệ với trạng thái hồ sơ hiện tại.',
  [ERROR_CODES.ERR_CINEMA_NOT_ACTIVE]: 'Rạp chiếu chưa hoạt động.',
  [ERROR_CODES.ERR_ROOM_CONFLICT]:
    'Phòng chiếu đã có lịch trong khung giờ này.',
  [ERROR_CODES.ERR_MOVIE_NOT_FOUND]: 'Không tìm thấy phim.',
  [ERROR_CODES.ERR_MOVIE_NOT_ASSIGNED]: 'Phim chưa được phân phối cho rạp này.',
  [ERROR_CODES.ERR_INSUFFICIENT_POINTS]: 'Điểm tích lũy không đủ.',
  [ERROR_CODES.ERR_VOUCHER_INVALID]:
    'Voucher không hợp lệ hoặc đã được sử dụng.',
  [ERROR_CODES.ERR_VOUCHER_EXPIRED]: 'Voucher đã hết hạn.',
  [ERROR_CODES.ERR_VALIDATION]: 'Dữ liệu không hợp lệ. Vui lòng kiểm tra lại.',
  [ERROR_CODES.ERR_NOT_FOUND]: 'Không tìm thấy dữ liệu.',
  [ERROR_CODES.ERR_CONFLICT]: 'Xung đột dữ liệu. Vui lòng thử lại.',
  [ERROR_CODES.ERR_INTERNAL]: 'Lỗi hệ thống. Vui lòng thử lại sau.'
}

export const getErrorMessage = (
  code: string,
  fallbackMessage?: string
): string => {
  const mapped = ERROR_MESSAGES[code as ErrorCode]
  return mapped ?? fallbackMessage ?? DEFAULT_ERROR_MESSAGE
}
