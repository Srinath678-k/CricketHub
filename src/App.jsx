import { lazy, Suspense } from 'react';
import { BrowserRouter, Routes, Route } from 'react-router-dom';
import MainLayout from './layouts/MainLayout';
import DashboardLayout from './layouts/DashboardLayout';
import ProtectedRoute from './components/ProtectedRoute';
import LoadingSkeleton from './components/LoadingSkeleton';
import { ToastProvider } from './context/ToastContext';
import Home from './pages/Home';
import Login from './pages/Login';
import Register from './pages/Register';
import ForgotPassword from './pages/ForgotPassword';
import ExploreTeams from './pages/teams/ExploreTeams';
import TeamDetails from './pages/teams/TeamDetails';
import CreateTeam from './pages/teams/CreateTeam';
import Players from './pages/players/Players';
import Matches from './pages/matches/Matches';
import CreateMatch from './pages/matches/CreateMatch';
import MatchDetails from './pages/matches/MatchDetails';
import Tournaments from './pages/tournaments/Tournaments';
import CreateTournament from './pages/tournaments/CreateTournament';
import RegisterTournament from './pages/tournaments/RegisterTournament';
import GlobalSearch from './pages/GlobalSearch';
import Notifications from './pages/Notifications';
import Dashboard from './pages/dashboard/Dashboard';
import PlayerProfile from './pages/dashboard/PlayerProfile';
import MyTeams from './pages/dashboard/MyTeams';
import UserSettings from './pages/dashboard/UserSettings';
import NotificationSettings from './pages/dashboard/NotificationSettings';
import Favorites from './pages/dashboard/Favorites';
import PersonalizedFeed from './pages/dashboard/PersonalizedFeed';
import ActivityHistory from './pages/dashboard/ActivityHistory';
import PersonalizationSettings from './pages/dashboard/PersonalizationSettings';
import NotFound from './pages/NotFound';

const PlayerDetails = lazy(() => import('./pages/players/PlayerDetails'));
const Rankings = lazy(() => import('./pages/rankings/Rankings'));
const PlayerComparison = lazy(() => import('./pages/rankings/PlayerComparison'));
const LiveScoring = lazy(() => import('./pages/matches/LiveScoring'));
const TournamentDashboard = lazy(() => import('./pages/tournaments/TournamentDashboard'));
const TournamentDetails = lazy(() => import('./pages/tournaments/TournamentDetails'));
const EditProfile = lazy(() => import('./pages/dashboard/EditProfile'));
const PlayerStatistics = lazy(() => import('./pages/dashboard/PlayerStatistics'));
const AdminDashboard = lazy(() => import('./pages/admin/AdminDashboard'));

export default function App() {
  return (
    <ToastProvider>
      <BrowserRouter basename={import.meta.env.BASE_URL}>
        <Suspense fallback={<div className="container" style={{ paddingBlock: '3rem' }}><LoadingSkeleton count={3} /></div>}>
        <Routes>
        <Route element={<MainLayout />}>
          <Route path="/" element={<Home />} />
          <Route path="/search" element={<GlobalSearch />} />
          <Route path="/notifications" element={<ProtectedRoute><Notifications /></ProtectedRoute>} />
          <Route path="/players" element={<Players />} />
          <Route path="/players/:id" element={<PlayerDetails />} />
          <Route path="/rankings" element={<Rankings />} />
          <Route path="/compare" element={<PlayerComparison />} />
          <Route path="/teams" element={<ExploreTeams />} />
          <Route path="/teams/create" element={<ProtectedRoute><CreateTeam /></ProtectedRoute>} />
          <Route path="/teams/:id" element={<TeamDetails />} />
          <Route path="/matches" element={<Matches />} />
          <Route path="/matches/create" element={<ProtectedRoute><CreateMatch /></ProtectedRoute>} />
          <Route path="/matches/:id" element={<MatchDetails />} />
          <Route path="/matches/:id/live" element={<LiveScoring />} />
          <Route path="/tournaments" element={<Tournaments />} />
          <Route path="/tournaments/dashboard" element={<TournamentDashboard />} />
          <Route path="/tournaments/create" element={<ProtectedRoute><CreateTournament /></ProtectedRoute>} />
          <Route path="/tournaments/:id" element={<TournamentDetails />} />
          <Route path="/tournaments/:id/register" element={<ProtectedRoute><RegisterTournament /></ProtectedRoute>} />
          <Route path="/login" element={<Login />} />
          <Route path="/register" element={<Register />} />
          <Route path="/forgot-password" element={<ForgotPassword />} />
          <Route path="*" element={<NotFound />} />
        </Route>

        <Route
          path="/dashboard"
          element={
            <ProtectedRoute>
              <DashboardLayout />
            </ProtectedRoute>
          }
        >
          <Route index element={<Dashboard />} />
          <Route path="profile" element={<PlayerProfile />} />
          <Route path="profile/edit" element={<EditProfile />} />
          <Route path="statistics" element={<PlayerStatistics />} />
          <Route path="teams" element={<MyTeams />} />
          <Route path="feed" element={<PersonalizedFeed />} />
          <Route path="favorites/teams" element={<Favorites initialTab="teams" />} />
          <Route path="favorites/players" element={<Favorites initialTab="players" />} />
          <Route path="favorites/tournaments" element={<Favorites initialTab="tournaments" />} />
          <Route path="activity" element={<ActivityHistory />} />
          <Route path="personalization" element={<PersonalizationSettings />} />
          <Route path="settings" element={<UserSettings />} />
          <Route path="notification-settings" element={<NotificationSettings />} />
          <Route path="admin" element={<AdminDashboard />} />
        </Route>
        <Route
          path="/admin"
          element={
            <ProtectedRoute>
              <DashboardLayout />
            </ProtectedRoute>
          }
        >
          <Route index element={<AdminDashboard />} />
        </Route>
      </Routes>
        </Suspense>
      </BrowserRouter>
    </ToastProvider>
  );
}
