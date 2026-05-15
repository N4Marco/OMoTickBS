import { createBrowserRouter, Navigate } from 'react-router-dom'
import { ProtectedRoute } from './ProtectedRoute'
import { RoleGuard } from './RoleGuard'
import { DashboardRedirect } from './DashboardRedirect'
import { ROUTES } from '@/constants/routes.constants'
import MainLayout from '@/components/layout/MainLayout'
import DashboardLayout from '@/components/layout/DashboardLayout'
import LoginPage from '@/pages/auth/LoginPage'
import RegisterPage from '@/pages/auth/RegisterPage'
import BrandOnboardingPage from '@/pages/manage/brand-onboarding/BrandOnboardingPage'
import HomePage from '@/pages/home/HomePage'
import ArtistDetailPage from '@/pages/artist/ArtistDetailPage'
import PublicCinemasPage from '@/pages/cinemas/PublicCinemasPage'
import { GuestRoute } from './GuestRoute'

// ─── Placeholder pages (replace when implemented) ─────────────────────────
const Placeholder = ({ name }: { name: string }) => (
  <div style={{ padding: 32, fontFamily: 'sans-serif' }}>
    <h2>{name}</h2>
    <p style={{ color: '#888' }}>Page under construction.</p>
  </div>
)

export const router = createBrowserRouter([
  // ─── Auth pages (no layout header) ───────────────────────────────────────
  {
    element: <GuestRoute />,
    children: [
      {
        path: ROUTES.AUTH.LOGIN,
        element: <LoginPage />
      },
      {
        path: ROUTES.AUTH.REGISTER,
        element: <RegisterPage />
      }
    ]
  },
  // ─── Main layout (header + content) ──────────────────────────────────────
  {
    element: <MainLayout />,
    children: [
      // ─── Public ───────────────────────────────────────────────────────────
      {
        path: ROUTES.HOME,
        element: <HomePage />
      },
      {
        path: ROUTES.ARTIST.DETAIL(),
        element: <ArtistDetailPage />
      },
      {
        path: ROUTES.MOVIES.LIST,
        element: <Placeholder name='Movies' />
      },
      {
        path: ROUTES.MOVIES.DETAIL(),
        element: <Placeholder name='Movie Detail' />
      },
      {
        path: ROUTES.CINEMAS.LIST,
        element: <PublicCinemasPage />
      },
      {
        path: ROUTES.MANAGE.BRAND_ONBOARDING,
        element: <BrandOnboardingPage />
      },
      {
        element: <ProtectedRoute />,
        children: [
          { path: ROUTES.PROFILE, element: <Placeholder name='Profile' /> },
          { path: ROUTES.TICKETS, element: <Placeholder name='My Tickets' /> },
          { path: ROUTES.LOYALTY, element: <Placeholder name='Loyalty' /> },
          {
            path: ROUTES.BOOKING.NEW(),
            element: <Placeholder name='New Booking' />
          },
          {
            path: ROUTES.BOOKING.CONFIRMATION(),
            element: <Placeholder name='Booking Confirmation' />
          }
        ]
      },

      // ─── Fallback ─────────────────────────────────────────────────────────
      {
        path: ROUTES.FORBIDDEN,
        element: <Placeholder name='403 - Forbidden' />
      },
      {
        path: '*',
        element: <Navigate to='/' replace />
      }
    ]
  },

  // ─── Dashboard layout ──────────────────────────────────────────────────────
  // Dành cho CINEMA_MANAGER, BRAND_ADMIN, SUPER_ADMIN
  {
    element: <ProtectedRoute />,
    children: [
      {
        element: <DashboardLayout />,
        children: [
          // Dashboard index
          {
            path: ROUTES.MANAGE.ROOT,
            element: <DashboardRedirect />
          },
          {
            path: ROUTES.MANAGE.BRAND_ONBOARDING_STATUS,
            element: <Placeholder name='Brand Onboarding Status' />
          },
          {
            element: (
              <RoleGuard
                allowedRoles={[
                  'TICKET_STAFF',
                  'CINEMA_MANAGER',
                  'BRAND_ADMIN',
                  'SUPER_ADMIN'
                ]}
              />
            ),
            children: [
              {
                path: ROUTES.MANAGE.POS,
                element: <Placeholder name='POS Ticket Sales' />
              }
            ]
          },
          {
            element: (
              <RoleGuard
                allowedRoles={['CINEMA_MANAGER', 'BRAND_ADMIN', 'SUPER_ADMIN']}
              />
            ),
            children: [
              {
                path: ROUTES.MANAGE.SCREENINGS,
                element: <Placeholder name='Manage Screenings' />
              },
              {
                path: ROUTES.MANAGE.ROOMS,
                element: <Placeholder name='Manage Rooms' />
              },
              {
                path: ROUTES.MANAGE.EVENTS,
                element: <Placeholder name='Manage Events' />
              }
            ]
          },

          // Brand Admin + Super Admin
          {
            element: (
              <RoleGuard allowedRoles={['BRAND_ADMIN', 'SUPER_ADMIN']} />
            ),
            children: [
              {
                path: ROUTES.MANAGE.CINEMAS,
                element: <Placeholder name='Manage Cinemas' />
              },
              {
                path: ROUTES.MANAGE.MOVIES,
                element: <Placeholder name='Distribute Movies' />
              },
              {
                path: ROUTES.MANAGE.KYB,
                element: <Placeholder name='KYB Submit' />
              }
            ]
          },

          // Super Admin only
          {
            element: <RoleGuard allowedRoles={['SUPER_ADMIN']} />,
            children: [
              {
                path: ROUTES.ADMIN.MOVIES,
                element: <Placeholder name='Admin: Movies' />
              },
              {
                path: ROUTES.ADMIN.KYB,
                element: <Placeholder name='Admin: KYB Review' />
              },
              {
                path: ROUTES.ADMIN.BRANDS,
                element: <Placeholder name='Admin: Brands' />
              }
            ]
          }
        ]
      }
    ]
  }
])
