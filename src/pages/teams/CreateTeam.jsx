import { useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { AlertCircle, ArrowLeft, Camera, PlusCircle, X } from 'lucide-react';
import SectionTitle from '../../components/SectionTitle';
import FormInput from '../../components/FormInput';
import { useAuth } from '../../context/AuthContext';
import { TEAM_FORMATS, getInitials } from '../../utils/cricketConstants';
import { createTeamApi } from '../../services/api/teamsApi';
import { uploadTeamLogoApi } from '../../services/api/uploadsApi';
import { resolveUploadUrl } from '../../services/api/userProfileApi';
import '../../styles/profile.css';
import '../../styles/teams.css';

const MAX_LOGO_BYTES = 2 * 1024 * 1024;
const CATEGORIES = ['Club', 'Corporate', 'College', 'Community'];

export default function CreateTeam() {
  const navigate = useNavigate();
  const { user, refreshUser } = useAuth();
  const fileInputRef = useRef(null);

  const [formValues, setFormValues] = useState({
    name: '',
    shortCode: '',
    logoUrl: '',
    location: user?.location || '',
    country: 'India',
    homeGround: '',
    coachName: '',
    captainName: user?.fullName || '',
    format: 'T20',
    category: 'Club',
    maxCapacity: '18',
    description: '',
  });

  const [error, setError] = useState('');
  const [logoError, setLogoError] = useState('');
  const [uploadingLogo, setUploadingLogo] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormValues((prev) => ({ ...prev, [name]: value }));
    setError('');
  };

  const handleLogoUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
      setLogoError('Please choose a valid JPG, PNG, or WEBP image.');
      return;
    }
    if (file.size > MAX_LOGO_BYTES) {
      setLogoError('Logo must be 2 MB or smaller.');
      return;
    }
    setLogoError('');
    setUploadingLogo(true);
    try {
      const url = await uploadTeamLogoApi(file);
      setFormValues((prev) => ({ ...prev, logoUrl: url }));
    } catch (err) {
      setLogoError(err.normalizedMessage || 'Unable to upload team logo.');
    } finally {
      setUploadingLogo(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (submitting || uploadingLogo) return;
    setError('');

    const name = formValues.name.trim();
    const shortCode = (formValues.shortCode.trim() || name.slice(0, 3)).toUpperCase();
    if (name.length < 3) {
      setError('Team name must be at least 3 characters.');
      return;
    }
    if (!formValues.location.trim()) {
      setError('City / location is required.');
      return;
    }

    setSubmitting(true);
    try {
      const created = await createTeamApi({
        name,
        shortCode,
        logoUrl: formValues.logoUrl || null,
        country: formValues.country.trim() || 'India',
        location: formValues.location.trim(),
        coachName: formValues.coachName.trim() || null,
        captainName: formValues.captainName.trim() || user?.fullName || null,
        homeGround: formValues.homeGround.trim() || null,
        format: formValues.format,
        category: formValues.category,
        maxCapacity: Number(formValues.maxCapacity) || 18,
        description: formValues.description.trim() || null,
      });
      await refreshUser?.();
      navigate(`/teams/${created.id}`);
    } catch (err) {
      setError(err.normalizedMessage || 'Failed to create team.');
    } finally {
      setSubmitting(false);
    }
  };

  const logoPreview = resolveUploadUrl(formValues.logoUrl);

  return (
    <>
      <section className="page-header">
        <div className="container">
          <SectionTitle
            eyebrow="Club Registration"
            title="Create a Cricket Team"
            subtitle="Register your squad, upload a club crest, and start inviting players."
            action={
              <Link to="/teams" className="btn btn-secondary">
                <ArrowLeft size={16} /> Back to Teams
              </Link>
            }
          />
        </div>
      </section>

      <section className="section">
        <div className="container" style={{ maxWidth: '820px' }}>
          <form onSubmit={handleSubmit} className="dash-panel" noValidate>
            {error && (
              <div className="auth-alert auth-alert--error" role="alert">
                <AlertCircle size={18} className="auth-alert__icon" />
                <span>{error}</span>
              </div>
            )}

            <div className="avatar-upload-box" style={{ marginBottom: '1.25rem' }}>
              <div className="profile-avatar-lg">
                {logoPreview ? (
                  <img src={logoPreview} alt="Team logo" />
                ) : (
                  getInitials(formValues.name || 'TM')
                )}
              </div>
              <div className="avatar-upload-box__controls">
                <input
                  ref={fileInputRef}
                  type="file"
                  accept="image/jpeg,image/png,image/webp"
                  onChange={handleLogoUpload}
                  className="sr-only"
                  id="team-logo-input"
                />
                <label htmlFor="team-logo-input" className="btn btn-secondary">
                  <Camera size={16} />
                  {uploadingLogo ? 'Uploading...' : 'Upload Team Logo'}
                </label>
                <p className="avatar-upload-box__hint">JPG, PNG, or WEBP up to 2 MB.</p>
                {logoError && <p className="form-field__error">{logoError}</p>}
              </div>
            </div>

            <div className="form-grid-2">
              <FormInput
                id="team-name"
                name="name"
                label="Team Name"
                placeholder="e.g., Chennai Super XI"
                value={formValues.name}
                onChange={handleChange}
                required
              />
              <FormInput
                id="team-shortCode"
                name="shortCode"
                label="Short Code (2–6 chars)"
                placeholder="e.g., CSX"
                value={formValues.shortCode}
                onChange={handleChange}
              />
              <FormInput
                id="team-location"
                name="location"
                label="City / Locality"
                placeholder="e.g., Chennai, Coimbatore, Madurai"
                value={formValues.location}
                onChange={handleChange}
                required
              />
              <FormInput
                id="team-country"
                name="country"
                label="Country"
                placeholder="India"
                value={formValues.country}
                onChange={handleChange}
              />
              <FormInput
                id="team-ground"
                name="homeGround"
                label="Home Ground (Optional)"
                placeholder="e.g., Marina Turf Arena"
                value={formValues.homeGround}
                onChange={handleChange}
              />
              <div className="form-field">
                <label htmlFor="team-format" className="form-field__label">Playing Format</label>
                <select
                  id="team-format"
                  name="format"
                  className="form-field__select"
                  value={formValues.format}
                  onChange={handleChange}
                >
                  {TEAM_FORMATS.map((fmt) => (
                    <option key={fmt} value={fmt}>{fmt}</option>
                  ))}
                </select>
              </div>
              <div className="form-field">
                <label htmlFor="team-category" className="form-field__label">Category</label>
                <select
                  id="team-category"
                  name="category"
                  className="form-field__select"
                  value={formValues.category}
                  onChange={handleChange}
                >
                  {CATEGORIES.map((cat) => (
                    <option key={cat} value={cat}>{cat}</option>
                  ))}
                </select>
              </div>
              <FormInput
                id="team-capacity"
                name="maxCapacity"
                type="number"
                label="Squad Capacity (11–35)"
                value={formValues.maxCapacity}
                onChange={handleChange}
              />
            </div>

            <div className="form-field" style={{ marginTop: '1rem' }}>
              <label htmlFor="team-desc" className="form-field__label">Team Bio (Optional)</label>
              <textarea
                id="team-desc"
                name="description"
                rows={3}
                className="form-field__textarea"
                placeholder="Practice schedule, turf surface, and team goals..."
                value={formValues.description}
                onChange={handleChange}
              />
            </div>

            <div style={{ display: 'flex', gap: '0.75rem', marginTop: '1.25rem', flexWrap: 'wrap' }}>
              <button type="submit" className="btn btn-primary btn-lg" disabled={submitting}>
                <PlusCircle size={18} /> {submitting ? 'Creating...' : 'Create Team'}
              </button>
              <Link to="/teams" className="btn btn-ghost">
                <X size={16} /> Cancel
              </Link>
            </div>
          </form>
        </div>
      </section>
    </>
  );
}
