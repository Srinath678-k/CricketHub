import { Link } from 'react-router-dom';
import { Award, Trophy } from 'lucide-react';
import '../../styles/dashboard.css';

export default function KnockoutBracket({ bracket }) {
  const rounds = bracket?.rounds || [];
  const champion = bracket?.championTeamName;

  return (
    <section className="dash-panel" aria-label="Knockout Tournament Bracket">
      <div className="dash-panel__header">
        <h2 className="dash-panel__title" style={{ display: 'flex', alignItems: 'center', gap: '0.45rem' }}>
          <Trophy size={18} /> Knockout Bracket &amp; Progression
        </h2>
        {champion && (
          <span className="dash-badge">
            <Award size={14} /> Champion: {champion}
          </span>
        )}
      </div>

      {rounds.length === 0 ? (
        <p className="team-card__summary">
          No knockout stage fixtures (Quarter-finals, Semi-finals, or Final) scheduled yet.
        </p>
      ) : (
        <div
          style={{
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))',
            gap: '1rem',
          }}
        >
          {rounds.map((round) => (
            <div
              key={round.stage}
              style={{
                border: '1px solid var(--border-subtle, rgba(255,255,255,0.08))',
                borderRadius: '12px',
                padding: '0.9rem',
                display: 'flex',
                flexDirection: 'column',
                gap: '0.75rem',
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <h3 className="dash-panel__title" style={{ fontSize: '0.95rem', margin: 0 }}>
                  {round.label}
                </h3>
                <span className="dash-badge dash-badge--neutral">{round.matches.length} Match(es)</span>
              </div>

              {round.matches.map((m) => (
                <article
                  key={m.fixtureId}
                  style={{
                    background: 'rgba(255,255,255,0.03)',
                    borderRadius: '10px',
                    padding: '0.75rem',
                    display: 'flex',
                    flexDirection: 'column',
                    gap: '0.4rem',
                  }}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '0.5rem' }}>
                    <Link to={`/matches/${m.fixtureId}`} className="request-row__title">
                      {m.team1Name} vs {m.team2Name}
                    </Link>
                    <span className="dash-badge dash-badge--neutral">{m.status}</span>
                  </div>

                  {m.resultSummary && (
                    <p className="team-card__summary" style={{ margin: 0 }}>
                      {m.resultSummary}
                    </p>
                  )}

                  {m.winnerName && (
                    <span className="dash-badge" style={{ alignSelf: 'flex-start' }}>
                      Advances to {m.nextRoundLabel}: {m.winnerName}
                    </span>
                  )}
                </article>
              ))}
            </div>
          ))}
        </div>
      )}
    </section>
  );
}
