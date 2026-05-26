export const QUERY_KEYS = {
  auth: {
    me: ['auth', 'me'] as const
  },

  movies: {
    all: ['movies'] as const,
    lists: () => [...QUERY_KEYS.movies.all, 'list'] as const,
    list: (filters?: Record<string, unknown>) =>
      [...QUERY_KEYS.movies.lists(), filters] as const,
    detail: (id: string) => [...QUERY_KEYS.movies.all, 'detail', id] as const
  },

  screenings: {
    all: ['screenings'] as const,
    byMovie: (movieId: string) =>
      [...QUERY_KEYS.screenings.all, 'movie', movieId] as const,
    seatMap: (screeningId: string) =>
      [...QUERY_KEYS.screenings.all, 'seat-map', screeningId] as const
  },

  bookings: {
    all: ['bookings'] as const,
    lists: () => [...QUERY_KEYS.bookings.all, 'list'] as const,
    detail: (id: string) => [...QUERY_KEYS.bookings.all, 'detail', id] as const,
    my: () => [...QUERY_KEYS.bookings.all, 'my'] as const
  },

  cinemas: {
    all: ['cinemas'] as const,
    publicList: (lat: number, lng: number) =>
      [...QUERY_KEYS.cinemas.all, 'public', lat, lng] as const,
    detail: (id: string) => [...QUERY_KEYS.cinemas.all, 'detail', id] as const,
    rooms: (cinemaId: string) =>
      [...QUERY_KEYS.cinemas.all, cinemaId, 'rooms'] as const,
    kyb: (cinemaId: string) =>
      [...QUERY_KEYS.cinemas.all, cinemaId, 'kyb'] as const,
    byBrand: (brandId: string) =>
      [...QUERY_KEYS.cinemas.all, 'by-brand', brandId] as const
  },

  brands: {
    all: ['brands'] as const,
    my: (filters?: Record<string, unknown>) =>
      [...QUERY_KEYS.brands.all, 'my', filters] as const,
    detail: (id: string) => [...QUERY_KEYS.brands.all, 'detail', id] as const,
    cinemas: (brandId: string) =>
      [...QUERY_KEYS.brands.all, brandId, 'cinemas'] as const
  },

  loyalty: {
    balance: ['loyalty', 'balance'] as const,
    history: ['loyalty', 'history'] as const
  },

  admin: {
    brands: {
      queue: (status: string, page: number, size: number) =>
        ['admin', 'brands', 'queue', status, page, size] as const,
      detail: (id: string) => ['admin', 'brands', 'detail', id] as const
    },
    cinemas: {
      queue: (status: string, page: number, size: number) =>
        ['admin', 'cinemas', 'queue', status, page, size] as const,
      detail: (id: string) => ['admin', 'cinemas', 'detail', id] as const
    }
  }
} as const
