import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  AlertCircle,
  Camera,
  CheckCircle2,
  ImagePlus,
  KeyRound,
  Save,
  Trash2,
  Upload,
  X,
} from 'lucide-react';
import FormInput from '../../components/FormInput';
import PasswordInput from '../../components/PasswordInput';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import { CRICKET_FORMATS, getInitials } from '../../utils/cricketConstants';
import {
  changePasswordApi,
  fetchMyProfileApi,
  removeCoverImageApi,
  removeProfilePictureApi,
  resolveUploadUrl,
  updateMyProfileApi,
  uploadCoverImageApi,
  uploadProfilePictureApi,
} from '../../services/api/userProfileApi';
import '../../styles/profile.css';

const MAX_IMAGE_BYTES = 2 * 1024 * 1024;
const ALLOWED_MIME_TYPES = ['image/jpeg', 'image/png', 'image/webp'];

function validateImageFile(file, label) {
  if (!file) return `Please select a ${label} file.`;
  if (!ALLOWED_MIME_TYPES.includes(file.type)) {
    return 'Only JPG, PNG, or WEBP images are allowed.';
  }
  if (file.size > MAX_IMAGE_BYTES) {
    return `${label} must be 2 MB or smaller.`;
  }
  return '';
}

export default function EditProfile() {
  const avatarInputRef = useRef(null);
  const coverInputRef = useRef(null);

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const [uploadingPhoto, setUploadingPhoto] = useState(false);
  const [photoProgress, setPhotoProgress] = useState(0);
  const [pendingAvatarFile, setPendingAvatarFile] = useState(null);
  const [pendingAvatarPreview, setPendingAvatarPreview] = useState('');
  const [avatarBroken, setAvatarBroken] = useState(false);

  const [uploadingCover, setUploadingCover] = useState(false);
  const [coverProgress, setCoverProgress] = useState(0);
  const [pendingCoverFile, setPendingCoverFile] = useState(null);
  const [pendingCoverPreview, setPendingCoverPreview] = useState('');
  const [coverBroken, setCoverBroken] = useState(false);

  const [profile, setProfile] = useState(null);
  const [formValues, setFormValues] = useState({
    fullName: '',
    username: '',
    dateOfBirth: '',
    country: '',
    favoriteFormat: 'T20',
    bio: '',
  });
  const [error, setError] = useState('');
  const [photoError, setPhotoError] = useState('');
  const [coverError, setCoverError] = useState('');
  const [saveSuccess, setSaveSuccess] = useState('');

  const [passwordForm, setPasswordForm] = useState({
    currentPassword: '',
    newPassword: '',
    confirmPassword: '',
  });
  const [passwordMessage, setPasswordMessage] = useState('');
  const [passwordError, setPasswordError] = useState('');

  const syncProfileState = (data) => {
    setProfile(data);
    setAvatarBroken(false);
    setCoverBroken(false);
    setFormValues({
      fullName: data.fullName || '',
      username: data.username || '',
      dateOfBirth: data.dateOfBirth || '',
      country: data.country || '',
      favoriteFormat: data.favoriteFormat || 'T20',
      bio: data.bio || '',
    });
  };

  useEffect(() => {
    let active = true;
    setLoading(true);
    fetchMyProfileApi()
      .then((data) => {
        if (active && data) syncProfileState(data);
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

  useEffect(() => {
    return () => {
      if (pendingAvatarPreview) URL.revokeObjectURL(pendingAvatarPreview);
    };
  }, [pendingAvatarPreview]);

  useEffect(() => {
    return () => {
      if (pendingCoverPreview) URL.revokeObjectURL(pendingCoverPreview);
    };
  }, [pendingCoverPreview]);

  const handleSelectAvatar = (event) => {
    const file = event.target.files?.[0];
    if (!file) return;
    const msg = validateImageFile(file, 'Profile picture');
    if (msg) {
      setPhotoError(msg);
      return;
    }
    setPhotoError('');
    setSaveSuccess('');
    if (pendingAvatarPreview) URL.revokeObjectURL(pendingAvatarPreview);
    setPendingAvatarFile(file);
    setPendingAvatarPreview(URL.createObjectURL(file));
  };

  const handleUploadAvatar = async () => {
    if (!pendingAvatarFile) return;
    setPhotoError('');
    setSaveSuccess('');
    setUploadingPhoto(true);
    setPhotoProgress(10);
    try {
      const updated = await uploadProfilePictureApi(pendingAvatarFile, setPhotoProgress);
      syncProfileState(updated);
      setPendingAvatarFile(null);
      setPendingAvatarPreview('');
      if (avatarInputRef.current) avatarInputRef.current.value = '';
      setSaveSuccess('Profile picture uploaded and saved.');
    } catch (err) {
      setPhotoError(err.normalizedMessage || 'Failed to upload profile picture.');
    } finally {
      setUploadingPhoto(false);
      setPhotoProgress(0);
    }
  };

  const handleRemoveAvatar = async () => {
    setPhotoError('');
    setSaveSuccess('');
    if (pendingAvatarFile) {
      setPendingAvatarFile(null);
      setPendingAvatarPreview('');
      if (avatarInputRef.current) avatarInputRef.current.value = '';
      return;
    }
    setUploadingPhoto(true);
    try {
      const updated = await removeProfilePictureApi();
      syncProfileState(updated);
      setSaveSuccess('Profile picture removed.');
    } catch (err) {
      setPhotoError(err.normalizedMessage || 'Failed to remove profile picture.');
    } finally {
      setUploadingPhoto(false);
    }
  };

  const handleSelectCover = (event) => {
    const file = event.target.files?.[0];
    if (!file) return;
    const msg = validateImageFile(file, 'Cover image');
    if (msg) {
      setCoverError(msg);
      return;
    }
    setCoverError('');
    setSaveSuccess('');
    if (pendingCoverPreview) URL.revokeObjectURL(pendingCoverPreview);
    setPendingCoverFile(file);
    setPendingCoverPreview(URL.createObjectURL(file));
  };

  const handleUploadCover = async () => {
    if (!pendingCoverFile) return;
    setCoverError('');
    setSaveSuccess('');
    setUploadingCover(true);
    setCoverProgress(10);
    try {
      const updated = await uploadCoverImageApi(pendingCoverFile, setCoverProgress);
      syncProfileState(updated);
      setPendingCoverFile(null);
      setPendingCoverPreview('');
      if (coverInputRef.current) coverInputRef.current.value = '';
      setSaveSuccess('Cover image uploaded and saved.');
    } catch (err) {
      setCoverError(err.normalizedMessage || 'Failed to upload cover image.');
    } finally {
      setUploadingCover(false);
      setCoverProgress(0);
    }
  };

  const handleRemoveCover = async () => {
    setCoverError('');
    setSaveSuccess('');
    if (pendingCoverFile) {
      setPendingCoverFile(null);
      setPendingCoverPreview('');
      if (coverInputRef.current) coverInputRef.current.value = '';
      return;
    }
    setUploadingCover(true);
    try {
      const updated = await removeCoverImageApi();
      syncProfileState(updated);
      setSaveSuccess('Cover image removed.');
    } catch (err) {
      setCoverError(err.normalizedMessage || 'Failed to remove cover image.');
    } finally {
      setUploadingCover(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setSaveSuccess('');
    if (!formValues.fullName.trim() || formValues.fullName.trim().length < 2) {
      setError('Full name must be at least 2 characters.');
      return;
    }
    if (!formValues.username.trim() || formValues.username.trim().length < 3) {
      setError('Username must be at least 3 characters.');
      return;
    }

    setSaving(true);
    try {
      const updated = await updateMyProfileApi({
        fullName: formValues.fullName.trim(),
        username: formValues.username.trim(),
        dateOfBirth: formValues.dateOfBirth || null,
        country: formValues.country.trim() || null,
        favoriteFormat: formValues.favoriteFormat || 'T20',
        bio: formValues.bio.trim() || null,
      });
      syncProfileState(updated);
      setSaveSuccess('Profile updated successfully.');
    } catch (err) {
      setError(err.normalizedMessage || 'Unable to update profile.');
    } finally {
      setSaving(false);
    }
  };

  const handlePasswordSubmit = async (e) => {
    e.preventDefault();
    setPasswordError('');
    setPasswordMessage('');
    if (!passwordForm.currentPassword || passwordForm.newPassword.length < 8) {
      setPasswordError('New password must be at least 8 characters.');
      return;
    }
    if (passwordForm.newPassword !== passwordForm.confirmPassword) {
      setPasswordError('New password and confirmation do not match.');
      return;
    }
    try {
      await changePasswordApi(passwordForm);
      setPasswordForm({ currentPassword: '', newPassword: '', confirmPassword: '' });
      setPasswordMessage('Password changed successfully.');
    } catch (err) {
      setPasswordError(err.normalizedMessage || 'Unable to change password.');
    }
  };

  if (loading) {
    return <LoadingSkeleton count={3} />;
  }

  const avatarSrc =
    pendingAvatarPreview || (!avatarBroken ? resolveUploadUrl(profile?.profilePictureUrl) : '');
  const coverSrc =
    pendingCoverPreview || (!coverBroken ? resolveUploadUrl(profile?.profileCoverUrl) : '');

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '1.35rem' }}>
      {error && (
        <div className="auth-alert auth-alert--error" role="alert">
          <AlertCircle size={18} className="auth-alert__icon" />
          <span>{error}</span>
        </div>
      )}

      {saveSuccess && (
        <div className="auth-alert auth-alert--success" role="status">
          <CheckCircle2 size={18} className="auth-alert__icon" />
          <span>{saveSuccess}</span>
        </div>
      )}

      {/* 1. Cover Banner Section */}
      <section className="dash-panel" aria-label="Cover Image Editor">
        <div className="dash-panel__header">
          <h1 className="dash-panel__title">Profile Cover Banner</h1>
          <Link to="/dashboard/profile" className="btn btn-ghost">
            <X size={16} /> Back to Profile
          </Link>
        </div>

        <div className="cover-upload-preview">
          {coverSrc ? (
            <img
              src={coverSrc}
              alt="Cover preview"
              className="profile-cover-banner__img"
              onError={() => setCoverBroken(true)}
            />
          ) : (
            <div className="profile-cover-banner__placeholder">
              <span>No cover banner selected</span>
            </div>
          )}
        </div>

        <div className="avatar-upload-box__actions" style={{ marginTop: '0.9rem' }}>
          <input
            ref={coverInputRef}
            type="file"
            accept="image/jpeg,image/png,image/webp"
            onChange={handleSelectCover}
            className="sr-only"
            id="cover-file-input"
          />
          <label htmlFor="cover-file-input" className="btn btn-secondary">
            <ImagePlus size={16} />
            {profile?.profileCoverUrl ? 'Replace Cover' : 'Choose Cover'}
          </label>

          {pendingCoverFile && (
            <button
              type="button"
              className="btn btn-primary"
              onClick={handleUploadCover}
              disabled={uploadingCover}
            >
              <Upload size={16} />
              {uploadingCover ? `Uploading ${coverProgress}%...` : 'Save Cover'}
            </button>
          )}

          {(profile?.profileCoverUrl || pendingCoverFile) && (
            <button
              type="button"
              className="btn btn-ghost"
              onClick={handleRemoveCover}
              disabled={uploadingCover}
            >
              <Trash2 size={16} />
              {pendingCoverFile ? 'Cancel Preview' : 'Remove Cover'}
            </button>
          )}
        </div>

        {uploadingCover && (
          <div className="upload-progress-track" role="progressbar" aria-valuenow={coverProgress} aria-valuemin={0} aria-valuemax={100}>
            <div className="upload-progress-fill" style={{ width: `${coverProgress}%` }} />
          </div>
        )}

        <p className="avatar-upload-box__hint" style={{ marginTop: '0.5rem' }}>
          Wide landscape image recommended (JPG, PNG, or WEBP up to 2 MB).
        </p>
        {coverError && <p className="form-field__error">{coverError}</p>}
      </section>

      {/* 2. Profile Picture Section */}
      <section className="dash-panel" aria-label="Profile Picture Editor">
        <div className="dash-panel__header">
          <h2 className="dash-panel__title">Profile Picture</h2>
        </div>

        <div className="avatar-upload-box">
          <div className="profile-avatar-lg">
            {avatarSrc ? (
              <img
                src={avatarSrc}
                alt={formValues.fullName || 'Avatar'}
                onError={() => setAvatarBroken(true)}
              />
            ) : (
              getInitials(formValues.fullName || 'User')
            )}
          </div>

          <div className="avatar-upload-box__controls">
            <div className="avatar-upload-box__actions">
              <input
                ref={avatarInputRef}
                type="file"
                accept="image/jpeg,image/png,image/webp"
                onChange={handleSelectAvatar}
                className="sr-only"
                id="avatar-file-input"
              />
              <label htmlFor="avatar-file-input" className="btn btn-secondary">
                <Camera size={16} />
                {profile?.profilePictureUrl ? 'Change Photo' : 'Choose Photo'}
              </label>

              {pendingAvatarFile && (
                <button
                  type="button"
                  className="btn btn-primary"
                  onClick={handleUploadAvatar}
                  disabled={uploadingPhoto}
                >
                  <Upload size={16} />
                  {uploadingPhoto ? `Uploading ${photoProgress}%...` : 'Save Photo'}
                </button>
              )}

              {(profile?.profilePictureUrl || pendingAvatarFile) && (
                <button
                  type="button"
                  className="btn btn-ghost"
                  onClick={handleRemoveAvatar}
                  disabled={uploadingPhoto}
                >
                  <Trash2 size={16} />
                  {pendingAvatarFile ? 'Cancel Preview' : 'Remove Photo'}
                </button>
              )}
            </div>

            {uploadingPhoto && (
              <div className="upload-progress-track" role="progressbar" aria-valuenow={photoProgress} aria-valuemin={0} aria-valuemax={100}>
                <div className="upload-progress-fill" style={{ width: `${photoProgress}%` }} />
              </div>
            )}

            <p className="avatar-upload-box__hint">
              JPG, PNG, or WEBP up to 2 MB. Preview before saving.
            </p>
            {photoError && <p className="form-field__error">{photoError}</p>}
          </div>
        </div>
      </section>

      {/* 3. Personal, Cricket Info & Bio */}
      <form className="edit-profile-form" onSubmit={handleSubmit} noValidate>
        <section className="dash-panel" aria-label="Personal and Cricket Details">
          <div className="dash-panel__header">
            <h2 className="dash-panel__title">Personal &amp; Cricket Information</h2>
          </div>

          <div className="form-grid-2">
            <FormInput
              id="profile-fullName"
              name="fullName"
              label="Full Name"
              value={formValues.fullName}
              onChange={(e) => setFormValues((p) => ({ ...p, fullName: e.target.value }))}
              required
            />

            <FormInput
              id="profile-username"
              name="username"
              label="Username"
              value={formValues.username}
              onChange={(e) => setFormValues((p) => ({ ...p, username: e.target.value }))}
              required
            />

            <div className="form-field">
              <label htmlFor="profile-phone-ro" className="form-field__label">
                Mobile Number (Verified)
              </label>
              <input
                id="profile-phone-ro"
                type="text"
                className="form-field__input"
                value={profile?.phone || 'Not linked'}
                disabled
              />
            </div>

            <div className="form-field">
              <label htmlFor="profile-email-ro" className="form-field__label">
                Email (Locked)
              </label>
              <input
                id="profile-email-ro"
                type="email"
                className="form-field__input"
                value={profile?.email || 'Not provided'}
                disabled
              />
            </div>

            <FormInput
              id="profile-dob"
              name="dateOfBirth"
              type="date"
              label="Date of Birth (Optional)"
              value={formValues.dateOfBirth || ''}
              onChange={(e) => setFormValues((p) => ({ ...p, dateOfBirth: e.target.value }))}
            />

            <FormInput
              id="profile-country"
              name="country"
              label="Country"
              placeholder="e.g., India"
              value={formValues.country}
              onChange={(e) => setFormValues((p) => ({ ...p, country: e.target.value }))}
            />

            <div className="form-field">
              <label htmlFor="profile-format" className="form-field__label">
                Favorite Cricket Format
              </label>
              <select
                id="profile-format"
                name="favoriteFormat"
                className="form-field__select"
                value={formValues.favoriteFormat}
                onChange={(e) => setFormValues((p) => ({ ...p, favoriteFormat: e.target.value }))}
              >
                {CRICKET_FORMATS.map((f) => (
                  <option key={f} value={f}>
                    {f}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="form-field" style={{ marginTop: '1rem' }}>
            <label htmlFor="profile-bio" className="form-field__label">
              Short Bio
            </label>
            <textarea
              id="profile-bio"
              rows={3}
              maxLength={500}
              className="form-field__textarea"
              placeholder="Tell the CricketHub community about your favorite cricket moments..."
              value={formValues.bio}
              onChange={(e) => setFormValues((p) => ({ ...p, bio: e.target.value }))}
            />
          </div>

          <div className="edit-form-actions" style={{ marginTop: '1.25rem' }}>
            <Link to="/dashboard/profile" className="btn btn-ghost">
              Cancel
            </Link>
            <button type="submit" className="btn btn-primary btn-lg" disabled={saving}>
              <Save size={17} /> {saving ? 'Saving...' : 'Save Profile'}
            </button>
          </div>
        </section>
      </form>

      {/* 4. Change Password */}
      <form className="dash-panel" onSubmit={handlePasswordSubmit} noValidate>
        <div className="dash-panel__header">
          <h2 className="dash-panel__title" style={{ display: 'flex', alignItems: 'center', gap: '0.45rem' }}>
            <KeyRound size={18} /> Change Password
          </h2>
        </div>

        {passwordError && (
          <div className="auth-alert auth-alert--error" role="alert">
            <AlertCircle size={18} className="auth-alert__icon" />
            <span>{passwordError}</span>
          </div>
        )}

        {passwordMessage && (
          <div className="auth-alert auth-alert--success" role="status">
            <CheckCircle2 size={18} className="auth-alert__icon" />
            <span>{passwordMessage}</span>
          </div>
        )}

        <div className="form-grid-2">
          <PasswordInput
            id="pwd-current"
            name="currentPassword"
            label="Current Password"
            value={passwordForm.currentPassword}
            onChange={(e) => setPasswordForm((p) => ({ ...p, currentPassword: e.target.value }))}
            required
          />
          <PasswordInput
            id="pwd-new"
            name="newPassword"
            label="New Password (min 8 chars)"
            value={passwordForm.newPassword}
            onChange={(e) => setPasswordForm((p) => ({ ...p, newPassword: e.target.value }))}
            required
          />
          <PasswordInput
            id="pwd-confirm"
            name="confirmPassword"
            label="Confirm New Password"
            value={passwordForm.confirmPassword}
            onChange={(e) => setPasswordForm((p) => ({ ...p, confirmPassword: e.target.value }))}
            required
          />
        </div>

        <div style={{ marginTop: '1rem' }}>
          <button type="submit" className="btn btn-secondary">
            Update Password
          </button>
        </div>
      </form>
    </div>
  );
}
