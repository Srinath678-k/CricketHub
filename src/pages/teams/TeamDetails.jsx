import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  AlertCircle,
  ArrowLeft,
  Bell,
  BellOff,
  Check,
  CheckCircle2,
  Copy,
  MapPin,
  Shield,
  Trophy,
  UserPlus,
  Users,
  X,
} from 'lucide-react';
import EmptyState from '../../components/EmptyState';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import Modal from '../../components/Modal';
import { useAuth } from '../../context/AuthContext';
import { fetchTeamById } from '../../services/api/teamsApi';
import { fetchMatches } from '../../services/api/matchesApi';
import {
  fetchFollowingApi,
  followTeamApi,
  unfollowTeamApi,
} from '../../services/api/notificationsApi';
import {
  approveJoinRequestApi,
  fetchTeamJoinRequestsApi,
  rejectJoinRequestApi,
  submitJoinRequestApi,
} from '../../services/api/joinRequestsApi';
import {
  recordUserActivityApi,
  resolveUploadUrl,
} from '../../services/api/userProfileApi';
import { getInitials, PLAYER_ROLES } from '../../utils/cricketConstants';
import '../../styles/teams.css';
import '../../styles/profile.css';

const TABS = [
  { id: 'overview', label: 'Overview' },
  { id: 'players', label: 'Roster' },
  { id: 'matches', label: 'Matches' },
  { id: 'requests', label: 'Join Requests' },
];

