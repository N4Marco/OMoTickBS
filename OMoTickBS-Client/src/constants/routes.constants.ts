export const ROUTES = {
  HOME: '/',

  AUTH: {
    LOGIN: '/auth/login',
    REGISTER: '/auth/register'
  },

  MOVIES: {
    LIST: '/movies',
    DETAIL: (id: string = ':id') => `/movies/${id}`
  },

  CINEMAS: {
    LIST: '/cinemas'
  },

  EVENTS: '/events',

  ARTIST: {
    DETAIL: (id: string = ':id') => `/artist/${id}`
  },

  BOOKING: {
    NEW: (screeningId: string = ':screeningId') =>
      `/booking/new/${screeningId}`,
    CONFIRMATION: (bookingId: string = ':bookingId') =>
      `/booking/${bookingId}/confirmation`
  },

  PROFILE: '/profile',
  TICKETS: '/my-tickets',
  LOYALTY: '/loyalty',

  MANAGE: {
    ROOT: '/manage',
    POS: '/manage/pos',
    SCREENINGS: '/manage/screenings',
    ROOMS: '/manage/rooms',
    EVENTS: '/manage/events',
    CINEMAS: '/manage/cinemas',
    MOVIES: '/manage/movies',
    KYB: '/manage/kyb',
    KYB_DETAIL: (cinemaId: string = ':cinemaId') => `/manage/kyb/${cinemaId}`,
    BRAND_KYB: '/manage/brand/register',
    BRAND_ONBOARDING_STATUS: '/manage/brand/status'
  },

  DASHBOARD: {
    ANALYTICS: '/dashboard/analytics',
    ECOMMERCE: '/dashboard/ecommerce',
    CRM: '/dashboard/crm',
    SAAS: '/dashboard/saas',
    CHARTS: '/dashboard/charts'
  },

  COMMERCE: {
    CUSTOMERS: '/commerce/customers',
    INVOICES: '/commerce/invoices'
  },

  APPS: {
    MAIL: '/apps/mail',
    CHAT: '/apps/chat',
    FILES: '/apps/files',
    KANBAN: '/apps/kanban',
    CALENDAR: '/apps/calendar'
  },

  SYSTEM: {
    USER: '/system/user',
    NOTIFICATION: '/system/notification',
    SETTINGS: '/system/settings',
    HELP: '/system/help',
    DOCUMENTATION: '/system/documentation'
  },

  ADMIN: {
    MOVIES: '/admin/movies',
    KYB: '/admin/kyb',
    KYB_DETAIL: (cinemaId: string = ':cinemaId') => `/admin/kyb/${cinemaId}`,
    BRANDS: '/admin/brands',
    BRANDS_DETAIL: (brandId: string = ':brandId') => `/admin/brands/${brandId}`
  },

  FORBIDDEN: '/403',
  NOT_FOUND: '*'
} as const
