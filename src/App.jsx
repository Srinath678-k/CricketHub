import { lazy, Suspense } from 'react';
import { BrowserRouter, Routes, Route } from 'react-router-dom';
import MainLayout from './layouts/MainLayout';
import DashboardLayout from './layouts/DashboardLayout';
import ProtectedRoute from './components/ProtectedRoute';
import LoadingSkeleton from './components/LoadingSkeleton';
import { ToastProvider } from './context/ToastContext';
import { NotificationProvider } from './context/NotificationContext';
import Home from './pages/Home';
import Login from './pages/Login';
import Register from './pages/Register';
import ForgotPassword from './pages/ForgotPassword';
import VerifyEmail from './pages/VerifyEmail';
import ResetPassword from './pages/ResetPassword';
import NotFound from './pages/NotFound';

const ExploreTeams = lazy(() => import('./pages/teams/ExploreTeams'));
const TeamDetails = lazy(() => import('./pages/teams/TeamDetails'));
const CreateTeam = lazy(() => import('./pages/teams/CreateTeam'));
const Players = lazy(() => import('./pages/players/Players'));
const Matches = lazy(() => import('./pages/matches/Matches'));
const CreateMatch = lazy(() => import('./pages/matches/CreateMatch'));
const MatchDetails = lazy(() => import('./pages/matches/MatchDetails'));
const Tournaments = lazy(() => import('./pages/tournaments/Tournaments'));
const CreateTournament = lazy(() => import('./pages/tournaments/CreateTournament'));
const RegisterTournament = lazy(() => import('./pages/tournaments/RegisterTournament'));
const GlobalSearch = lazy(() => import('./pages/GlobalSearch'));
const Notifications = lazy(() => import('./pages/Notifications'));
const Dashboard = lazy(() => import('./pages/dashboard/Dashboard'));
const PlayerProfile = lazy(() => import('./pages/dashboard/PlayerProfile'));
const MyTeams = lazy(() => import('./pages/dashboard/MyTeams'));
const UserSettings = lazy(() => import('./pages/dashboard/UserSettings'));
const NotificationSettings = lazy(() => import('./pages/dashboard/NotificationSettings'));
const Favorites = lazy(() => import('./pages/dashboard/Favorites'));
const PersonalizedFeed = lazy(() => import('./pages/dashboard/PersonalizedFeed'));
const ActivityHistory = lazy(() => import('./pages/dashboard/ActivityHistory'));
const PersonalizationSettings = lazy(() => import('./pages/dashboard/PersonalizationSettings'));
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
      <NotificationProvider>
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
          <Route path="/verify-email" element={<VerifyEmail />} />
          <Route path="/reset-password" element={<ResetPassword />} />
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
      </NotificationProvider>
    </ToastProvider>
  );
}
