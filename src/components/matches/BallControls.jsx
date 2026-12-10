import { useState } from 'react';
import { RotateCcw } from 'lucide-react';
import '../../styles/scoreboard.css';

const RUN_BUTTONS = [0, 1, 2, 3, 4, 6];
const WICKET_TYPES = ['BOWLED', 'CAUGHT', 'LBW', 'RUN_OUT', 'STUMPED', 'HIT_WICKET'];

export default function BallControls({
  onRecordDelivery,
  onUndo,
  onCorrectLast,
  canUndo,
  disabled,
  strikerName,
  nonStrikerName,
  fieldingPlayers = [],
}) {
  const [showWicketPanel, setShowWicketPanel] = useState(false);
  const [wicketType, setWicketType] = useState('BOWLED');
  const [dismissedSide, setDismissedSide] = useState('striker');
  const [fielderId, setFielderId] = useState('');
  const [assistFielderId, setAssistFielderId] = useState('');
  const [extraAdditionalRuns, setExtraAdditionalRuns] = useState(0);

  const needsFielder = wicketType === 'CAUGHT' || wicketType === 'RUN_OUT' || wicketType === 'STUMPED';

  const handleUndoClick = () => {
    if (window.confirm('Undo the last recorded delivery?')) {
      onUndo();
    }
  };

  const handleConfirmWicket = () => {
    const label = wicketType.replace('_', ' ');
    const who = dismissedSide === 'nonStriker' ? (nonStrikerName || 'Non-Striker') : (strikerName || 'Striker');
    if (!window.confirm(`Record wicket (${label}) for ${who}?`)) {
      return;
    }
    onRecordDelivery({
      type: 'wicket',
      wicketType,
      dismissedSide,
      fielderId: needsFielder && fielderId ? Number(fielderId) : null,
      assistFielderId: wicketType === 'RUN_OUT' && assistFielderId ? Number(assistFielderId) : null,
    });
    setFielderId('');
    setAssistFielderId('');
    setShowWicketPanel(false);
  };

  return (
    <section className="dash-panel" aria-label="Scoring Control Panel">
      <div className="dash-panel__header">
        <h2 className="dash-panel__title">Scoring Controls</h2>
        <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap' }}>
          {onCorrectLast && (
            <button
              type="button"
              className="btn btn-outline-accent btn-sm"
              onClick={onCorrectLast}
              disabled={!canUndo || disabled}
            >
              Correct Last Ball
            </button>
          )}
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            onClick={handleUndoClick}
            disabled={!canUndo || disabled}
          >
            <RotateCcw size={15} />
            Undo
          </button>
        </div>
      </div>

      <div className="ball-controls-group">
        <div>
          <p className="form-field__label" style={{ marginBottom: '0.5rem' }}>
            Runs (Legal Delivery)
          </p>
          <div className="ball-controls-row">
            {RUN_BUTTONS.map((runs) => (
              <button
                key={runs}
                type="button"
                disabled={disabled}
                onClick={() => onRecordDelivery({ type: 'runs', runs })}
                className={`ball-btn ${
                  runs === 4 || runs === 6 ? 'ball-btn--boundary' : ''
                }`}
              >
                {runs} {runs === 1 ? 'Run' : 'Runs'}
              </button>
            ))}
          </div>
        </div>

        <div>
          <div
            style={{
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              gap: '0.75rem',
              marginBottom: '0.5rem',
              flexWrap: 'wrap',
            }}
          >
            <p className="form-field__label">Extras &amp; Wicket</p>
            <label style={{ fontSize: '0.8rem', color: 'var(--text-muted)' }}>
              Extra runs:{' '}
              <select
                value={extraAdditionalRuns}
                onChange={(e) => setExtraAdditionalRuns(Number(e.target.value))}
                className="teams-filter-select"
                style={{ height: '32px', padding: '0 0.5rem', marginLeft: '0.35rem' }}
              >
                {[0, 1, 2, 3, 4].map((n) => (
                  <option key={n} value={n}>
                    +{n}
                  </option>
                ))}
              </select>
            </label>
          </div>

          <div className="ball-controls-row">
            <button
              type="button"
              disabled={disabled}
              onClick={() =>
                onRecordDelivery({ type: 'wide', extraRuns: extraAdditionalRuns })
              }
              className="ball-btn ball-btn--extra"
            >
              Wide
            </button>
            <button
              type="button"
              disabled={disabled}
              onClick={() =>
                onRecordDelivery({ type: 'noBall', runs: extraAdditionalRuns })
              }
              className="ball-btn ball-btn--extra"
            >
              No Ball
            </button>
            <button
              type="button"
              disabled={disabled}
              onClick={() =>
                onRecordDelivery({
                  type: 'bye',
                  extraRuns: Math.max(1, extraAdditionalRuns),
                })
              }
              className="ball-btn ball-btn--extra"
            >
              Bye
            </button>
            <button
              type="button"
              disabled={disabled}
              onClick={() =>
                onRecordDelivery({
                  type: 'legBye',
                  extraRuns: Math.max(1, extraAdditionalRuns),
                })
              }
              className="ball-btn ball-btn--extra"
            >
              Leg Bye
            </button>
            <button
              type="button"
              disabled={disabled}
              onClick={() => setShowWicketPanel((p) => !p)}
              className="ball-btn ball-btn--wicket"
              style={{ gridColumn: 'span 2' }}
            >
              Wicket
            </button>
          </div>
        </div>

        {showWicketPanel && (
          <div className="edit-match-box" role="region" aria-label="Wicket Dismissal Details">
            <p className="form-field__label">Dismissal Details</p>
            <div className="form-grid-2">
              <div className="form-field">
                <label htmlFor="wicket-type-select" className="form-field__label">
                  Wicket Type
                </label>
                <select
                  id="wicket-type-select"
                  value={wicketType}
                  onChange={(e) => setWicketType(e.target.value)}
                  className="form-field__select"
                >
                  {WICKET_TYPES.map((wt) => (
                    <option key={wt} value={wt}>
                      {wt.replace('_', ' ')}
                    </option>
                  ))}
                </select>
              </div>

              <div className="form-field">
                <label htmlFor="dismissed-player-select" className="form-field__label">
                  Dismissed Batter
                </label>
                <select
                  id="dismissed-player-select"
                  value={dismissedSide}
                  onChange={(e) => setDismissedSide(e.target.value)}
                  className="form-field__select"
                >
                  <option value="striker">{strikerName || 'Striker'}</option>
                  <option value="nonStriker">{nonStrikerName || 'Non-Striker'}</option>
                </select>
              </div>
            </div>

            {needsFielder && (
              <div className="form-grid-2" style={{ marginTop: '0.75rem' }}>
                <div className="form-field">
                  <label htmlFor="wicket-fielder-select" className="form-field__label">
                    {wicketType === 'STUMPED' ? 'Wicketkeeper (Optional)' : 'Fielder (Optional)'}
                  </label>
                  <select
                    id="wicket-fielder-select"
                    value={fielderId}
                    onChange={(e) => setFielderId(e.target.value)}
                    className="form-field__select"
                  >
                    <option value="">Select fielder...</option>
                    {fieldingPlayers.map((p) => (
                      <option key={p.id} value={p.id}>
                        {p.fullName}
                      </option>
                    ))}
                  </select>
                </div>

                {wicketType === 'RUN_OUT' && (
                  <div className="form-field">
                    <label htmlFor="wicket-assist-fielder-select" className="form-field__label">
                      Assist Fielder (Optional)
                    </label>
                    <select
                      id="wicket-assist-fielder-select"
                      value={assistFielderId}
                      onChange={(e) => setAssistFielderId(e.target.value)}
                      className="form-field__select"
                    >
                      <option value="">None</option>
                      {fieldingPlayers
                        .filter((p) => String(p.id) !== String(fielderId))
                        .map((p) => (
                          <option key={p.id} value={p.id}>
                            {p.fullName}
                          </option>
                        ))}
                    </select>
                  </div>
                )}
              </div>
            )}

            <div className="edit-form-actions">
              <button
                type="button"
                className="btn btn-ghost"
                onClick={() => setShowWicketPanel(false)}
              >
                Cancel
              </button>
              <button
                type="button"
                className="btn btn-primary"
                onClick={handleConfirmWicket}
              >
                Confirm Wicket
              </button>
            </div>
          </div>
        )}
      </div>
    </section>
  );
}
