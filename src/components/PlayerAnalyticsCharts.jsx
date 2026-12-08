import { BarChart3, TrendingUp } from 'lucide-react';

export default function PlayerAnalyticsCharts({
  history = [],
  formatBreakdown = [],
  showFormatComparison = true,
}) {
  const recentMatches = [...history].slice(0, 6).reverse();
  const maxRuns = Math.max(...recentMatches.map((m) => m.runsScored || 0), 1);
  const maxWickets = Math.max(...recentMatches.map((m) => m.wicketsTaken || 0), 1);
  const maxFormatRuns = Math.max(...formatBreakdown.map((f) => f.runs || 0), 1);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem' }}>
      <div className="charts-grid charts-grid--equal">
        <section className="dash-panel" aria-label="Recent Batting Performance Chart">
          <div className="dash-panel__header">
            <h3 className="dash-panel__title">Recent Batting Runs</h3>
            <BarChart3 size={18} style={{ color: 'var(--accent-secondary)' }} />
          </div>
          {recentMatches.length === 0 ? (
            <p className="team-card__summary">No completed innings yet for this filter.</p>
          ) : (
            <div className="bar-chart" role="img" aria-label="Recent batting runs bar chart">
              {recentMatches.map((m, idx) => {
                const runs = m.runsScored || 0;
                const heightPct = Math.max(8, Math.round((runs / maxRuns) * 100));
                return (
                  <div
                    key={`bat-${m.matchId}-${idx}`}
                    className="bar-chart__col"
                    title={`${m.matchTitle}: ${runs} (${m.ballsFaced ?? 0}b)`}
                  >
                    <span className="bar-chart__value">{runs}{m.out ? '' : '*'}</span>
                    <div className="bar-chart__track">
                      <div className="bar-chart__fill" style={{ height: `${heightPct}%` }} />
                    </div>
                    <span className="bar-chart__label">{m.matchDate || `M${idx + 1}`}</span>
                  </div>
                );
              })}
            </div>
          )}
        </section>

        <section className="dash-panel" aria-label="Recent Bowling Performance Chart">
          <div className="dash-panel__header">
            <h3 className="dash-panel__title">Recent Bowling Wickets</h3>
            <TrendingUp size={18} style={{ color: 'var(--accent-secondary)' }} />
          </div>
          {recentMatches.length === 0 ? (
            <p className="team-card__summary">No completed bowling spells yet for this filter.</p>
          ) : (
            <div className="bar-chart" role="img" aria-label="Recent bowling wickets bar chart">
              {recentMatches.map((m, idx) => {
                const w = m.wicketsTaken || 0;
                const heightPct = Math.max(8, Math.round((w / maxWickets) * 100));
                return (
                  <div
                    key={`bowl-${m.matchId}-${idx}`}
                    className="bar-chart__col"
                    title={`${m.matchTitle}: ${w}/${m.runsConceded ?? 0} (${m.bowlingOvers || '0.0'} ov)`}
                  >
                    <span className="bar-chart__value">{w}W</span>
                    <div className="bar-chart__track">
                      <div
                        className="bar-chart__fill"
                        style={{ height: `${heightPct}%`, background: 'var(--accent-secondary)' }}
                      />
                    </div>
                    <span className="bar-chart__label">{m.matchDate || `M${idx + 1}`}</span>
                  </div>
                );
              })}
            </div>
          )}
        </section>
      </div>

      {showFormatComparison && (
        <section className="dash-panel" aria-label="Format-wise Performance Comparison">
          <div className="dash-panel__header">
            <h3 className="dash-panel__title">Format-Wise Comparison</h3>
            <span className="dash-badge dash-badge--neutral">{formatBreakdown.length} Formats</span>
          </div>
          {formatBreakdown.length === 0 ? (
            <p className="team-card__summary">Insufficient completed match data for format comparison.</p>
          ) : (
            <div className="metric-bars">
              {formatBreakdown.map((f) => {
                const pct = Math.max(4, Math.round(((f.runs || 0) / maxFormatRuns) * 100));
                return (
                  <div key={f.format} className="metric-bar-item">
                    <div className="metric-bar-item__row">
                      <span className="metric-bar-item__label">
                        {f.format} ({f.matches}M)
                      </span>
                      <span className="metric-bar-item__value">
                        {f.runs} runs (Avg {f.battingAverage}) &bull; {f.wickets} wkts (Econ {f.economyRate})
                      </span>
                    </div>
                    <div className="completion-bar">
                      <div className="completion-bar__fill" style={{ width: `${pct}%` }} />
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </section>
      )}
    </div>
  );
}
