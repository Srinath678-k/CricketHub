import { useEffect, useState } from 'react';
import { Outlet, useLocation } from 'react-router-dom';
import { Info, X } from 'lucide-react';
import Sidebar from '../components/dashboard/Sidebar';
import DashboardHeader from '../components/dashboard/DashboardHeader';
import MobileBottomNav from '../components/MobileBottomNav';
import BackendHealthBanner from '../components/BackendHealthBanner';
import { useAuth } from '../context/AuthContext';
import '../styles/dashboard.css';

const PAGE_TITLES = {
  '/dashboard': {
    title: 'Player Dashboard',
    subtitle: 'Your teams, upcoming matches, performance, and notifications',
  },
  '/dashboard/feed': {
    title: 'Personalized Cricket Feed',
    subtitle: 'Live, upcoming, and completed matches for your followed clubs and players',
  },
  '/dashboard/profile': {
    title: 'My Profile',
    subtitle: 'Personal and cricket career details',
  },
  '/dashboard/profile/edit': {
    title: 'Edit Profile',
    subtitle: 'Update your profile information, avatar, and password',
  },
  '/dashboard/favorites/teams': {
    title: 'Favorite Teams',
    subtitle: 'Manage your followed cricket clubs',
  },
  '/dashboard/favorites/players': {
    title: 'Favorite Players',
    subtitle: 'Manage your followed cricketers',
  },
  '/dashboard/favorites/tournaments': {
    title: 'Favorite Tournaments',
    subtitle: 'Manage your followed leagues and cups',
  },
  '/dashboard/activity': {
    title: 'Activity History',
    subtitle: 'Recently viewed players, teams, matches, and tournaments',
  },
  '/dashboard/statistics': {
    title: 'Player Statistics',
    subtitle: 'Batting, bowling, and match performance analytics',
  },
  '/dashboard/teams': {
    title: 'My Teams',
    subtitle: 'Your club memberships and join requests',
  },
  '/dashboard/personalization': {
    title: 'Personalization',
    subtitle: 'Configure preferred format, tournament, layout, and theme',
  },
  '/dashboard/notification-settings': {
    title: 'Alert Preferences',
    subtitle: 'Manage match reminders, wicket alerts, and favorite notifications',
  },
  '/dashboard/settings': {
    title: 'Settings',
    subtitle: 'Account, appearance, and notification preferences',
  },
  '/dashboard/admin': {
    title: 'Admin Console',
    subtitle: 'Platform users, teams, matches, and tournament moderation',
  },
  '/admin': {
    title: 'Admin Console',
    subtitle: 'Platform users, teams, matches, and tournament moderation',
  },
};

export default function DashboardLayout() {
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [demoBannerDismissed, setDemoBannerDismissed] = useState(false);
  const { user, isDemoUser } = useAuth();
  const { pathname } = useLocation();

  useEffect(() => {
    setSidebarOpen(false);
  }, [pathname]);

  const pageMeta = PAGE_TITLES[pathname] || PAGE_TITLES['/dashboard'];

  return (
    <div className="dashboard-shell">
      <Sidebar isOpen={sidebarOpen} onClose={() => setSidebarOpen(false)} />

      <div className="dashboard-main">
        <DashboardHeader
          title={pageMeta.title}
          subtitle={pageMeta.subtitle}
          profile={user}
          onOpenSidebar={() => setSidebarOpen(true)}
        />

        <main className="dashboard-content">
          {isDemoUser && !demoBannerDismissed && (
            <div
              className="auth-alert auth-alert--info"
              role="status"
              style={{ marginBottom: '0.85rem', justifyContent: 'space-between', alignItems: 'center' }}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                <Info size={16} className="auth-alert__icon" aria-hidden="true" />
                <span>You&apos;re using the demo account — data may reset anytime.</span>
              </div>
              <button
                type="button"
                aria-label="Dismiss demo notice"
                onClick={() => setDemoBannerDismissed(true)}
                style={{ color: 'inherit', background: 'none', border: 'none', cursor: 'pointer', display: 'inline-flex' }}
              >
                <X size={16} />
              </button>
            </div>
          )}
          <BackendHealthBanner />
          <Outlet context={{ profile: user }} />
        </main>
      </div>
      <MobileBottomNav />
    </div>
  );
}
