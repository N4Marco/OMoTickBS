import { createBrowserRouter, Navigate, Outlet } from 'react-router-dom'
import { ProtectedRoute } from './ProtectedRoute'
import { RoleGuard } from './RoleGuard'
import { DashboardRedirect } from './DashboardRedirect'
import { ROUTES } from '@/constants/routes.constants'
import PublicLayout from '@/components/layout/public/PublicLayout'
import DashboardLayout from '@/components/layout/dashboard/DashboardLayout'
import BrandKybOwnerPage from '@/pages/brand/BrandKybOwnerPage'
import HomePage from '@/pages/public/HomePage'
import EventsPage from '@/pages/event/EventsPage'
import ArtistDetailPage from '@/pages/artist/ArtistDetailPage'
import PublicCinemasPage from '@/pages/cinema/CinemasPublicSummaryPage'
import BrandsReviewPage from '@/pages/brand/BrandsReviewPage'
import CinemasReviewSummaryPage from '@/pages/cinema/CinemasReviewSummaryPage'
import CinemasKybOwnerSummaryPage from '@/pages/cinema/CinemasKybOwnerSummaryPage'
import DashboardPage from '@/pages/dashboard/DashboardPage'
import AnalyticsPage from '@/pages/dashboard/AnalyticsPage'
import EcommercePage from '@/pages/dashboard/EcommercePage'
import CrmPage from '@/pages/dashboard/CrmPage'
import SaasPage from '@/pages/dashboard/SaasPage'
import ChartsPage from '@/pages/dashboard/ChartsPage'
import CustomersPage from '@/pages/commerce/CustomersPage'
import InvoicesPage from '@/pages/commerce/InvoicesPage'
import MailPage from '@/pages/apps/MailPage'
import ChatPage from '@/pages/apps/ChatPage'
import FilesPage from '@/pages/apps/FilesPage'
import KanbanPage from '@/pages/apps/KanbanPage'
import CalendarPage from '@/pages/apps/CalendarPage'
import UserManagementPage from '@/pages/system/UserManagementPage'
import NotificationsPage from '@/pages/system/NotificationsPage'
import SettingsPage from '@/pages/system/SettingsPage'
import HelpSupportPage from '@/pages/system/HelpSupportPage'
import DocumentationPage from '@/pages/system/DocumentationPage'
import ProfilePage from '@/pages/public/ProfilePage'

// ─── Placeholder pages (replace when implemented) ─────────────────────────
const Placeholder = ({ name }: { name: string }) => (
  <div style={{ padding: 32, fontFamily: 'sans-serif' }}>
    <h2>{name}</h2>
    <p style={{ color: '#888' }}>Page under construction.</p>
  </div>
)

export const router = createBrowserRouter([
  {
    element: <Outlet />,
    children: [
      // ─── Main layout (header + content) ──────────────────────────────────────
      {
        element: <PublicLayout />,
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
            path: ROUTES.EVENTS,
            element: <EventsPage />
          },
          {
            path: ROUTES.MANAGE.BRAND_KYB,
            element: <BrandKybOwnerPage />
          },
          {
            element: <ProtectedRoute />,
            children: [
              { path: ROUTES.PROFILE, element: <ProfilePage /> },
              {
                path: ROUTES.TICKETS,
                element: <Placeholder name='My Tickets' />
              },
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
              // Default generic routes mapped from UI
              { path: ROUTES.HOME, element: <DashboardPage /> },
              { path: ROUTES.DASHBOARD.ANALYTICS, element: <AnalyticsPage /> },
              { path: ROUTES.DASHBOARD.ECOMMERCE, element: <EcommercePage /> },
              { path: ROUTES.DASHBOARD.CRM, element: <CrmPage /> },
              { path: ROUTES.DASHBOARD.SAAS, element: <SaasPage /> },
              { path: ROUTES.DASHBOARD.CHARTS, element: <ChartsPage /> },
              { path: ROUTES.COMMERCE.CUSTOMERS, element: <CustomersPage /> },
              { path: ROUTES.COMMERCE.INVOICES, element: <InvoicesPage /> },
              { path: ROUTES.APPS.MAIL, element: <MailPage /> },
              { path: ROUTES.APPS.CHAT, element: <ChatPage /> },
              { path: ROUTES.APPS.FILES, element: <FilesPage /> },
              { path: ROUTES.APPS.KANBAN, element: <KanbanPage /> },
              { path: ROUTES.APPS.CALENDAR, element: <CalendarPage /> },
              { path: ROUTES.SYSTEM.USER, element: <UserManagementPage /> },
              {
                path: ROUTES.SYSTEM.NOTIFICATION,
                element: <NotificationsPage />
              },
              { path: ROUTES.SYSTEM.SETTINGS, element: <SettingsPage /> },
              { path: ROUTES.SYSTEM.HELP, element: <HelpSupportPage /> },
              {
                path: ROUTES.SYSTEM.DOCUMENTATION,
                element: <DocumentationPage />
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
                    allowedRoles={[
                      'CINEMA_MANAGER',
                      'BRAND_ADMIN',
                      'SUPER_ADMIN'
                    ]}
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
                    element: <CinemasKybOwnerSummaryPage />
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
                    element: <CinemasReviewSummaryPage />
                  },
                  {
                    path: ROUTES.ADMIN.BRANDS,
                    element: <BrandsReviewPage />
                  }
                ]
              }
            ]
          }
        ]
      }
    ]
  }
])
