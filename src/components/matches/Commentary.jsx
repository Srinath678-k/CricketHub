import '../../styles/scoreboard.css';

export default function Commentary({ commentary = [] }) {
  return (
    <section className="dash-panel" aria-label="Ball-by-Ball Commentary">
      <div className="dash-panel__header">
        <h2 className="dash-panel__title">Ball-by-Ball Commentary</h2>
        <span className="dash-badge dash-badge--neutral">{commentary.length} Events</span>
      </div>

      {commentary.length === 0 ? (
        <p className="team-card__summary">
          No deliveries recorded yet. Use the scoring controls to log balls and generate
          commentary.
        </p>
      ) : (
        <div className="commentary-list">
          {commentary.map((entry) => (
            <div key={entry.id} className="commentary-item">
              <span className="commentary-item__over">{entry.over}</span>
              <span className="ball-chip" style={{ minWidth: '30px', height: '30px', fontSize: '0.75rem' }}>
                {entry.badge}
              </span>
              <p className="commentary-item__text">{entry.text}</p>
            </div>
          ))}
        </div>
      )}
    </section>
  );
}
