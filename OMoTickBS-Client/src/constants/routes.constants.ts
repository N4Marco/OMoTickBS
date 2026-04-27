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
    BRAND_ONBOARDING: '/manage/brand/register',
    BRAND_ONBOARDING_STATUS: '/manage/brand/status'
  },

  ADMIN: {
    MOVIES: '/admin/movies',
    KYB: '/admin/kyb',
    BRANDS: '/admin/brands'
  },

  FORBIDDEN: '/403',
  NOT_FOUND: '*'
} as const
