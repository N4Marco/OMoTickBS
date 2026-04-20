import { createBrowserRouter, Navigate } from 'react-router-dom'
import { ProtectedRoute } from './ProtectedRoute'
import { RoleGuard } from './RoleGuard'
import { ROUTES } from '@/constants/routes.constants'
import MainLayout from '@/components/layout/MainLayout'
import DashboardLayout from '@/components/layout/DashboardLayout'
import LoginPage from '@/pages/auth/LoginPage'
import RegisterPage from '@/pages/auth/RegisterPage'
import DashboardPage from '@/pages/manage/DashboardPage'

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
    path: ROUTES.AUTH.LOGIN,
    element: <LoginPage />
  },
  {
    path: ROUTES.AUTH.REGISTER,
    element: <RegisterPage />
  },

  // ─── Main layout (header + content) ──────────────────────────────────────
  {
    element: <MainLayout />,
    children: [
      // ─── Public ───────────────────────────────────────────────────────────
      {
        path: ROUTES.HOME,
        element: <Placeholder name='Home' />
      },
      {
        path: ROUTES.MOVIES.LIST,
        element: <Placeholder name='Movies' />
      },
      {
        path: ROUTES.MOVIES.DETAIL(),
        element: <Placeholder name='Movie Detail' />
      },

      // ─── Protected (requires login) ────────────────────────────────────────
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
        element: <Placeholder name='403 — Forbidden' />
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
            element: <DashboardPage />
          },

          // Cinema Manager +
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

          // Brand Admin +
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
