import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import {
  AlertCircle,
  ArrowLeft,
  Award,
  Calendar,
  CheckCircle2,
  Clock,
  Download,
  FileText,
  MapPin,
  Radio,
  Share2,
  Shield,
  Trophy,
  Users,
} from 'lucide-react';
import Scorecard from '../../components/matches/Scorecard';
import Commentary from '../../components/matches/Commentary';
import MatchAnalysisView from '../../components/matches/MatchAnalysisView';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import Modal from '../../components/Modal';
import { mapScorecardDto } from '../../utils/scorecardMapper';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import {
  deleteMatchApi,
  fetchMatchById,
  setPlayerOfTheMatchApi,
  updateMatchApi,
  updateMatchStatusApi,
} from '../../services/api/matchesApi';
import { exportMatchReport, exportScorecardCsv } from '../../utils/reportExport';
import { fetchLiveScore } from '../../services/api/scoringApi';
import { subscribeToLiveScore } from '../../services/liveSocketService';
import { fetchTeamById } from '../../services/api/teamsApi';
import { recordUserActivityApi } from '../../services/api/userProfileApi';
import {
  fetchMatchAnalysis,
  fetchMatchScorecard,
} from '../../services/api/analyticsApi';
import {
  fetchMatchAvailabilityApi,
  fetchPlayingXiApi,
  setPlayingXiApi,
  updateMatchAvailabilityApi,
} from '../../services/api/squadApi';
import '../../styles/matches.css';
import '../../styles/profile.css';

const TABS = [
  { id: 'info', label: 'Info' },
  { id: 'overview', label: 'Summary' },
  { id: 'scorecard', label: 'Scorecard' },
  { id: 'commentary', label: 'Commentary' },
  { id: 'overs', label: 'Overs' },
  { id: 'analysis', label: 'Insights' },
  { id: 'squads', label: 'Squads' },
];

