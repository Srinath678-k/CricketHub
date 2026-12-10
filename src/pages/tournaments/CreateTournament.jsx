import { useRef, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  AlertCircle,
  ArrowLeft,
  Camera,
  CheckCircle2,
  PlusCircle,
  Trash2,
  X,
} from 'lucide-react';
import SectionTitle from '../../components/SectionTitle';
import FormInput from '../../components/FormInput';
import {
  TOURNAMENT_FORMATS,
  TOURNAMENT_TYPES,
} from '../../utils/cricketConstants';
import { createTournamentApi } from '../../services/api/tournamentsApi';
import '../../styles/profile.css';

const MAX_LOGO_BYTES = 2 * 1024 * 1024;

export default function CreateTournament() {
  const navigate = useNavigate();
  const fileInputRef = useRef(null);

  const [formValues, setFormValues] = useState({
    name: '',
    logoUrl: '',
    description: '',
    organizerName: '',
    location: '',
    startDate: '',
    endDate: '',
    registrationDeadline: '',
    format: 'T20',
    type: 'League',
    maxTeams: '8',
    entryFee: '',
    contactDetails: '',
  });
  const [errors, setErrors] = useState({});
  const [logoError, setLogoError] = useState('');
  const [createdTournament, setCreatedTournament] = useState(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleChange = (event) => {
    const { name, value } = event.target;
    setFormValues((prev) => ({ ...prev, [name]: value }));
    if (errors[name]) {
      setErrors((prev) => ({ ...prev, [name]: '' }));
    }
  };

  const handleLogoChange = (event) => {
    const file = event.target.files?.[0];
    if (!file) return;

    if (!file.type.startsWith('image/')) {
      setLogoError('Please choose a valid image file (PNG, JPG, WEBP).');
      return;
    }

    if (file.size > MAX_LOGO_BYTES) {
      setLogoError('Logo image must be 2 MB or smaller.');
      return;
    }

    setLogoError('');
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        setFormValues((prev) => ({ ...prev, logoUrl: reader.result }));
      }
    };
    reader.readAsDataURL(file);
  };

  const handleRemoveLogo = () => {
    setFormValues((prev) => ({ ...prev, logoUrl: '' }));
    setLogoError('');
    if (fileInputRef.current) {
      fileInputRef.current.value = '';
    }
  };

  const validateForm = () => {
    const maxTeamsNum = Number(formValues.maxTeams);

    let endDateError = '';
    if (!formValues.endDate) {
      endDateError = 'End date is required.';
    } else if (formValues.startDate && formValues.endDate <= formValues.startDate) {
      endDateError = 'End date must be after the start date.';
    }

    let deadlineError = '';
    if (!formValues.registrationDeadline) {
      deadlineError = 'Registration deadline is required.';
    } else if (
      formValues.startDate &&
      formValues.registrationDeadline > formValues.startDate
    ) {
      deadlineError = 'Registration deadline cannot be after the tournament start date.';
    }

    const nextErrors = {
      name:
        formValues.name.trim().length < 3
          ? 'Tournament name must be at least 3 characters.'
          : '',
      description:
        formValues.description.trim().length < 15
          ? 'Please enter a tournament description (at least 15 characters).'
          : '',
      organizerName: formValues.organizerName.trim()
        ? ''
        : 'Organizer name is required.',
      location: formValues.location.trim() ? '' : 'Location is required.',
      startDate: formValues.startDate ? '' : 'Start date is required.',
      endDate: endDateError,
      registrationDeadline: deadlineError,
      maxTeams:
        !String(formValues.maxTeams).trim() ||
        Number.isNaN(maxTeamsNum) ||
        maxTeamsNum < 2 ||
        maxTeamsNum > 32
          ? 'Maximum teams must be between 2 and 32.'
          : '',
      contactDetails: formValues.contactDetails.trim()
        ? ''
        : 'Contact details are required.',
    };

    setErrors(nextErrors);
    return !Object.values(nextErrors).some(Boolean);
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (!validateForm() || isSubmitting) return;

    setIsSubmitting(true);
    setLogoError('');
    try {
      const created = await createTournamentApi({
        name: formValues.name.trim(),
        shortCode: formValues.name.trim().slice(0, 3).toUpperCase(),
        logoUrl: formValues.logoUrl || null,
        organizerName: formValues.organizerName.trim(),
        location: formValues.location.trim(),
        startDate: formValues.startDate,
        endDate: formValues.endDate,
        registrationDeadline: formValues.registrationDeadline,
        format: formValues.format,
        tournamentType: formValues.type,
        maxTeams: Number(formValues.maxTeams),
        entryFee: formValues.entryFee.trim() || null,
        contactDetails: formValues.contactDetails.trim(),
        description: formValues.description.trim(),
      });
      setCreatedTournament(created);
    } catch (err) {
      setLogoError(
        err.normalizedMessage || 'Failed to create tournament. Please check your details and try again.'
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <>
      <section className="page-header">
        <div className="container">
          <SectionTitle
            eyebrow="Organizer Portal"
            title="Create Tournament"
            subtitle="Configure tournament format, schedule dates, registration deadline, and team capacity."
            action={
              <Link to="/tournaments" className="btn btn-secondary">
                <ArrowLeft size={16} />
                Back to Tournaments
              </Link>
            }
          />
        </div>
      </section>

      <section className="section">
        <div className="container" style={{ maxWidth: '880px' }}>
          {createdTournament && (
            <div className="auth-alert auth-alert--success" role="status">
              <CheckCircle2 size={20} className="auth-alert__icon" />
              <div>
                <strong>{createdTournament.name}</strong> has been created!{' '}
                <Link to={`/tournaments/${createdTournament.id}`} className="auth-link">
                  View Tournament
                </Link>{' '}
                or{' '}
                <Link to="/tournaments" className="auth-link">
                  Explore Tournaments
                </Link>
                .
              </div>
            </div>
          )}

          <form className="edit-profile-form" onSubmit={handleSubmit} noValidate>
            <section className="dash-panel">
              <h2 className="dash-panel__title">Tournament Logo</h2>
              <div className="avatar-upload-box">
                <div className="profile-avatar-lg">
                  {formValues.logoUrl ? (
                    <img src={formValues.logoUrl} alt="Tournament logo preview" />
                  ) : (
                    formValues.name.trim().slice(0, 3).toUpperCase() || 'TRN'
                  )}
                </div>

                <div className="avatar-upload-box__controls">
                  <div className="avatar-upload-box__actions">
                    <input
                      ref={fileInputRef}
                      type="file"
                      accept="image/*"
                      onChange={handleLogoChange}
                      className="file-input-hidden"
                      id="tournament-logo-input"
                    />
                    <button
                      type="button"
                      className="btn btn-secondary"
                      onClick={() => fileInputRef.current?.click()}
                    >
                      <Camera size={16} />
                      Upload Logo
                    </button>
                    {formValues.logoUrl && (
                      <button
                        type="button"
                        className="btn btn-ghost"
                        onClick={handleRemoveLogo}
                      >
                        <Trash2 size={16} /> Remove
                      </button>
                    )}
                  </div>
                  <p className="avatar-upload-box__hint">
                    PNG, JPG, or WEBP up to 2 MB. Optional emblem previewed locally.
                  </p>
                  {logoError && (
                    <span className="form-field__error" role="alert">
                      <AlertCircle size={14} /> {logoError}
                    </span>
                  )}
                </div>
              </div>
            </section>

            <section className="dash-panel">
              <h2 className="dash-panel__title">Tournament Details</h2>
              <div className="form-grid-2">
                <FormInput
                  id="tour-name"
                  name="name"
                  label="Tournament Name"
                  placeholder="e.g. Summer Turf T20 Cup"
                  value={formValues.name}
                  onChange={handleChange}
                  error={errors.name}
                  required
                />
                <FormInput
                  id="tour-organizer"
                  name="organizerName"
                  label="Organizer Name"
                  placeholder="e.g. Victoria Cricket Assoc."
                  value={formValues.organizerName}
                  onChange={handleChange}
                  error={errors.organizerName}
                  required
                />
                <FormInput
                  id="tour-location"
                  name="location"
                  label="Location"
                  placeholder="e.g. Chennai, Tamil Nadu"
                  value={formValues.location}
                  onChange={handleChange}
                  error={errors.location}
                  required
                />
                <FormInput
                  id="tour-contact"
                  name="contactDetails"
                  label="Contact Details"
                  placeholder="email@example.com | +61 400 123 456"
                  value={formValues.contactDetails}
                  onChange={handleChange}
                  error={errors.contactDetails}
                  required
                />

                <div className="form-field">
                  <label htmlFor="tour-format" className="form-field__label">
                    Match Format
                  </label>
                  <select
                    id="tour-format"
                    name="format"
                    value={formValues.format}
                    onChange={handleChange}
                    className="form-field__select"
                  >
                    {TOURNAMENT_FORMATS.map((fmt) => (
                      <option key={fmt} value={fmt}>
                        {fmt}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="form-field">
                  <label htmlFor="tour-type" className="form-field__label">
                    Tournament Type
                  </label>
                  <select
                    id="tour-type"
                    name="type"
                    value={formValues.type}
                    onChange={handleChange}
                    className="form-field__select"
                  >
                    {TOURNAMENT_TYPES.map((t) => (
                      <option key={t} value={t}>
                        {t}
                      </option>
                    ))}
                  </select>
                </div>

                <FormInput
                  id="tour-max-teams"
                  name="maxTeams"
                  type="number"
                  label="Maximum Number of Teams"
                  placeholder="8"
                  value={formValues.maxTeams}
                  onChange={handleChange}
                  error={errors.maxTeams}
                  required
                />

                <FormInput
                  id="tour-entry-fee"
                  name="entryFee"
                  label="Entry Fee (Optional)"
                  placeholder="e.g. $200 per team or Free"
                  value={formValues.entryFee}
                  onChange={handleChange}
                />
              </div>

              <div className="form-field">
                <label htmlFor="tour-description" className="form-field__label">
                  Tournament Description
                </label>
                <textarea
                  id="tour-description"
                  name="description"
                  value={formValues.description}
                  onChange={handleChange}
                  placeholder="Describe rules, grounds, prize structure, and eligibility..."
                  className="form-field__textarea"
                />
                {errors.description && (
                  <span className="form-field__error" role="alert">
                    <AlertCircle size={14} /> {errors.description}
                  </span>
                )}
              </div>
            </section>

            <section className="dash-panel">
              <h2 className="dash-panel__title">Schedule &amp; Deadlines</h2>
              <div className="form-grid-2">
                <FormInput
                  id="tour-start-date"
                  name="startDate"
                  type="date"
                  label="Start Date"
                  value={formValues.startDate}
                  onChange={handleChange}
                  error={errors.startDate}
                  required
                />
                <FormInput
                  id="tour-end-date"
                  name="endDate"
                  type="date"
                  label="End Date"
                  value={formValues.endDate}
                  onChange={handleChange}
                  error={errors.endDate}
                  required
                />
                <FormInput
                  id="tour-reg-deadline"
                  name="registrationDeadline"
                  type="date"
                  label="Registration Deadline"
                  value={formValues.registrationDeadline}
                  onChange={handleChange}
                  error={errors.registrationDeadline}
                  required
                />
              </div>

              <div className="edit-form-actions">
                <button
                  type="button"
                  className="btn btn-secondary"
                  onClick={() => navigate('/tournaments')}
                >
                  <X size={16} /> Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={isSubmitting}>
                  <PlusCircle size={17} /> {isSubmitting ? 'Creating Tournament...' : 'Create Tournament'}
                </button>
              </div>
            </section>
          </form>
        </div>
      </section>
    </>
  );
}
