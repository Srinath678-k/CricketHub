import {
  calculateRequiredRunRate,
  calculateRunRate,
  formatOvers,
} from '../../utils/cricketConstants';
import '../../styles/scoreboard.css';
import '../../styles/matches.css';

function getBallChipClass(badge) {
  if (badge === '4' || badge === '6') return 'ball-chip ball-chip--boundary';
  if (badge === 'W') return 'ball-chip ball-chip--wicket';
  if (badge === 'WD' || badge === 'NB' || badge === '1B' || badge === '1LB') {
    return 'ball-chip ball-chip--extra';
  }
  return 'ball-chip';
}

export default function Scoreboard({ match, innings }) {
  const crr =
    innings.currentRunRate != null
      ? Number(innings.currentRunRate).toFixed(2)
      : calculateRunRate(innings.runs, innings.legalBalls);
  const rrr =
    innings.requiredRunRate != null
      ? Number(innings.requiredRunRate).toFixed(2)
      : calculateRequiredRunRate(
          innings.target,
          innings.runs,
          match.overs,
          innings.legalBalls
        );
  const striker = innings.batsmen?.[innings.strikerIndex];
  const nonStriker = innings.batsmen?.[innings.nonStrikerIndex];
  const activeBowler = innings.bowlers?.[innings.activeBowlerIndex];
  const currentOverNumber = Math.floor((innings.legalBalls || 0) / 6) + 1;
  const runsNeeded = innings.target != null ? Math.max(0, innings.target - (innings.runs || 0)) : null;
  const ballsLeft = innings.target != null ? Math.max(0, (match.overs || 20) * 6 - (innings.legalBalls || 0)) : null;
  const overBalls = innings.thisOverBalls?.length ? innings.thisOverBalls : innings.recentBalls || [];

  return (
    <section className="scoreboard-banner" aria-label="Live Scoreboard">
      <div className="scoreboard-banner__top">
        <div className="scoreboard-banner__teams">
          <strong>{innings.battingTeamName}</strong> (Batting) vs{' '}
          <strong>{innings.bowlingTeamName}</strong> (Bowling)
        </div>

        <span
          className={`match-card__status ${
            match.status === 'Live' ? 'match-status--live' : 'match-status--completed'
          }`}
        >
          <span className="match-card__status-dot" aria-hidden="true" />
          {match.status} &bull; {match.format}
        </span>
      </div>

      <div className="scoreboard-main-row">
        <div>
          <div className="scoreboard-score">
            {innings.runs}/{innings.wickets}
          </div>
          <div className="scoreboard-overs">
            Overs: {formatOvers(innings.legalBalls)} / {match.overs}.0 &bull; Current Over: {currentOverNumber}
          </div>
        </div>

        <div className="scoreboard-metrics">
          <div className="scoreboard-metric">
            <span className="scoreboard-metric__label">CRR</span>
            <span className="scoreboard-metric__val">{crr}</span>
          </div>

          {innings.target && (
            <>
              <div className="scoreboard-metric">
                <span className="scoreboard-metric__label">Target</span>
                <span className="scoreboard-metric__val">{innings.target}</span>
              </div>
              <div className="scoreboard-metric">
                <span className="scoreboard-metric__label">Need</span>
                <span className="scoreboard-metric__val">{runsNeeded}</span>
              </div>
              <div className="scoreboard-metric">
                <span className="scoreboard-metric__label">Balls Left</span>
                <span className="scoreboard-metric__val">{ballsLeft}</span>
              </div>
              <div className="scoreboard-metric">
                <span className="scoreboard-metric__label">RRR</span>
                <span className="scoreboard-metric__val">{rrr}</span>
              </div>
            </>
          )}

          {striker && (
            <div className="scoreboard-metric">
              <span className="scoreboard-metric__label">Striker*</span>
              <span className="scoreboard-metric__val" style={{ fontSize: '1.05rem' }}>
                {striker.name} {striker.runs}({striker.balls})
              </span>
            </div>
          )}

          {nonStriker && (
            <div className="scoreboard-metric">
              <span className="scoreboard-metric__label">Non-Striker</span>
              <span className="scoreboard-metric__val" style={{ fontSize: '1.05rem' }}>
                {nonStriker.name} {nonStriker.runs}({nonStriker.balls})
              </span>
            </div>
          )}

          {activeBowler && (
            <div className="scoreboard-metric">
              <span className="scoreboard-metric__label">Bowler</span>
              <span className="scoreboard-metric__val" style={{ fontSize: '1.05rem' }}>
                {activeBowler.name} ({activeBowler.wickets}/{activeBowler.runs})
              </span>
            </div>
          )}
        </div>
      </div>

      <div className="recent-balls-row" aria-label="This over deliveries">
        <span className="recent-balls-label">This over:</span>
        {overBalls.length === 0 ? (
          <span className="team-card__summary">No deliveries bowled yet</span>
        ) : (
          overBalls.map((ball, idx) => (
            <span key={`${ball}-${idx}`} className={getBallChipClass(ball)}>
              {ball}
            </span>
          ))
        )}
      </div>
    </section>
  );
}