export default function TeamDetails() {
  const { id } = useParams();
  const { isAuthenticated, isCaptainOf } = useAuth();

  const [team, setTeam] = useState(null);
  const [teamMatches, setTeamMatches] = useState([]);
  const [joinRequests, setJoinRequests] = useState([]);
  const [activeTab, setActiveTab] = useState('overview');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState({ type: '', message: '' });
  const [isFollowingTeam, setIsFollowingTeam] = useState(false);
  const [joinModalOpen, setJoinModalOpen] = useState(false);
  const [joinRole, setJoinRole] = useState('All-rounder');
  const [joinMessage, setJoinMessage] = useState('Requesting to join the squad.');

  const loadTeam = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [teamData, matchData] = await Promise.all([
        fetchTeamById(id),
        fetchMatches({ teamId: id, size: 12 }).catch(() => ({ items: [] })),
      ]);
      setTeam(teamData);
      setTeamMatches(matchData?.items || []);

      if (isAuthenticated && isCaptainOf(teamData)) {
        const reqs = await fetchTeamJoinRequestsApi(id).catch(() => []);
        setJoinRequests(reqs);
      }
    } catch (err) {
      setError(err.normalizedMessage || 'Unable to load team details.');
    } finally {
      setLoading(false);
    }
  }, [id, isAuthenticated, isCaptainOf]);

  useEffect(() => {
    loadTeam();
  }, [loadTeam]);

  useEffect(() => {
    if (!isAuthenticated || !team) return;
    fetchFollowingApi()
      .then((res) => {
        setIsFollowingTeam((res?.teams || []).some((t) => String(t.id) === String(id)));
      })
      .catch(() => { });

    recordUserActivityApi({
      entityType: 'TEAM',
      entityId: team.id,
      entityTitle: team.name,
      targetLink: `/teams/${team.id}`,
    }).catch(() => { });
  }, [isAuthenticated, id, team]);

  const handleToggleFollowTeam = async () => {
    if (!isAuthenticated) return;
    try {
      if (isFollowingTeam) {
        await unfollowTeamApi(id);
        setIsFollowingTeam(false);
      } else {
        await followTeamApi(id);
        setIsFollowingTeam(true);
      }
    } catch (err) {
      setFeedback({ type: 'error', message: err.normalizedMessage || 'Unable to update follow status.' });
    }
  };

  const handleRequestJoin = async (e) => {
    if (e) e.preventDefault();
    try {
      await submitJoinRequestApi(id, {
        preferredRole: joinRole,
        message: joinMessage.trim() || 'Requesting to join the squad.',
      });
      setJoinModalOpen(false);
      setFeedback({ type: 'success', message: 'Join request sent to the team captain.' });
    } catch (err) {
      setFeedback({ type: 'error', message: err.normalizedMessage || 'Unable to submit join request.' });
    }
  };

  const handleApprove = async (reqId) => {
    try {
      await approveJoinRequestApi(reqId);
      setFeedback({ type: 'success', message: 'Player approved and added to the squad.' });
      loadTeam();
    } catch (err) {
      setFeedback({ type: 'error', message: err.normalizedMessage || 'Unable to approve request.' });
    }
  };

  const handleReject = async (reqId) => {
    try {
      await rejectJoinRequestApi(reqId);
      setFeedback({ type: 'success', message: 'Join request rejected.' });
      loadTeam();
    } catch (err) {
      setFeedback({ type: 'error', message: err.normalizedMessage || 'Unable to reject request.' });
    }
  };

  const handleCopyInviteLink = () => {
    navigator.clipboard?.writeText(window.location.href);
    setFeedback({ type: 'success', message: 'Team invite link copied to clipboard.' });
  };

  if (loading) {
    return (
      <section className="section">
        <div className="container">
          <LoadingSkeleton count={3} />
        </div>
      </section>
    );
  }

  if (error || !team) {
    return (
      <section className="section">
        <div className="container">
          <EmptyState
            icon={Shield}
            title="Team Unavailable"
            reason={error || 'The requested team could not be found.'}
            primaryAction={{ label: 'Retry', onClick: loadTeam }}
            secondaryAction={{ label: 'Back to Teams', to: '/teams' }}
          />
        </div>
      </section>
    );
  }

  const squad = team.players || team.squadPlayers || [];
  const isCaptain = isCaptainOf(team);
  const logoSrc = resolveUploadUrl(team.logoUrl);

  return (
    <section className="section">
      <div className="container" style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem' }}>
        <div className="team-details-topbar">
          <Link to="/teams" className="btn btn-ghost">
            <ArrowLeft size={16} /> Back to Explore Teams
          </Link>
        </div>

        {feedback.message && (
          <div
            className={`auth-alert ${feedback.type === 'error' ? 'auth-alert--error' : 'auth-alert--success'}`}
            role="status"
          >
            {feedback.type === 'error' ? (
              <AlertCircle size={18} className="auth-alert__icon" />
            ) : (
              <CheckCircle2 size={18} className="auth-alert__icon" />
            )}
            <span>{feedback.message}</span>
          </div>
        )}

        {/* Team Hero */}
        <div className="team-hero">
          <div className="team-hero__left">
            <div className="team-hero__logo team-card__crest--emerald">
              {logoSrc ? (
                <img src={logoSrc} alt={`${team.name} logo`} />
              ) : (
                team.shortCode || getInitials(team.name)
              )}
            </div>
            <div>
              <h1 className="team-hero__title">{team.name}</h1>
              <div className="team-hero__meta">
                <span className="team-hero__meta-item">
                  <MapPin size={15} /> {team.location}{team.country ? `, ${team.country}` : ''}
                </span>
                <span className="team-hero__meta-item">
                  <Trophy size={15} /> {team.format} &bull; {team.category || 'Club'}
                </span>
                <span className="team-hero__meta-item">
                  <Users size={15} /> {squad.length}/{team.maxCapacity} Players
                </span>
              </div>
            </div>
          </div>

          <div style={{ display: 'flex', gap: '0.6rem', alignItems: 'center', flexWrap: 'wrap' }}>
            {isAuthenticated && (
              <button
                type="button"
                className={`btn ${isFollowingTeam ? 'btn-secondary' : 'btn-outline-accent'}`}
                onClick={handleToggleFollowTeam}
              >
                {isFollowingTeam ? <BellOff size={16} /> : <Bell size={16} />}
                {isFollowingTeam ? 'Following' : 'Follow'}
              </button>
            )}
            {isCaptain ? (
              <span className="dash-badge">
                <Shield size={14} /> Captain
              </span>
            ) : isAuthenticated ? (
              <button type="button" className="btn btn-primary" onClick={() => setJoinModalOpen(true)}>
                <UserPlus size={16} /> Request to Join
              </button>
            ) : (
              <Link to="/login" className="btn btn-primary">
                Sign in to Join
              </Link>
            )}
          </div>
        </div>

        {/* Tabs */}
        <div className="team-tabs" role="tablist" aria-label="Team Details Tabs">
          {TABS.filter((t) => t.id !== 'requests' || isCaptain).map((tab) => (
            <button
              key={tab.id}
              type="button"
              role="tab"
              aria-selected={activeTab === tab.id}
              onClick={() => setActiveTab(tab.id)}
              className={`team-tab ${activeTab === tab.id ? 'team-tab--active' : ''}`}
            >
              {tab.label}
              {tab.id === 'players' && ` (${squad.length})`}
              {tab.id === 'requests' && ` (${joinRequests.filter((r) => r.status === 'PENDING').length})`}
            </button>
          ))}
        </div>

        {activeTab === 'overview' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem' }}>
            <div className="dash-panel">
              <h2 className="dash-panel__title">Team Profile &amp; Leadership</h2>
              <p className="team-card__summary">
                {team.description || 'No team bio added yet.'}
              </p>
              <div className="info-list" style={{ marginTop: '1rem' }}>
                <div className="info-row">
                  <span className="info-row__label">Captain</span>
                  <span className="info-row__value">{team.captainName || 'Not assigned'}</span>
                </div>
                <div className="info-row">
                  <span className="info-row__label">Coach / Manager</span>
                  <span className="info-row__value">{team.coachName || 'Not assigned'}</span>
                </div>
                <div className="info-row">
                  <span className="info-row__label">Home Ground</span>
                  <span className="info-row__value">{team.homeGround || 'Not specified'}</span>
                </div>
                <div className="info-row">
                  <span className="info-row__label">Squad Capacity</span>
                  <span className="info-row__value">{squad.length} / {team.maxCapacity || 18}</span>
                </div>
              </div>
            </div>

            <div className="dash-panel">
              <h2 className="dash-panel__title" style={{ marginBottom: '0.85rem' }}>
                Team Performance Summary
              </h2>
              <div className="stats-grid">
                <div className="stat-card">
                  <span className="stat-card__label">Total Matches</span>
                  <strong className="stat-card__value">{teamMatches.length}</strong>
                </div>
                <div className="stat-card">
                  <span className="stat-card__label">Completed</span>
                  <strong className="stat-card__value">
                    {teamMatches.filter((m) => m.status === 'COMPLETED').length}
                  </strong>
                </div>
                <div className="stat-card">
                  <span className="stat-card__label">Wins</span>
                  <strong className="stat-card__value">
                    {teamMatches.filter((m) => m.winningTeamName && m.winningTeamName === team.name).length}
                  </strong>
                </div>
                <div className="stat-card">
                  <span className="stat-card__label">Upcoming</span>
                  <strong className="stat-card__value">
                    {teamMatches.filter((m) => m.status === 'UPCOMING' || m.status === 'LIVE').length}
                  </strong>
                </div>
              </div>
            </div>
          </div>
        )}

        {activeTab === 'players' && (
          <div className="dash-panel">
            <div className="dash-panel__header">
              <h2 className="dash-panel__title">Squad Roster ({squad.length})</h2>
              <button type="button" className="btn btn-sm btn-secondary" onClick={handleCopyInviteLink}>
                <Copy size={14} /> Copy Invite Link
              </button>
            </div>
            {squad.length === 0 ? (
              <EmptyState
                icon={Users}
                title="No players have joined yet"
                reason="Share your team invite link so players can request to join your squad."
                primaryAction={{ label: 'Copy Invite Link', onClick: handleCopyInviteLink }}
              />
            ) : (
              <div className="request-list">
                {squad.map((p) => (
                  <div key={p.id} className="request-row">
                    <div className="request-row__info">
                      <Link to={`/players/${p.id}`} className="request-row__title">
                        {p.fullName}
                      </Link>
                      <span className="request-row__meta">
                        {p.playingRole} &bull; {p.battingStyle || 'Batter'}
                      </span>
                    </div>
                    <Link to={`/players/${p.id}`} className="btn btn-sm btn-secondary">
                      Profile
                    </Link>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        {activeTab === 'matches' && (
          <div className="dash-panel">
            <div className="dash-panel__header">
              <h2 className="dash-panel__title">Team Matches ({teamMatches.length})</h2>
              {isCaptain && (
                <Link to="/matches/create" className="btn btn-sm btn-primary">
                  Schedule Match
                </Link>
              )}
            </div>
            {teamMatches.length === 0 ? (
              <EmptyState
                icon={Trophy}
                title="No matches yet"
                reason="Schedule a fixture to start tracking team results and recent form."
                primaryAction={
                  isCaptain
                    ? { label: 'Schedule Match', to: '/matches/create' }
                    : { label: 'Browse All Matches', to: '/matches' }
                }
              />
            ) : (
              <div className="request-list">
                {teamMatches.map((m) => (
                  <div key={m.id} className="request-row">
                    <div className="request-row__info">
                      <Link to={`/matches/${m.id}`} className="request-row__title">
                        {m.team1Name} vs {m.team2Name}
                      </Link>
                      <span className="request-row__meta">
                        {m.matchDate} {m.matchTime} &bull; {m.venue} &bull; {m.resultSummary || m.status}
                      </span>
                    </div>
                    <span className="dash-badge dash-badge--neutral">{m.status}</span>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        {activeTab === 'requests' && isCaptain && (
          <div className="dash-panel">
            <h2 className="dash-panel__title">Join Requests ({joinRequests.length})</h2>
            {joinRequests.length === 0 ? (
              <p className="team-card__summary">No join requests received yet.</p>
            ) : (
              <div className="request-list">
                {joinRequests.map((req) => (
                  <div key={req.id} className="request-row">
                    <div className="request-row__info">
                      <span className="request-row__title">{req.fullName} (@{req.username})</span>
                      <span className="request-row__meta">
                        {req.preferredRole} &bull; {req.message || 'No message'} &bull; {req.status}
                      </span>
                    </div>
                    {req.status === 'PENDING' ? (
                      <div className="request-row__actions">
                        <button
                          type="button"
                          className="btn btn-sm btn-primary"
                          onClick={() => handleApprove(req.id)}
                        >
                          <Check size={14} /> Approve
                        </button>
                        <button
                          type="button"
                          className="btn btn-sm btn-ghost"
                          onClick={() => handleReject(req.id)}
                        >
                          <X size={14} /> Reject
                        </button>
                      </div>
                    ) : (
                      <span className="dash-badge dash-badge--neutral">{req.status}</span>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>
        )}
      </div>

      <Modal
        isOpen={joinModalOpen}
        onClose={() => setJoinModalOpen(false)}
        title={`Request to Join ${team.name}`}
      >
        <form onSubmit={handleRequestJoin} style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
          <div className="form-field">
            <label htmlFor="join-role" className="form-field__label">Preferred Role</label>
            <select
              id="join-role"
              className="form-field__select"
              value={joinRole}
              onChange={(e) => setJoinRole(e.target.value)}
            >
              {PLAYER_ROLES.map((r) => (
                <option key={r} value={r}>{r}</option>
              ))}
            </select>
          </div>

          <div className="form-field">
            <label htmlFor="join-message" className="form-field__label">Message to Captain</label>
            <textarea
              id="join-message"
              rows={3}
              className="form-field__textarea"
              value={joinMessage}
              onChange={(e) => setJoinMessage(e.target.value)}
              placeholder="Share your batting/bowling experience or availability..."
            />
          </div>

          <div style={{ display: 'flex', gap: '0.75rem', justifyContent: 'flex-end' }}>
            <button type="button" className="btn btn-ghost" onClick={() => setJoinModalOpen(false)}>
              Cancel
            </button>
            <button type="submit" className="btn btn-primary">
              <UserPlus size={16} /> Send Request
            </button>
          </div>
        </form>
      </Modal>
    </section>
  );
}
