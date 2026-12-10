import { Link } from 'react-router-dom';
import { ArrowUpRight, BarChart3, Calendar, Clock, MapPin, Radio, Users } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { resolveUploadUrl } from '../../services/api/userProfileApi';
import { formatOvers } from '../../utils/cricketConstants';
import '../../styles/components.css';
import '../../styles/matches.css';

function getStatusClass(status) {
  switch (status) {
    case 'Live':
      return 'match-status--live';
    case 'Completed':
      return 'match-status--completed';
    case 'Cancelled':
      return 'match-status--cancelled';
    default:
      return 'match-status--upcoming';
  }
}

export default function MatchCard({ match }) {
  const { user, isAdmin, isScorer } = useAuth();
  const team1 = match.team1 || match.homeTeam || { name: 'Team 1', shortCode: 'T1' };
  const team2 = match.team2 || match.awayTeam || { name: 'Team 2', shortCode: 'T2' };
  const { innings } = match;
  const canScoreMatch = Boolean(
    isAdmin ||
      isScorer ||
      (user &&
        (match.createdById === user.id ||
          match.team1CaptainId === user.id ||
          match.team2CaptainId === user.id))
  );

  return (
    <article className="match-card">
      <div className="match-card__top">
        <span className="match-card__format">
          {match.format} &bull; {match.overs} Overs
        </span>
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.4rem' }}>
          <span className="dash-badge dash-badge--neutral" style={{ fontSize: '0.7rem' }}>
            {String(match.matchTitle || match.tournamentName || '').includes('[DEMO]') ||
            String(match.tournamentName || '').includes('(Demo)')
              ? 'DEMO'
              : 'LOCAL'}
          </span>
          <span className={`match-card__status ${getStatusClass(match.status)}`}>
            <span className="match-card__status-dot" aria-hidden="true" />
            {match.status}
          </span>
        </div>
      </div>

      {match.tournamentName && (
        <p className="match-card__tournament">{match.tournamentName}</p>
      )}

      <div className="match-card__teams">
        <div className="match-card__team">
          <div
            className={`match-card__team-logo team-card__crest--${team1.crestTheme || 'emerald'}`}
            aria-hidden="true"
          >
            {resolveUploadUrl(team1.logoUrl) ? (
              <img
                src={resolveUploadUrl(team1.logoUrl)}
                alt={`${team1.name} logo`}
                onError={(e) => {
                  e.currentTarget.style.display = 'none';
                }}
              />
            ) : (
              team1.shortCode
            )}
          </div>
          <span className="match-card__team-name">{team1.name}</span>
        </div>

        <span className="match-card__vs" aria-label="versus">
          VS
        </span>

        <div className="match-card__team">
          <div
            className={`match-card__team-logo team-card__crest--${team2.crestTheme || 'navy'}`}
            aria-hidden="true"
          >
            {resolveUploadUrl(team2.logoUrl) ? (
              <img
                src={resolveUploadUrl(team2.logoUrl)}
                alt={`${team2.name} logo`}
                onError={(e) => {
                  e.currentTarget.style.display = 'none';
                }}
              />
            ) : (
              team2.shortCode
            )}
          </div>
          <span className="match-card__team-name">{team2.name}</span>
        </div>
      </div>

      {((match.status === 'Live' && innings) ||
        (match.status === 'Completed' && (match.result || innings))) && (
        <div className="match-card__score-line">
          {match.status === 'Live'
            ? `${innings.battingTeamName}: ${innings.runs}/${innings.wickets} (${formatOvers(
                innings.legalBalls
              )} ov)`
            : match.result ||
              `${innings.battingTeamName}: ${innings.runs}/${innings.wickets}`}
        </div>
      )}

      <div className="match-card__details">
        <div className="match-card__detail-row">
          <Calendar size={15} className="match-card__detail-icon" />
          <span>{match.date}</span>
        </div>
        <div className="match-card__detail-row">
          <Clock size={15} className="match-card__detail-icon" />
          <span>{match.time}</span>
        </div>
        <div className="match-card__detail-row">
          <MapPin size={15} className="match-card__detail-icon" />
          <span>{match.venue}</span>
        </div>
      </div>

      <div className="match-card__actions" style={{ flexWrap: 'wrap' }}>
        <Link to={`/matches/${match.id}`} className="btn btn-outline-accent btn-sm">
          View Match
          <ArrowUpRight size={14} />
        </Link>

        {canScoreMatch && match.status !== 'Completed' ? (
          <Link to={`/matches/${match.id}/live`} className="btn btn-primary btn-sm">
            <Radio size={14} />
            Score Match
          </Link>
        ) : match.status === 'Live' ? (
          <Link to={`/matches/${match.id}/live`} className="btn btn-primary btn-sm">
            <Radio size={14} />
            Live Scoreboard
          </Link>
        ) : null}

        <Link to={`/matches/${match.id}?tab=analysis`} className="btn btn-secondary btn-sm">
          <BarChart3 size={14} />
          Insights
        </Link>

        <Link to={`/matches/${match.id}?tab=squads`} className="btn btn-secondary btn-sm">
          <Users size={14} />
          Squads
        </Link>
      </div>
    </article>
  );
}