export default function MatchDetails() {
  const { id } = useParams();
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { isAuthenticated, isAdmin, isScorer, isCaptainOf, user } = useAuth();
  const toast = useToast();

  const [match, setMatch] = useState(null);
  const [matchScorecard, setMatchScorecard] = useState(null);
  const [liveScore, setLiveScore] = useState(null);
  const [analysis, setAnalysis] = useState(null);
  const [playingXi, setPlayingXi] = useState([]);
  const [availability, setAvailability] = useState([]);
  const [team1Detail, setTeam1Detail] = useState(null);
  const [team2Detail, setTeam2Detail] = useState(null);
  const [selectedXiIds, setSelectedXiIds] = useState([]);
  const [selectedSubIds, setSelectedSubIds] = useState([]);
  const [captainPlayerId, setCaptainPlayerId] = useState('');
  const [keeperPlayerId, setKeeperPlayerId] = useState('');
  const [xiTeamId, setXiTeamId] = useState('');
  const [squadFeedback, setSquadFeedback] = useState({ type: '', message: '' });
  const [activeTab, setActiveTab] = useState(() => {
    const t = searchParams.get('tab');
    return TABS.some((x) => x.id === t) ? t : 'overview';
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [rescheduleOpen, setRescheduleOpen] = useState(false);
  const [rescheduleDate, setRescheduleDate] = useState('');
  const [rescheduleTime, setRescheduleTime] = useState('');
  const [rescheduleVenue, setRescheduleVenue] = useState('');
  const [rescheduling, setRescheduling] = useState(false);
  const [potmSelection, setPotmSelection] = useState('');
  const [savingPotm, setSavingPotm] = useState(false);

  const canManageScoring = Boolean(
    isAdmin ||
      isScorer ||
      (user &&
        match &&
        (match.createdById === user.id ||
          isCaptainOf(match.team1Id) ||
          isCaptainOf(match.team2Id)))
  );

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError('');

    Promise.all([
      fetchMatchById(id),
      fetchMatchScorecard(id).catch(() => null),
      fetchMatchAnalysis(id).catch(() => null),
      fetchPlayingXiApi(id).catch(() => []),
      isAuthenticated ? fetchMatchAvailabilityApi(id).catch(() => []) : Promise.resolve([]),
      fetchLiveScore(id).catch(() => null),
    ])
      .then(async ([mData, scData, anData, xiData, availData, liveData]) => {
        if (!active) return;
        setMatch(mData);
        setMatchScorecard(scData);
        setAnalysis(anData);
        setLiveScore(liveData);
        setPlayingXi(Array.isArray(xiData) ? xiData : []);
        setAvailability(Array.isArray(availData) ? availData : []);
        if (mData?.team1Id) {
          setXiTeamId(String(mData.team1Id));
          const [t1, t2] = await Promise.all([
            fetchTeamById(mData.team1Id).catch(() => null),
            fetchTeamById(mData.team2Id).catch(() => null),
          ]);
          if (active) {
            setTeam1Detail(t1);
            setTeam2Detail(t2);
          }
        }
        if (isAuthenticated && mData?.id) {
          recordUserActivityApi({
            entityType: 'MATCH',
            entityId: mData.id,
            entityTitle: mData.matchTitle || `${mData.team1Name} vs ${mData.team2Name}`,
            targetLink: `/matches/${mData.id}`,
          }).catch(() => {});
        }
      })
      .catch((err) => {
        if (active) setError(err.normalizedMessage || 'Match not found.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [id]);

  useEffect(() => {
    if (!id || match?.status !== 'LIVE') return undefined;
    let active = true;
    const unsubscribe = subscribeToLiveScore(id, (updatedLive) => {
      if (!active || !updatedLive) return;
      setLiveScore(updatedLive);
      fetchMatchScorecard(id).then((sc) => {
        if (active && sc) setMatchScorecard(sc);
      }).catch(() => {});
    });
    return () => {
      active = false;
      unsubscribe();
    };
  }, [id, match?.status]);

  if (loading) {
    return (
      <section className="section">
        <div className="container">
          <LoadingSkeleton count={3} />
        </div>
      </section>
    );
  }

  if (error || !match) {
    return (
      <section className="section">
        <div className="container">
          <div className="empty-state">
            <div className="empty-state__icon">
              <Trophy size={26} />
            </div>
            <h1 className="empty-state__title">Match Not Found</h1>
            <p className="empty-state__desc">{error || 'Unable to load match details.'}</p>
            <Link to="/matches" className="btn btn-primary">
              <ArrowLeft size={16} /> Back to Matches
            </Link>
          </div>
        </div>
      </section>
    );
  }

  return (
    <section className="section">
      <div className="container">
        <div style={{ marginBottom: '1.25rem' }}>
          <Link to="/matches" className="btn btn-ghost">
            <ArrowLeft size={16} /> Back to Matches
          </Link>
        </div>

        <div className="match-hero">
          <div className="match-hero__top">
            <div>
              <span className="section-title__eyebrow">
                {match.tournamentName || 'CricketHub Fixture'}
              </span>
              <h1 className="team-hero__title">
                {match.matchTitle || `${match.team1Name} vs ${match.team2Name}`}
              </h1>
            </div>

            <span
              className={`match-card__status ${
                match.status === 'LIVE'
                  ? 'match-status--live'
                  : match.status === 'COMPLETED'
                    ? 'match-status--completed'
                    : 'match-status--upcoming'
              }`}
            >
              <span className="match-card__status-dot" aria-hidden="true" />
              {match.status}
            </span>
          </div>

          <div className="match-hero__teams">
            <div className="match-hero__team">
              <div className="match-card__team-logo team-card__crest--emerald">
                {match.team1ShortCode || 'T1'}
              </div>
              <div>
                <div className="member-card__name">{match.team1Name}</div>
                <div className="member-card__role">{match.format} Squad</div>
              </div>
            </div>

            <span className="match-card__vs">VS</span>

            <div className="match-hero__team match-hero__team--right">
              <div>
                <div className="member-card__name">{match.team2Name}</div>
                <div className="member-card__role">{match.format} Squad</div>
              </div>
              <div className="match-card__team-logo team-card__crest--navy">
                {match.team2ShortCode || 'T2'}
              </div>
            </div>
          </div>

          <div className="team-hero__meta">
            <span className="team-hero__meta-item">
              <Calendar size={15} /> {match.matchDate}
            </span>
            <span className="team-hero__meta-item">
              <Clock size={15} /> {match.matchTime}
            </span>
            <span className="team-hero__meta-item">
              <MapPin size={15} /> {match.venue}
            </span>
            <span className="team-hero__meta-item">
              <Trophy size={15} /> {match.format} ({match.overs} Overs)
            </span>
          </div>

          {match.resultSummary && (
            <div className="match-card__score-line">{match.resultSummary}</div>
          )}

          <div className="match-hero__controls" style={{ display: 'flex', gap: '0.65rem', flexWrap: 'wrap' }}>
            {match.status === 'COMPLETED' ? (
              <button
                type="button"
                className="btn btn-primary"
                onClick={() => setActiveTab('scorecard')}
              >
                <Trophy size={16} /> View Final Scorecard
              </button>
            ) : (
              <button
                type="button"
                className="btn btn-primary"
                onClick={() => navigate(`/matches/${match.id}/live`)}
              >
                <Radio size={16} />{' '}
                {match.status === 'LIVE'
                  ? canManageScoring
                    ? 'Open Live Scoring'
                    : 'Watch Live Scoreboard'
                  : canManageScoring
                    ? 'Start Match & Scoring'
                    : 'Open Live Center'}
              </button>
            )}
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => exportMatchReport(match, matchScorecard, analysis)}
            >
              <FileText size={16} /> Match Report
            </button>
            {(matchScorecard?.innings || []).length > 0 && (
              <button
                type="button"
                className="btn btn-secondary"
                onClick={() => exportScorecardCsv(match, matchScorecard)}
              >
                <Download size={16} /> Scorecard CSV
              </button>
            )}
            {canManageScoring &&
              match.status !== 'COMPLETED' &&
              match.status !== 'ABANDONED' && (
                <>
                  <button
                    type="button"
                    className="btn btn-secondary"
                    onClick={() => {
                      setRescheduleDate(match.matchDate || '');
                      setRescheduleTime(match.matchTime || '');
                      setRescheduleVenue(match.venue || '');
                      setRescheduleOpen(true);
                    }}
                  >
                    <Calendar size={16} /> Reschedule
                  </button>
                  <button
                    type="button"
                    className="btn btn-secondary"
                    onClick={async () => {
                      if (!window.confirm('Mark this match as Abandoned? This cannot be undone.')) return;
                      try {
                        const updated = await updateMatchStatusApi(
                          match.id,
                          'ABANDONED',
                          isAdmin ? 'Abandoned by administrator' : 'Abandoned by match organizer'
                        );
                        setMatch(updated);
                        setSquadFeedback({ type: 'success', message: 'Match marked as Abandoned.' });
                      } catch (err) {
                        setSquadFeedback({ type: 'error', message: err.normalizedMessage || 'Unable to update match status.' });
                      }
                    }}
                  >
                    Abandon Match
                  </button>
                </>
              )}
            {canManageScoring && (match.status === 'UPCOMING' || match.status === 'ABANDONED') && (
              <button
                type="button"
                className="btn btn-ghost"
                onClick={async () => {
                  if (!window.confirm('Delete this fixture permanently?')) return;
                  try {
                    await deleteMatchApi(match.id);
                    navigate('/matches', { replace: true });
                  } catch (err) {
                    setSquadFeedback({ type: 'error', message: err.normalizedMessage || 'Unable to delete match.' });
                  }
                }}
              >
                Delete Fixture
              </button>
            )}
            <button
              type="button"
              className="btn btn-secondary"
              onClick={async () => {
                const url = window.location.href;
                let text = `🏏 ${match.matchTitle || `${match.team1Name} vs ${match.team2Name}`} on CricketHub`;
                if (match.status === 'LIVE' && liveScore?.battingTeamName) {
                  const otherTeam =
                    liveScore.battingTeamName === match.team1Name ? match.team2Name : match.team1Name;
                  text = `🏏 ${liveScore.battingTeamName} ${liveScore.totalRuns ?? 0}/${liveScore.totalWickets ?? 0} (${liveScore.oversCompleted || '0.0'}) vs ${otherTeam} — watch live on CricketHub`;
                } else if (match.status === 'COMPLETED' && match.resultSummary) {
                  text = `🏏 ${match.resultSummary} — CricketHub`;
                }
                if (navigator.share) {
                  try {
                    await navigator.share({
                      title: match.matchTitle || 'CricketHub Match',
                      text,
                      url,
                    });
                    return;
                  } catch {
                    // Fallback to clipboard if user cancels or share fails
                  }
                }
                try {
                  await navigator.clipboard?.writeText(`${text} ${url}`);
                } catch {
                  // Ignore clipboard errors
                }
                toast?.showToast?.('Link copied');
                setSquadFeedback({ type: 'success', message: 'Link copied' });
              }}
            >
              <Share2 size={16} /> Share
            </button>
          </div>
        </div>

        <div className="team-tabs" role="tablist" aria-label="Match Details Tabs">
          {TABS.map((tab) => (
            <button
              key={tab.id}
              type="button"
              role="tab"
              aria-selected={activeTab === tab.id}
              onClick={() => setActiveTab(tab.id)}
              className={`team-tab ${activeTab === tab.id ? 'team-tab--active' : ''}`}
            >
              {tab.label}
            </button>
          ))}
        </div>

        {activeTab === 'info' && (
          <section className="dash-panel">
            <h2 className="dash-panel__title">Match Information</h2>
            <p className="info-bio">{match.description || 'Official CricketHub match fixture.'}</p>
            <div className="info-list">
              <div className="info-row">
                <span className="info-row__label">Match Title</span>
                <span className="info-row__value">
                  {match.matchTitle || `${match.team1Name} vs ${match.team2Name}`}
                </span>
              </div>
              <div className="info-row">
                <span className="info-row__label">Tournament</span>
                <span className="info-row__value">{match.tournamentName || 'Independent Fixture'}</span>
              </div>
              <div className="info-row">
                <span className="info-row__label">Date &amp; Time</span>
                <span className="info-row__value">{match.matchDate} &bull; {match.matchTime}</span>
              </div>
              <div className="info-row">
                <span className="info-row__label">Venue / Ground</span>
                <span className="info-row__value">{match.venue}</span>
              </div>
              <div className="info-row">
                <span className="info-row__label">Format &amp; Overs</span>
                <span className="info-row__value">{match.format} ({match.overs} Overs)</span>
              </div>
              <div className="info-row">
                <span className="info-row__label">Toss</span>
                <span className="info-row__value">
                  {match.tossWinner
                    ? `${match.tossWinner} elected to ${match.tossDecision || 'bat'}`
                    : 'Pending'}
                </span>
              </div>
            </div>
          </section>
        )}

        {activeTab === 'overview' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem' }}>
            {match.status === 'LIVE' && liveScore && liveScore.battingTeamName && (
              <section className="dash-panel" aria-label="Live Match Tracker">
                <div className="dash-panel__header">
                  <h2 className="dash-panel__title" style={{ display: 'inline-flex', alignItems: 'center', gap: '0.5rem' }}>
                    <span className="match-card__status match-status--live">
                      <span className="match-card__status-dot" aria-hidden="true" />
                      LIVE
                    </span>
                    {liveScore.battingTeamName}: {liveScore.totalRuns ?? 0}/{liveScore.totalWickets ?? 0} ({liveScore.oversCompleted || '0.0'} ov)
                  </h2>
                  <span className="dash-badge dash-badge--neutral">
                    CRR: {Number(liveScore.currentRunRate || 0).toFixed(2)}
                  </span>
                </div>

                {liveScore.targetRuns != null && (
                  <div className="stats-grid" style={{ marginBottom: '0.85rem' }}>
                    <div className="stat-card">
                      <span className="stat-card__label">Target</span>
                      <strong className="stat-card__value">{liveScore.targetRuns}</strong>
                    </div>
                    <div className="stat-card">
                      <span className="stat-card__label">Runs Needed</span>
                      <strong className="stat-card__value">
                        {Math.max(0, liveScore.targetRuns - (liveScore.totalRuns || 0))}
                      </strong>
                    </div>
                    <div className="stat-card">
                      <span className="stat-card__label">Balls Left</span>
                      <strong className="stat-card__value">
                        {Math.max(0, (liveScore.oversLimit || match.overs || 20) * 6 - (liveScore.totalLegalBalls || 0))}
                      </strong>
                    </div>
                    <div className="stat-card">
                      <span className="stat-card__label">Required RR</span>
                      <strong className="stat-card__value">
                        {liveScore.requiredRunRate != null ? Number(liveScore.requiredRunRate).toFixed(2) : '0.00'}
                      </strong>
                    </div>
                  </div>
                )}

                <div className="info-list" style={{ marginBottom: '0.85rem' }}>
                  {liveScore.strikerName && (
                    <div className="info-row">
                      <span className="info-row__label">Striker*</span>
                      <span className="info-row__value">
                        {liveScore.strikerName} {liveScore.strikerRuns ?? 0}({liveScore.strikerBalls ?? 0})
                      </span>
                    </div>
                  )}
                  {liveScore.nonStrikerName && (
                    <div className="info-row">
                      <span className="info-row__label">Non-Striker</span>
                      <span className="info-row__value">
                        {liveScore.nonStrikerName} {liveScore.nonStrikerRuns ?? 0}({liveScore.nonStrikerBalls ?? 0})
                      </span>
                    </div>
                  )}
                  {liveScore.currentBowlerName && (
                    <div className="info-row">
                      <span className="info-row__label">Bowler</span>
                      <span className="info-row__value">
                        {liveScore.currentBowlerName} ({liveScore.currentBowlerWickets ?? 0}/{liveScore.currentBowlerRuns ?? 0}, {liveScore.currentBowlerOvers || '0.0'} ov)
                      </span>
                    </div>
                  )}
                </div>

                {(liveScore.recentBalls || []).length > 0 && (
                  <div className="recent-balls-row" aria-label="Last 6 balls">
                    <span className="recent-balls-label">Last 6 balls:</span>
                    {liveScore.recentBalls.slice(-6).map((b, idx) => (
                      <span key={`${b}-${idx}`} className="ball-chip">
                        {b}
                      </span>
                    ))}
                  </div>
                )}
              </section>
            )}

            <section className="dash-panel">
              <h2 className="dash-panel__title">Match Summary</h2>
              <p className="info-bio">{match.resultSummary || match.description || 'Official CricketHub match fixture.'}</p>
              {(matchScorecard?.innings || []).length > 0 && (
                <div className="request-list" style={{ marginBottom: '0.85rem' }}>
                  {matchScorecard.innings.map((rawInn, idx) => {
                    const inn = rawInn?.scorecard || rawInn;
                    return (
                      <div key={inn.inningsId || idx} className="request-row">
                        <div className="request-row__info">
                          <span className="request-row__title">
                            Innings {inn.inningsNumber || idx + 1}: {inn.battingTeamName}
                          </span>
                          <span className="request-row__meta">vs {inn.bowlingTeamName}</span>
                        </div>
                        <span className="dash-badge">
                          {inn.totalRuns}/{inn.totalWickets} ({inn.oversCompleted} ov)
                        </span>
                      </div>
                    );
                  })}
                </div>
              )}
              <div className="info-list">
                <div className="info-row">
                  <span className="info-row__label">Toss</span>
                  <span className="info-row__value">
                    {match.tossWinner
                      ? `${match.tossWinner} elected to ${match.tossDecision || 'bat'}`
                      : 'Pending'}
                  </span>
                </div>
                <div className="info-row">
                  <span className="info-row__label">Format &amp; Overs</span>
                  <span className="info-row__value">
                    {match.format} ({match.overs} Overs)
                  </span>
                </div>
                {match.winningTeamName && (
                  <div className="info-row">
                    <span className="info-row__label"><Trophy size={14} /> Winner</span>
                    <span className="info-row__value">{match.winningTeamName}</span>
                  </div>
                )}
                {match.playerOfTheMatch && (
                  <div className="info-row">
                    <span className="info-row__label"><Award size={14} /> Player of the Match</span>
                    <span className="info-row__value">{match.playerOfTheMatch}</span>
                  </div>
                )}
              </div>

              {match.status === 'COMPLETED' && !match.playerOfTheMatch && canManageScoring && (
                <div style={{ marginTop: '1rem', display: 'flex', gap: '0.6rem', flexWrap: 'wrap', alignItems: 'center' }}>
                  <select
                    className="teams-filter-select"
                    value={potmSelection}
                    onChange={(e) => setPotmSelection(e.target.value)}
                    aria-label="Select Player of the Match"
                  >
                    <option value="">Select Player of the Match...</option>
                    {[
                      ...(team1Detail?.players || team1Detail?.squadPlayers || []),
                      ...(team2Detail?.players || team2Detail?.squadPlayers || []),
                    ].map((p) => (
                      <option key={p.id} value={p.fullName}>
                        {p.fullName}
                      </option>
                    ))}
                  </select>
                  <button
                    type="button"
                    className="btn btn-sm btn-primary"
                    disabled={!potmSelection || savingPotm}
                    onClick={async () => {
                      setSavingPotm(true);
                      try {
                        const updated = await setPlayerOfTheMatchApi(match.id, potmSelection);
                        setMatch(updated);
                        toast?.showToast?.('Player of the Match saved');
                      } catch (err) {
                        setSquadFeedback({ type: 'error', message: err.normalizedMessage || 'Unable to set Player of the Match.' });
                      } finally {
                        setSavingPotm(false);
                      }
                    }}
                  >
                    {savingPotm ? 'Saving...' : 'Save POTM'}
                  </button>
                </div>
              )}
            </section>

            {(matchScorecard?.innings || []).length > 0 && (
              <section className="dash-panel">
                <h2 className="dash-panel__title">Match Highlights</h2>
                <div className="request-list">
                  {matchScorecard.innings.flatMap((rawInn, idx) => {
                    const inn = rawInn?.scorecard || rawInn;
                    const batHighlights = (inn.batting || [])
                      .filter((b) => (b.runs || 0) >= 30)
                      .map((b) => (
                        <div key={`bat-${idx}-${b.playerId}`} className="request-row">
                          <div className="request-row__info">
                            <span className="request-row__title">{b.playerName}</span>
                            <span className="request-row__meta">
                              {inn.battingTeamName} &bull; {b.fours} fours, {b.sixes} sixes
                            </span>
                          </div>
                          <span className="dash-badge">
                            {b.runs}({b.ballsFaced}){b.out ? '' : '*'}
                          </span>
                        </div>
                      ));
                    const bowlHighlights = (inn.bowling || [])
                      .filter((bw) => (bw.wicketsTaken || 0) >= 2)
                      .map((bw) => (
                        <div key={`bowl-${idx}-${bw.playerId}`} className="request-row">
                          <div className="request-row__info">
                            <span className="request-row__title">{bw.playerName}</span>
                            <span className="request-row__meta">
                              {inn.bowlingTeamName} &bull; {bw.overs} overs
                            </span>
                          </div>
                          <span className="dash-badge dash-badge--neutral">
                            {bw.wicketsTaken}/{bw.runsConceded}
                          </span>
                        </div>
                      ));
                    return [...batHighlights, ...bowlHighlights];
                  })}
                </div>
              </section>
            )}
          </div>
        )}

        {activeTab === 'squads' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem' }}>
            {squadFeedback.message && (
              <div className={`auth-alert ${squadFeedback.type === 'error' ? 'auth-alert--error' : 'auth-alert--success'}`} role="status">
                {squadFeedback.type === 'error' ? <AlertCircle size={18} /> : <CheckCircle2 size={18} />}
                <span>{squadFeedback.message}</span>
              </div>
            )}

            {isAuthenticated && (
              <section className="dash-panel">
                <div className="dash-panel__header">
                  <h2 className="dash-panel__title">Player Availability</h2>
                </div>
                <div style={{ display: 'flex', gap: '0.6rem', flexWrap: 'wrap', marginBottom: '1rem' }}>
                  {['YES', 'MAYBE', 'NO'].map((statusOpt) => (
                    <button
                      key={statusOpt}
                      type="button"
                      className="btn btn-sm btn-secondary"
                      onClick={async () => {
                        try {
                          await updateMatchAvailabilityApi(id, { status: statusOpt });
                          const updated = await fetchMatchAvailabilityApi(id).catch(() => []);
                          setAvailability(updated);
                          setSquadFeedback({ type: 'success', message: `Availability marked as ${statusOpt}.` });
                        } catch (err) {
                          setSquadFeedback({ type: 'error', message: err.normalizedMessage || 'Unable to update availability.' });
                        }
                      }}
                    >
                      {statusOpt === 'YES' ? 'In (Available)' : statusOpt === 'NO' ? 'Out' : 'Maybe'}
                    </button>
                  ))}
                </div>
                {availability.length > 0 && (
                  <div className="request-list">
                    {availability.map((a) => (
                      <div key={a.id} className="request-row">
                        <span className="request-row__title">{a.fullName}</span>
                        <span className="dash-badge dash-badge--neutral">{a.status}</span>
                      </div>
                    ))}
                  </div>
                )}
              </section>
            )}

            <section className="dash-panel">
              <div className="dash-panel__header">
                <h2 className="dash-panel__title" style={{ display: 'flex', alignItems: 'center', gap: '0.45rem' }}>
                  <Users size={18} /> Playing XI
                </h2>
              </div>
              <div className="form-grid-2">
                {playingXi.map((teamXi) => (
                  <div key={teamXi.teamId} className="dash-panel">
                    <h3 className="dash-panel__title">{teamXi.teamName} ({teamXi.players.length}/11)</h3>
                    {teamXi.players.length === 0 ? (
                      <p className="team-card__summary">Playing XI not announced yet.</p>
                    ) : (
                      <div className="request-list">
                        {teamXi.players.map((p) => (
                          <div key={p.playerId} className="request-row">
                            <Link to={`/players/${p.playerId}`} className="request-row__title">
                              {p.battingOrder}. {p.playerName}
                            </Link>
                            <div className="request-row__actions">
                              {p.captain && <span className="dash-badge">C</span>}
                              {p.wicketkeeper && <span className="dash-badge dash-badge--neutral">WK</span>}
                              {p.substitute && <span className="dash-badge dash-badge--neutral">SUB</span>}
                            </div>
                          </div>
                        ))}
                      </div>
                    )}
                  </div>
                ))}
              </div>
            </section>

            {match.status === 'UPCOMING' && (isAdmin || isCaptainOf(team1Detail) || isCaptainOf(team2Detail)) && (
              <section className="dash-panel">
                <h2 className="dash-panel__title">Select Playing XI (11 Players) &amp; Substitutes</h2>
                <div style={{ display: 'flex', gap: '0.5rem', marginBottom: '0.75rem', flexWrap: 'wrap' }}>
                  {(isAdmin || isCaptainOf(team1Detail)) && (
                    <button
                      type="button"
                      className={`btn btn-sm ${xiTeamId === String(match.team1Id) ? 'btn-primary' : 'btn-secondary'}`}
                      onClick={() => { setXiTeamId(String(match.team1Id)); setSelectedXiIds([]); setSelectedSubIds([]); }}
                    >
                      <Shield size={14} /> {match.team1Name}
                    </button>
                  )}
                  {(isAdmin || isCaptainOf(team2Detail)) && (
                    <button
                      type="button"
                      className={`btn btn-sm ${xiTeamId === String(match.team2Id) ? 'btn-primary' : 'btn-secondary'}`}
                      onClick={() => { setXiTeamId(String(match.team2Id)); setSelectedXiIds([]); setSelectedSubIds([]); }}
                    >
                      <Shield size={14} /> {match.team2Name}
                    </button>
                  )}
                </div>

                {(() => {
                  const activeTeam = xiTeamId === String(match.team2Id) ? team2Detail : team1Detail;
                  const roster = activeTeam?.players || activeTeam?.squadPlayers || [];
                  return roster.length === 0 ? (
                    <p className="team-card__summary">No rostered players in this team yet.</p>
                  ) : (
                    <>
                      <div className="request-list" style={{ marginBottom: '0.75rem' }}>
                        {roster.map((p) => {
                          const checked = selectedXiIds.includes(p.id);
                          const isSub = selectedSubIds.includes(p.id);
                          return (
                            <label key={p.id} className="request-row" style={{ cursor: 'pointer' }}>
                              <span style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                                <input
                                  type="checkbox"
                                  checked={checked}
                                  onChange={() => {
                                    setSelectedSubIds((subs) => subs.filter((x) => x !== p.id));
                                    setSelectedXiIds((prev) =>
                                      prev.includes(p.id)
                                        ? prev.filter((x) => x !== p.id)
                                        : prev.length < 11
                                          ? [...prev, p.id]
                                          : prev
                                    );
                                  }}
                                />
                                <span>{p.fullName} ({p.playingRole})</span>
                              </span>
                              <span style={{ display: 'flex', gap: '0.5rem' }}>
                                {checked && (
                                  <>
                                    <button type="button" className={`btn btn-sm ${captainPlayerId === String(p.id) ? 'btn-primary' : 'btn-ghost'}`} onClick={(e) => { e.preventDefault(); setCaptainPlayerId(String(p.id)); }}>C</button>
                                    <button type="button" className={`btn btn-sm ${keeperPlayerId === String(p.id) ? 'btn-primary' : 'btn-ghost'}`} onClick={(e) => { e.preventDefault(); setKeeperPlayerId(String(p.id)); }}>WK</button>
                                  </>
                                )}
                                {!checked && (
                                  <button
                                    type="button"
                                    className={`btn btn-sm ${isSub ? 'btn-secondary' : 'btn-ghost'}`}
                                    onClick={(e) => {
                                      e.preventDefault();
                                      setSelectedSubIds((subs) =>
                                        subs.includes(p.id)
                                          ? subs.filter((x) => x !== p.id)
                                          : subs.length < 4
                                            ? [...subs, p.id]
                                            : subs
                                      );
                                    }}
                                  >
                                    {isSub ? 'Sub ✓' : '+ Sub'}
                                  </button>
                                )}
                              </span>
                            </label>
                          );
                        })}
                      </div>
                      <button
                        type="button"
                        className="btn btn-primary"
                        disabled={selectedXiIds.length !== 11}
                        onClick={async () => {
                          try {
                            await setPlayingXiApi(id, {
                              teamId: Number(xiTeamId),
                              players: [
                                ...selectedXiIds.map((pid, idx) => ({
                                  playerId: pid,
                                  battingOrder: idx + 1,
                                  captain: String(pid) === captainPlayerId,
                                  wicketkeeper: String(pid) === keeperPlayerId,
                                  substitute: false,
                                })),
                                ...selectedSubIds.map((pid, idx) => ({
                                  playerId: pid,
                                  battingOrder: 12 + idx,
                                  captain: false,
                                  wicketkeeper: false,
                                  substitute: true,
                                })),
                              ],
                            });
                            const refreshed = await fetchPlayingXiApi(id);
                            setPlayingXi(refreshed);
                            setSquadFeedback({ type: 'success', message: 'Playing XI saved!' });
                          } catch (err) {
                            setSquadFeedback({ type: 'error', message: err.normalizedMessage || 'Failed to save Playing XI.' });
                          }
                        }}
                      >
                        <Award size={15} /> Save Playing XI ({selectedXiIds.length}/11)
                      </button>
                    </>
                  );
                })()}
              </section>
            )}
          </div>
        )}

        {activeTab === 'scorecard' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '2rem' }}>
            {!matchScorecard || matchScorecard.innings.length === 0 ? (
              <section className="dash-panel">
                <p className="team-card__summary">
                  No innings scorecard recorded yet. Open Live Scoreboard to start scoring.
                </p>
              </section>
            ) : (
              matchScorecard.innings.map((innDetail) => (
                <div
                  key={innDetail.scorecard.inningsId}
                  style={{ display: 'flex', flexDirection: 'column', gap: '1.25rem' }}
                >
                  <div className="scorecard-summary-row">
                    <strong>
                      Innings {innDetail.scorecard.inningsNumber}:{' '}
                      {innDetail.scorecard.battingTeamName}
                    </strong>
                    <span>
                      Powerplay: {innDetail.powerplayRuns}/{innDetail.powerplayWickets}
                    </span>
                  </div>
                  <Scorecard innings={mapScorecardDto(innDetail.scorecard)} />
                </div>
              ))
            )}
          </div>
        )}

        {activeTab === 'commentary' && (
          <Commentary
            commentary={(liveScore?.recentDeliveries || []).map((d) => ({
              id: d.id,
              over: `${d.overNumber}.${d.ballNumber}`,
              badge: d.wicket ? 'W' : String((d.runsScored ?? 0) + (d.extraRuns ?? 0)),
              text:
                d.commentary ||
                `${d.bowlerName || 'Bowler'} to ${d.strikerName || 'Batter'}: ${d.runsScored ?? 0} run(s)`,
            }))}
          />
        )}

        {activeTab === 'overs' && (
          <section className="dash-panel">
            <h2 className="dash-panel__title">Over-by-Over Summaries</h2>
            {!(liveScore?.recentDeliveries || []).length ? (
              <p className="team-card__summary">No completed or active overs recorded yet.</p>
            ) : (
              <div className="request-list">
                {Object.entries(
                  (liveScore.recentDeliveries || []).reduce((acc, d) => {
                    const ov = d.overNumber ?? 0;
                    if (!acc[ov]) acc[ov] = [];
                    acc[ov].push(d);
                    return acc;
                  }, {})
                )
                  .sort(([a], [b]) => Number(b) - Number(a))
                  .map(([overNum, balls]) => {
                    const overRuns = balls.reduce(
                      (sum, b) => sum + (b.runsScored || 0) + (b.extraRuns || 0),
                      0
                    );
                    const overWickets = balls.filter((b) => b.wicket).length;
                    return (
                      <div key={overNum} className="request-row">
                        <div className="request-row__info">
                          <span className="request-row__title">Over {Number(overNum) + 1}</span>
                          <span className="request-row__meta">
                            {balls.map((b) => (b.wicket ? 'W' : (b.runsScored || 0) + (b.extraRuns || 0))).join(' • ')}
                          </span>
                        </div>
                        <span className="dash-badge">
                          {overRuns} runs {overWickets > 0 ? `• ${overWickets} wkt` : ''}
                        </span>
                      </div>
                    );
                  })}
              </div>
            )}
          </section>
        )}

        {activeTab === 'analysis' && <MatchAnalysisView analysis={analysis} />}
      </div>

      <Modal
        isOpen={rescheduleOpen}
        onClose={() => setRescheduleOpen(false)}
        title="Reschedule Match"
      >
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            if (rescheduling) return;
            const dateMatch = /^(\d{4})-(\d{2})-(\d{2})$/.exec(rescheduleDate || '');
            const yr = dateMatch ? Number(dateMatch[1]) : 0;
            if (!dateMatch || yr < 2020 || yr > 2100) {
              setSquadFeedback({
                type: 'error',
                message: 'Match date year must be 4 digits between 2020 and 2100.',
              });
              return;
            }
            setRescheduling(true);
            try {
              const updated = await updateMatchApi(match.id, {
                matchTitle: match.matchTitle,
                team1Id: match.team1Id,
                team2Id: match.team2Id,
                tournamentId: match.tournamentId || null,
                matchDate: rescheduleDate,
                matchTime: rescheduleTime,
                venue: rescheduleVenue.trim(),
                format: match.format,
                overs: match.overs,
                status: match.status,
                tossWinner: match.tossWinner || null,
                tossDecision: match.tossDecision || null,
                resultSummary: match.resultSummary || null,
                winningTeamName: match.winningTeamName || null,
                description: match.description || null,
              });
              setMatch(updated);
              setRescheduleOpen(false);
              setSquadFeedback({ type: 'success', message: 'Match schedule updated.' });
            } catch (err) {
              setSquadFeedback({
                type: 'error',
                message: err.normalizedMessage || 'Unable to reschedule match.',
              });
            } finally {
              setRescheduling(false);
            }
          }}
          style={{ display: 'flex', flexDirection: 'column', gap: '0.85rem' }}
        >
          <label className="form-field">
            <span className="form-field__label">Match Date</span>
            <input
              type="date"
              required
              min="2020-01-01"
              max="2100-12-31"
              value={rescheduleDate}
              onChange={(e) => setRescheduleDate(e.target.value)}
              className="auth-input"
            />
          </label>
          <label className="form-field">
            <span className="form-field__label">Start Time</span>
            <input
              type="time"
              required
              value={rescheduleTime}
              onChange={(e) => setRescheduleTime(e.target.value)}
              className="auth-input"
            />
          </label>
          <label className="form-field">
            <span className="form-field__label">Venue / Ground</span>
            <input
              type="text"
              required
              value={rescheduleVenue}
              onChange={(e) => setRescheduleVenue(e.target.value)}
              className="auth-input"
            />
          </label>
          <div style={{ display: 'flex', justifyContent: 'flex-end', gap: '0.6rem' }}>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => setRescheduleOpen(false)}
            >
              Cancel
            </button>
            <button type="submit" className="btn btn-primary" disabled={rescheduling}>
              {rescheduling ? 'Saving...' : 'Save Schedule'}
            </button>
          </div>
        </form>
      </Modal>
    </section>
  );
}
