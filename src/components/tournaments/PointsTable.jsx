import '../../styles/points-table.css';
import '../../styles/responsive.css';

export default function PointsTable({ standings = [], pointsMeta = null }) {
  const rows = Array.isArray(standings) ? standings : [];
  const winPts = pointsMeta?.winPoints ?? 2;
  const tiePts = pointsMeta?.tiePoints ?? 1;
  const nrPts = pointsMeta?.noResultPoints ?? 1;

  return (
    <section className="dash-panel" aria-label="Tournament Points Table">
      <div className="dash-panel__header">
        <h2 className="dash-panel__title">Points Table &amp; Net Run Rate</h2>
        <span className="dash-badge dash-badge--neutral">
          Win: {winPts} pts &bull; Tie: {tiePts} pt &bull; NR: {nrPts} pt
        </span>
      </div>

      {rows.length === 0 ? (
        <p className="team-card__summary">
          No teams or completed league fixtures available for standings yet.
        </p>
      ) : (
        <>
          {/* Desktop & Tablet Table */}
          <div className="points-table-wrap desktop-table-only">
            <table className="points-table">
              <thead>
                <tr>
                  <th>Pos</th>
                  <th>Team</th>
                  <th className="num">P</th>
                  <th className="num">W</th>
                  <th className="num">L</th>
                  <th className="num">T</th>
                  <th className="num">NR</th>
                  <th className="num">Pts</th>
                  <th className="num">NRR</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((row) => (
                  <tr key={row.teamId}>
                    <td className="points-pos">{row.position}</td>
                    <td>
                      <div className="points-team-cell">
                        <span
                          className={`points-team-badge team-card__crest--${row.crestTheme || 'emerald'}`}
                        >
                          {row.shortCode}
                        </span>
                        <span>{row.teamName}</span>
                      </div>
                    </td>
                    <td className="num">{row.played}</td>
                    <td className="num">{row.won}</td>
                    <td className="num">{row.lost}</td>
                    <td className="num">{row.tied}</td>
                    <td className="num">{row.noResult}</td>
                    <td className="num points-total">{row.points}</td>
                    <td
                      className={`num ${
                        row.nrr >= 0 ? 'nrr-positive' : 'nrr-negative'
                      }`}
                    >
                      {row.nrrFormatted}
                    </td>
                    <td>
                      <span
                        className={`dash-badge ${
                          row.qualificationStatus === 'QUALIFIED'
                            ? ''
                            : 'dash-badge--neutral'
                        }`}
                      >
                        {row.qualificationStatus || 'IN_CONTENTION'}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {/* Mobile Ranking Cards */}
          <div className="mobile-cards-only" aria-label="Mobile Standings Cards">
            {rows.map((row) => (
              <article key={row.teamId} className="mobile-rank-card">
                <div className="mobile-rank-card__top">
                  <div className="points-team-cell">
                    <span className="points-pos">#{row.position}</span>
                    <span
                      className={`points-team-badge team-card__crest--${row.crestTheme || 'emerald'}`}
                    >
                      {row.shortCode}
                    </span>
                    <span>{row.teamName}</span>
                  </div>
                  <span className="dash-badge">{row.points} Pts</span>
                </div>

                <div className="mobile-rank-card__stats">
                  <div className="mobile-rank-stat">
                    <span className="mobile-rank-stat__label">Played</span>
                    <span className="mobile-rank-stat__val">{row.played}</span>
                  </div>
                  <div className="mobile-rank-stat">
                    <span className="mobile-rank-stat__label">W / L</span>
                    <span className="mobile-rank-stat__val">
                      {row.won} / {row.lost}
                    </span>
                  </div>
                  <div className="mobile-rank-stat">
                    <span className="mobile-rank-stat__label">T / NR</span>
                    <span className="mobile-rank-stat__val">
                      {row.tied} / {row.noResult}
                    </span>
                  </div>
                  <div className="mobile-rank-stat">
                    <span className="mobile-rank-stat__label">NRR</span>
                    <span
                      className={`mobile-rank-stat__val ${
                        row.nrr >= 0 ? 'nrr-positive' : 'nrr-negative'
                      }`}
                    >
                      {row.nrrFormatted}
                    </span>
                  </div>
                </div>
              </article>
            ))}
          </div>
        </>
      )}
    </section>
  );
}
