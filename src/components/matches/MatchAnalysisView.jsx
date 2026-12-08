import '../../styles/statistics.css';
import '../../styles/scoreboard.css';

export default function MatchAnalysisView({ analysis }) {
  if (!analysis || !analysis.innings || analysis.innings.length === 0) {
    return (
      <section className="dash-panel">
        <p className="team-card__summary">
          Match analysis will appear once innings deliveries are recorded.
        </p>
      </section>
    );
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '1.5rem' }}>
      {/* Run Rate, Powerplay & Extras Comparison */}
      <div className="cards-grid" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))' }}>
        {analysis.innings.map((inn) => (
          <section key={inn.inningsNumber} className="dash-panel">
            <div className="dash-panel__header">
              <h2 className="dash-panel__title">
                Innings {inn.inningsNumber}: {inn.battingTeamName}
              </h2>
              <span className="dash-badge">
                {inn.totalRuns}/{inn.totalWickets} ({inn.oversCompleted})
              </span>
            </div>

            <div className="info-list">
              <div className="info-row">
                <span className="info-row__label">Run Rate</span>
                <span className="info-row__value">{inn.runRate.toFixed(2)}</span>
              </div>
              <div className="info-row">
                <span className="info-row__label">Powerplay Score</span>
                <span className="info-row__value">
                  {inn.powerplayRuns}/{inn.powerplayWickets}
                </span>
              </div>
              <div className="info-row">
                <span className="info-row__label">Extras Breakdown</span>
                <span className="info-row__value">
                  {inn.totalExtras} (WD {inn.wides}, NB {inn.noBalls}, B {inn.byes}, LB {inn.legByes})
                </span>
              </div>
            </div>
          </section>
        ))}
      </div>

      {/* Over-by-Over Runs Chart & Partnerships per Innings */}
      {analysis.innings.map((inn) => {
        const overs = inn.overProgression || [];
        const maxOverRuns = Math.max(...overs.map((o) => o.runsInOver), 12);

        return (
          <div key={`chart-${inn.inningsNumber}`} className="charts-grid">
            <section className="dash-panel">
              <div className="dash-panel__header">
                <h3 className="dash-panel__title">
                  {inn.battingTeamName} — Over-by-Over Runs
                </h3>
              </div>

              {overs.length === 0 ? (
                <p className="team-card__summary">No overs bowled yet.</p>
              ) : (
                <div className="bar-chart-scroll">
                  <div className="bar-chart bar-chart--overs">
                    {overs.slice(0, 10).map((o) => {
                      const heightPct = Math.max(10, Math.round((o.runsInOver / maxOverRuns) * 100));
                      return (
                        <div key={o.overNumber} className="bar-chart__col" title={`Over ${o.overNumber}: ${o.runsInOver} runs, ${o.wicketsInOver} wkt(s)`}>
                          <span className="bar-chart__value">
                            {o.runsInOver}
                            {o.wicketsInOver > 0 ? `(${o.wicketsInOver}W)` : ''}
                          </span>
                          <div className="bar-chart__track">
                            <div className="bar-chart__fill" style={{ height: `${heightPct}%` }} />
                          </div>
                          <span className="bar-chart__label">Ov {o.overNumber}</span>
                        </div>
                      );
                    })}
                  </div>
                </div>
              )}
            </section>

            <section className="dash-panel">
              <div className="dash-panel__header">
                <h3 className="dash-panel__title">Partnerships</h3>
              </div>

              {(inn.partnerships || []).length === 0 ? (
                <p className="team-card__summary">No partnerships recorded yet.</p>
              ) : (
                <div className="request-list">
                  {inn.partnerships.map((p) => (
                    <div key={p.wicketNumber} className="request-row">
                      <div className="request-row__info">
                        <span className="request-row__title">
                          Wicket {p.wicketNumber}: {p.batter1Name} &amp; {p.batter2Name}
                        </span>
                        <span className="request-row__meta">
                          {p.balls} balls &bull; {p.extras} extras
                        </span>
                      </div>
                      <span className="dash-badge">{p.runs} runs</span>
                    </div>
                  ))}
                </div>
              )}
            </section>
          </div>
        );
      })}
    </div>
  );
}
