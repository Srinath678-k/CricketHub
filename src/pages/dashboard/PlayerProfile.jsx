import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertCircle,
  BarChart3,
  Calendar,
  Globe,
  Heart,
  Mail,
  Pencil,
  Phone,
  Shield,
  SlidersHorizontal,
  Trophy,
  User,
  Users,
} from 'lucide-react';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import { getInitials } from '../../utils/cricketConstants';
import { fetchMyProfileApi, resolveUploadUrl } from '../../services/api/userProfileApi';
import '../../styles/profile.css';

function formatField(value, fallback = 'Not provided') {
  const trimmed = String(value ?? '').trim();
  return trimmed || fallback;
}

export default function PlayerProfile() {
  const [profile, setProfile] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [avatarBroken, setAvatarBroken] = useState(false);
  const [coverBroken, setCoverBroken] = useState(false);

  useEffect(() => {
    let active = true;
    setLoading(true);
    fetchMyProfileApi()
      .then((data) => {
        if (active) {
          setProfile(data);
          setAvatarBroken(false);
          setCoverBroken(false);
        }
      })
      .catch((err) => {
        if (active) setError(err.normalizedMessage || 'Unable to load profile.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  if (loading) {
    return <LoadingSkeleton count={3} />;
  }

  const displayName = formatField(profile?.fullName, 'CricketHub User');
  const avatarSrc = !avatarBroken ? resolveUploadUrl(profile?.profilePictureUrl) : '';
  const coverSrc = !coverBroken ? resolveUploadUrl(profile?.profileCoverUrl) : '';

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '1.5rem' }}>
      {error && (
        <div className="auth-alert auth-alert--error" role="alert">
          <AlertCircle size={18} className="auth-alert__icon" />
          <span>{error}</span>
        </div>
      )}

      {/* Sports Profile Cover + Overlapping Avatar Card */}
      <section className="profile-cover-card" aria-label="Player Profile Header">
        <div className="profile-cover-banner">
          {coverSrc ? (
            <img
              src={coverSrc}
              alt={`${displayName} profile cover`}
              className="profile-cover-banner__img"
              onError={() => setCoverBroken(true)}
            />
          ) : (
            <div className="profile-cover-banner__placeholder" aria-hidden="true" />
          )}
        </div>

        <div className="profile-cover-header">
          <div className="profile-cover-identity">
            <div className="profile-cover-avatar">
              {avatarSrc ? (
                <img
                  src={avatarSrc}
                  alt={displayName}
                  onError={() => setAvatarBroken(true)}
                />
              ) : (
                getInitials(displayName)
              )}
            </div>

            <div className="profile-cover-meta">
              <h1 className="profile-hero-card__name">{displayName}</h1>
              <p className="profile-hero-card__role">
                @{formatField(profile?.username, 'user')} &middot; {formatField(profile?.country, 'Country not set')}
              </p>
              <div className="profile-summary__badges" style={{ marginTop: '0.55rem' }}>
                <span className="dash-badge">{formatField(profile?.favoriteFormat, 'T20')}</span>
                <span className="dash-badge dash-badge--neutral">
                  {formatField(profile?.accountRole, 'PLAYER')}
                </span>
              </div>
            </div>
          </div>

          <div className="profile-cover-actions">
            <Link to="/dashboard/profile/edit" className="btn btn-primary">
              <Pencil size={16} /> Edit Profile
            </Link>
          </div>
        </div>
      </section>

      <div className="profile-sections-grid">
        <section className="dash-panel" aria-label="Account Information">
          <div className="dash-panel__header">
            <h2 className="dash-panel__title">Personal &amp; Account Information</h2>
          </div>

          <div className="info-list">
            <div className="info-row">
              <span className="info-row__label"><User size={15} /> Full Name</span>
              <span className="info-row__value">{formatField(profile?.fullName)}</span>
            </div>
            <div className="info-row">
              <span className="info-row__label"><User size={15} /> Username</span>
              <span className="info-row__value">@{formatField(profile?.username)}</span>
            </div>
            <div className="info-row">
              <span className="info-row__label"><Phone size={15} /> Mobile Number</span>
              <span className="info-row__value">{formatField(profile?.phone)}</span>
            </div>
            <div className="info-row">
              <span className="info-row__label"><Mail size={15} /> Email Address</span>
              <span className="info-row__value">{formatField(profile?.email)}</span>
            </div>
            <div className="info-row">
              <span className="info-row__label"><Calendar size={15} /> Date of Birth</span>
              <span className="info-row__value">{formatField(profile?.dateOfBirth)}</span>
            </div>
            <div className="info-row">
              <span className="info-row__label"><Globe size={15} /> Country</span>
              <span className="info-row__value">{formatField(profile?.country)}</span>
            </div>
            <div className="info-row">
              <span className="info-row__label"><Trophy size={15} /> Favorite Format</span>
              <span className="info-row__value">{formatField(profile?.favoriteFormat)}</span>
            </div>
            <div className="info-row">
              <span className="info-row__label"><Shield size={15} /> Account Role</span>
              <span className="info-row__value">{formatField(profile?.accountRole)}</span>
            </div>
            <div className="info-row">
              <span className="info-row__label"><Calendar size={15} /> Member Since</span>
              <span className="info-row__value">
                {profile?.createdAt ? new Date(profile.createdAt).toLocaleDateString() : 'Not available'}
              </span>
            </div>
          </div>
        </section>

        <section className="dash-panel" aria-label="Short Bio & Cricket Links">
          <div className="dash-panel__header">
            <h2 className="dash-panel__title">Player Bio &amp; Shortcuts</h2>
          </div>
          <p className="info-bio">
            {formatField(profile?.bio, 'No bio added yet. Click Edit Profile to introduce yourself.')}
          </p>
          <div className="profile-shortcut-grid">
            <Link to="/dashboard/statistics" className="btn btn-secondary">
              <BarChart3 size={16} /> Player Statistics
            </Link>
            <Link to="/dashboard/teams" className="btn btn-secondary">
              <Users size={16} /> My Teams
            </Link>
            <Link to="/dashboard/favorites/teams" className="btn btn-secondary">
              <Heart size={16} /> Favorites
            </Link>
            <Link to="/dashboard/personalization" className="btn btn-secondary">
              <SlidersHorizontal size={16} /> Preferences
            </Link>
          </div>
        </section>
      </div>
    </div>
  );
}
