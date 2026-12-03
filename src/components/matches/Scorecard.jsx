import {
  calculateEconomy,
  calculateStrikeRate,
  formatOvers,
  getTotalExtras,
} from '../../utils/cricketConstants';
import '../../styles/scorecard.css';
import '../../styles/responsive.css';

export default function Scorecard({ innings }) {
  if (!innings) {
    return (
      <section className="dash-panel">
        <p className="team-card__summary">Scorecard data is not available yet.</p>
      </section>
    );
  }

  const totalExtras = getTotalExtras(innings.extras);

  return (
    <div className="scorecard-stack">
      {/* Batting Card */}
      <section className="dash-panel" aria-label="Batting Scorecard">
        <div className="dash-panel__header">
          <h2 className="dash-panel__title">{innings.battingTeamName} — Batting</h2>
          <span className="dash-badge">
            {innings.runs}/{innings.wickets} ({formatOvers(innings.legalBalls)} ov)
          </span>
        </div>

        {/* Desktop & Tablet Table */}
        <div className="scorecard-table-wrap desktop-table-only">
          <table className="scorecard-table">
            <thead>
              <tr>
                <th>Batter</th>
                <th className="num">R</th>
                <th className="num">B</th>
                <th className="num">4s</th>
                <th className="num">6s</th>
                <th className="num">SR</th>
              </tr>
            </thead>
            <tbody>
              {innings.batsmen.map((b, idx) => {
                const isStriker = !innings.isCompleted && idx === innings.strikerIndex;
                return (
                  <tr key={b.id || b.name}>
                    <td>
                      <span className="batter-name">
                        {b.name}
                        {isStriker && <span className="batter-striker-tag">*</span>}
                      </span>
                      <span className="batter-dismissal">{b.dismissal}</span>
                    </td>
                    <td className="num">{b.runs}</td>
                    <td className="num">{b.balls}</td>
                    <td className="num">{b.fours}</td>
                    <td className="num">{b.sixes}</td>
                    <td className="num">{calculateStrikeRate(b.runs, b.balls)}</td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>

        {/* Mobile Batting Cards */}
        <div className="mobile-cards-only" aria-label="Mobile Batting Cards">
          {innings.batsmen.map((b, idx) => {
            const isStriker = !innings.isCompleted && idx === innings.strikerIndex;
            return (
              <div key={b.id || b.name} className="mobile-rank-card">
                <div className="mobile-rank-card__top">
                  <div>
                    <span className="batter-name">
                      {b.name}
                      {isStriker && <span className="batter-striker-tag">*</span>}
                    </span>
                    <span className="batter-dismissal">{b.dismissal}</span>
                  </div>
                  <span className="dash-badge">
                    {b.runs} ({b.balls})
                  </span>
                </div>
                <div className="mobile-rank-card__stats">
                  <div className="mobile-rank-stat">
                    <span className="mobile-rank-stat__label">4s</span>
                    <span className="mobile-rank-stat__val">{b.fours}</span>
                  </div>
                  <div className="mobile-rank-stat">
                    <span className="mobile-rank-stat__label">6s</span>
                    <span className="mobile-rank-stat__val">{b.sixes}</span>
                  </div>
                  <div className="mobile-rank-stat">
                    <span className="mobile-rank-stat__label">Strike Rate</span>
                    <span className="mobile-rank-stat__val">
                      {calculateStrikeRate(b.runs, b.balls)}
                    </span>
                  </div>
                </div>
              </div>
            );
          })}
        </div>

        <div className="scorecard-summary-row">
          <span>
            <strong>Extras:</strong> {totalExtras} (WD {innings.extras?.wides || 0}, NB{' '}
            {innings.extras?.noBalls || 0}, B {innings.extras?.byes || 0}, LB{' '}
            {innings.extras?.legByes || 0})
          </span>
          <span>
            <strong>Total:</strong> {innings.runs}/{innings.wickets} in{' '}
            {formatOvers(innings.legalBalls)} overs
          </span>
        </div>
      </section>

      {/* Fall of Wickets */}
      <section className="dash-panel" aria-label="Fall of Wickets">
        <div className="dash-panel__header">
          <h2 className="dash-panel__title">Fall of Wickets</h2>
        </div>

        {innings.fallOfWickets.length === 0 ? (
          <p className="team-card__summary">No wickets fallen yet.</p>
        ) : (
          <div className="fow-list">
            {innings.fallOfWickets.map((fow) => (
              <span key={`${fow.wicketNumber}-${fow.over}`} className="fow-pill">
                <strong>{fow.score}</strong> ({fow.batsmanName}, {fow.over} ov)
              </span>
            ))}
          </div>
        )}
      </section>

      {/* Bowling Card */}
      <section className="dash-panel" aria-label="Bowling Scorecard">
        <div className="dash-panel__header">
          <h2 className="dash-panel__title">{innings.bowlingTeamName} — Bowling</h2>
        </div>

        {/* Desktop & Tablet Table */}
        <div className="scorecard-table-wrap desktop-table-only">
          <table className="scorecard-table">
            <thead>
              <tr>
                <th>Bowler</th>
                <th className="num">O</th>
                <th className="num">M</th>
                <th className="num">R</th>
                <th className="num">W</th>
                <th className="num">Econ</th>
              </tr>
            </thead>
            <tbody>
              {innings.bowlers.map((bw) => (
                <tr key={bw.id || bw.name}>
                  <td className="batter-name">{bw.name}</td>
                  <td className="num">{formatOvers(bw.balls)}</td>
                  <td className="num">{bw.maidens}</td>
                  <td className="num">{bw.runs}</td>
                  <td className="num">{bw.wickets}</td>
                  <td className="num">{calculateEconomy(bw.runs, bw.balls)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {/* Mobile Bowling Cards */}
        <div className="mobile-cards-only" aria-label="Mobile Bowling Cards">
          {innings.bowlers.map((bw) => (
            <div key={bw.id || bw.name} className="mobile-rank-card">
              <div className="mobile-rank-card__top">
                <span className="batter-name">{bw.name}</span>
                <span className="dash-badge">
                  {bw.wickets}/{bw.runs}
                </span>
              </div>
              <div className="mobile-rank-card__stats">
                <div className="mobile-rank-stat">
                  <span className="mobile-rank-stat__label">Overs</span>
                  <span className="mobile-rank-stat__val">{formatOvers(bw.balls)}</span>
                </div>
                <div className="mobile-rank-stat">
                  <span className="mobile-rank-stat__label">Maidens</span>
                  <span className="mobile-rank-stat__val">{bw.maidens}</span>
                </div>
                <div className="mobile-rank-stat">
                  <span className="mobile-rank-stat__label">Economy</span>
                  <span className="mobile-rank-stat__val">
                    {calculateEconomy(bw.runs, bw.balls)}
                  </span>
                </div>
              </div>
            </div>
          ))}
        </div>
      </section>
    </div>
  );
}
