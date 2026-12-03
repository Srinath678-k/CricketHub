import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  AlertCircle,
  ArrowLeft,
  CheckCircle2,
  Radio,
  Trophy,
} from 'lucide-react';
import Scoreboard from '../../components/matches/Scoreboard';
import BallControls from '../../components/matches/BallControls';
import Commentary from '../../components/matches/Commentary';
import Scorecard from '../../components/matches/Scorecard';
import MatchAnalysisView from '../../components/matches/MatchAnalysisView';
import LoadingSkeleton from '../../components/LoadingSkeleton';
import { useAuth } from '../../context/AuthContext';
import { fetchMatchAnalysis } from '../../services/api/analyticsApi';
import {
  completeInningsApi,
  completeMatchApi,
  fetchInningsScorecard,
  fetchLiveScore,
  recordDeliveryApi,
  startInningsApi,
  undoDeliveryApi,
} from '../../services/api/scoringApi';
import { fetchMatchById, updateMatchApi } from '../../services/api/matchesApi';
import { fetchTeamById } from '../../services/api/teamsApi';
import { subscribeToLiveScore } from '../../services/liveSocketService';
import '../../styles/scoreboard.css';

function mapLiveScoreToScoreboard(live) {
  const legalBalls = live.totalLegalBalls || 0;
  return {
    match: {
      id: live.matchId,
      overs: live.oversLimit || 20,
      format: live.matchFormat || 'T20',
      status: live.matchStatus === 'LIVE' ? 'Live' : live.matchStatus === 'COMPLETED' ? 'Completed' : 'Upcoming',
    },
    innings: {
      battingTeamName: live.battingTeamName,
      bowlingTeamName: live.bowlingTeamName,
      runs: live.totalRuns || 0,
      wickets: live.totalWickets || 0,
      legalBalls,
      currentRunRate: live.currentRunRate,
      requiredRunRate: live.requiredRunRate,
      target: live.targetRuns || null,
      recentBalls: live.recentBalls || [],
      isCompleted: live.inningsStatus === 'COMPLETED',
      batsmen: [
        live.strikerName
          ? { name: live.strikerName, runs: live.strikerRuns || 0, balls: live.strikerBalls || 0 }
          : null,
        live.nonStrikerName
          ? { name: live.nonStrikerName, runs: live.nonStrikerRuns || 0, balls: live.nonStrikerBalls || 0 }
          : null,
      ].filter(Boolean),
      strikerIndex: 0,
      nonStrikerIndex: 1,
      bowlers: live.currentBowlerName
        ? [
            {
              name: live.currentBowlerName,
              wickets: live.currentBowlerWickets || 0,
              runs: live.currentBowlerRuns || 0,
            },
          ]
        : [],
      activeBowlerIndex: 0,
      commentary: (live.recentCommentary || []).map((c) => ({
        id: c.id,
        over: c.overLabel,
        badge: c.badge,
        text: c.commentary,
      })),
    },
  };
}

function mapScorecardDto(sc) {
  if (!sc) return null;
  const [oversWhole, oversBalls] = String(sc.oversCompleted || '0.0')
    .split('.')
    .map((n) => parseInt(n, 10) || 0);
  return {
    battingTeamName: sc.battingTeamName,
    bowlingTeamName: sc.bowlingTeamName,
    runs: sc.totalRuns,
    wickets: sc.totalWickets,
    legalBalls: oversWhole * 6 + oversBalls,
    isCompleted: sc.status === 'COMPLETED',
    strikerIndex: -1,
    extras: {
      wides: sc.wides,
      noBalls: sc.noBalls,
      byes: sc.byes,
      legByes: sc.legByes,
    },
    batsmen: (sc.batting || []).map((b) => ({
      id: b.playerId,
      name: b.playerName,
      runs: b.runs,
      balls: b.ballsFaced,
      fours: b.fours,
      sixes: b.sixes,
      out: b.out,
      dismissal: b.dismissalText,
    })),
    bowlers: (sc.bowling || []).map((bw) => {
      const [w, b] = String(bw.overs || '0.0')
        .split('.')
        .map((n) => parseInt(n, 10) || 0);
      return {
        id: bw.playerId,
        name: bw.playerName,
        balls: w * 6 + b,
        maidens: bw.maidens,
        runs: bw.runsConceded,
        wickets: bw.wicketsTaken,
      };
    }),
    fallOfWickets: (sc.fallOfWickets || []).map((f) => ({
      wicketNumber: f.wicketNumber,
      score: f.score,
      over: f.over,
      batsmanName: f.dismissedPlayerName,
    })),
  };
}

export default function LiveScoring() {
  const { id } = useParams();
  const { user, isAdmin, isScorer } = useAuth();

  const [matchInfo, setMatchInfo] = useState(null);
  const [team1Detail, setTeam1Detail] = useState(null);
  const [team2Detail, setTeam2Detail] = useState(null);
  const [liveScore, setLiveScore] = useState(null);
  const [scorecard, setScorecard] = useState(null);
  const [analysis, setAnalysis] = useState(null);
  const [wsStatus, setWsStatus] = useState('connecting');
  const [loading, setLoading] = useState(true);
  const [isRecording, setIsRecording] = useState(false);
  const [startingInnings, setStartingInnings] = useState(false);
  const [tossWinner, setTossWinner] = useState('');
  const [tossDecision, setTossDecision] = useState('BAT');
  const [battingTeamId, setBattingTeamId] = useState('');
  const [strikerId, setStrikerId] = useState('');
  const [nonStrikerId, setNonStrikerId] = useState('');
  const [bowlerId, setBowlerId] = useState('');
  const [alert, setAlert] = useState({ type: '', message: '' });

  const canScore = Boolean(
    isAdmin ||
      isScorer ||
      (user &&
        matchInfo &&
        (matchInfo.createdById === user.id ||
          matchInfo.team1CaptainId === user.id ||
          matchInfo.team2CaptainId === user.id))
  );

  const loadScorecardForInnings = async (inningsId) => {
    if (!inningsId) return;
    try {
      const [sc, an] = await Promise.all([
        fetchInningsScorecard(inningsId),
        fetchMatchAnalysis(id).catch(() => null),
      ]);
      setScorecard(mapScorecardDto(sc));
      if (an) setAnalysis(an);
    } catch {
      // Non-fatal
    }
  };

  useEffect(() => {
    let active = true;

    async function init() {
      setLoading(true);
      try {
        const [data, mInfo] = await Promise.all([
          fetchLiveScore(id),
          fetchMatchById(id).catch(() => null),
        ]);
        if (!active) return;
        setLiveScore(data);
        setMatchInfo(mInfo);
        if (mInfo) {
          setTossWinner(mInfo.tossWinner || '');
          setTossDecision(mInfo.tossDecision || 'BAT');
          setBattingTeamId(String(mInfo.team1Id || ''));
          const [t1, t2] = await Promise.all([
            mInfo.team1Id ? fetchTeamById(mInfo.team1Id).catch(() => null) : null,
            mInfo.team2Id ? fetchTeamById(mInfo.team2Id).catch(() => null) : null,
          ]);
          if (active) {
            setTeam1Detail(t1);
            setTeam2Detail(t2);
          }
        }
        if (data?.activeInningsId) {
          await loadScorecardForInnings(data.activeInningsId);
        }
      } catch (err) {
        if (active) {
          setAlert({
            type: 'error',
            message:
              err.normalizedMessage ||
              'Unable to load live score from backend. Ensure the Spring Boot server is running.',
          });
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    init();

    const unsubscribe = subscribeToLiveScore(
      id,
      (updatedLive) => {
        if (!active) return;
        setLiveScore(updatedLive);
        if (updatedLive?.activeInningsId) {
          loadScorecardForInnings(updatedLive.activeInningsId);
        }
      },
      (status) => {
        if (active) setWsStatus(status);
      }
    );

    return () => {
      active = false;
      unsubscribe();
    };
  }, [id]);

  const handleRecordDelivery = async (delivery) => {
    if (!liveScore?.activeInningsId || isRecording) return;

    const payload = {
      runsScored: delivery.type === 'runs' || delivery.type === 'noBall' ? delivery.runs || 0 : 0,
      extraType:
        delivery.type === 'wide'
          ? 'WIDE'
          : delivery.type === 'noBall'
            ? 'NO_BALL'
            : delivery.type === 'bye'
              ? 'BYE'
              : delivery.type === 'legBye'
                ? 'LEG_BYE'
                : 'NONE',
      extraRuns: delivery.extraRuns || 0,
      wicket: delivery.type === 'wicket',
      wicketType: delivery.wicketType || null,
      expectedSequenceNumber: (liveScore.lastSequenceNumber || 0) + 1,
    };

    setIsRecording(true);
    try {
      const updated = await recordDeliveryApi(liveScore.activeInningsId, payload);
      setLiveScore(updated);
      await loadScorecardForInnings(updated.activeInningsId);
      setAlert({ type: 'success', message: 'Delivery recorded.' });
    } catch (err) {
      setAlert({
        type: 'error',
        message: err.normalizedMessage || 'Failed to record delivery.',
      });
    } finally {
      setIsRecording(false);
    }
  };

  const handleUndo = async (messageOverride) => {
    if (!liveScore?.activeInningsId || isRecording) return;
    setIsRecording(true);
    try {
      const updated = await undoDeliveryApi(liveScore.activeInningsId);
      setLiveScore(updated);
      await loadScorecardForInnings(updated.activeInningsId);
      setAlert({ type: 'success', message: messageOverride || 'Last delivery undone.' });
    } catch (err) {
      setAlert({
        type: 'error',
        message: err.normalizedMessage || 'Failed to undo delivery.',
      });
    } finally {
      setIsRecording(false);
    }
  };

  const handleCorrectLast = async () => {
    if (!window.confirm('Undo the last delivery so you can record the corrected ball?')) return;
    await handleUndo('Last delivery removed — tap the corrected delivery below.');
  };

  const handleStartInnings = async (e) => {
    e.preventDefault();
    if (!matchInfo || !battingTeamId) return;
    const batId = Number(battingTeamId);
    const bowlId = batId === matchInfo.team1Id ? matchInfo.team2Id : matchInfo.team1Id;
    if (strikerId && nonStrikerId && strikerId === nonStrikerId) {
      setAlert({ type: 'error', message: 'Striker and Non-Striker cannot be the same player.' });
      return;
    }
    setStartingInnings(true);
    setAlert({ type: '', message: '' });
    try {
      if (tossWinner && tossWinner !== matchInfo.tossWinner) {
        const updatedMatch = await updateMatchApi(matchInfo.id, {
          matchTitle: matchInfo.matchTitle,
          team1Id: matchInfo.team1Id,
          team2Id: matchInfo.team2Id,
          tournamentId: matchInfo.tournamentId || null,
          matchDate: matchInfo.matchDate,
          matchTime: matchInfo.matchTime,
          venue: matchInfo.venue,
          format: matchInfo.format,
          overs: matchInfo.overs,
          status: matchInfo.status,
          tossWinner,
          tossDecision,
          resultSummary: matchInfo.resultSummary || null,
          winningTeamName: matchInfo.winningTeamName || null,
          description: matchInfo.description || null,
        });
        setMatchInfo(updatedMatch);
      }
      const started = await startInningsApi(id, {
        battingTeamId: batId,
        bowlingTeamId: bowlId,
        strikerId: strikerId ? Number(strikerId) : null,
        nonStrikerId: nonStrikerId ? Number(nonStrikerId) : null,
        bowlerId: bowlerId ? Number(bowlerId) : null,
      });
      setLiveScore(started);
      if (started?.activeInningsId) {
        await loadScorecardForInnings(started.activeInningsId);
      }
      setStrikerId('');
      setNonStrikerId('');
      setBowlerId('');
      setAlert({ type: 'success', message: 'Innings started. Ready to record deliveries.' });
    } catch (err) {
      setAlert({ type: 'error', message: err.normalizedMessage || 'Failed to start innings.' });
    } finally {
      setStartingInnings(false);
    }
  };

  const handleCompleteInnings = async () => {
    if (!liveScore?.activeInningsId) return;
    if (!window.confirm('Mark the current innings as completed?')) return;
    try {
      const updated = await completeInningsApi(liveScore.activeInningsId);
      setLiveScore(updated);
      setAlert({ type: 'success', message: 'Innings marked as completed.' });
    } catch (err) {
      setAlert({ type: 'error', message: err.normalizedMessage || 'Failed to complete innings.' });
    }
  };

  const handleCompleteMatch = async () => {
    if (!window.confirm('Complete this match and calculate the final result?')) return;
    try {
      const updated = await completeMatchApi(id);
      setLiveScore(updated);
      setAlert({
        type: 'success',
        message: `Match completed: ${updated.resultSummary || 'Result saved'}`,
      });
    } catch (err) {
      setAlert({ type: 'error', message: err.normalizedMessage || 'Failed to complete match.' });
    }
  };

  if (loading) {
    return (
      <section className="section">
        <div className="container">
          <LoadingSkeleton count={3} />
        </div>
      </section>
    );
  }

  if (!liveScore) {
    return (
      <section className="section">
        <div className="container">
          <div className="empty-state">
            <div className="empty-state__icon">
              <Trophy size={26} />
            </div>
            <h1 className="empty-state__title">Live Scoreboard Unavailable</h1>
            <p className="empty-state__desc">
              {alert.message || 'Could not load live scoreboard for this match.'}
            </p>
            <Link to="/matches" className="btn btn-primary">
              <ArrowLeft size={16} /> Back to Matches
            </Link>
          </div>
        </div>
      </section>
    );
  }

  const mapped = mapLiveScoreToScoreboard(liveScore);
  const inningsFinished =
    liveScore.matchStatus === 'COMPLETED' ||
    liveScore.inningsStatus === 'COMPLETED' ||
    !liveScore.activeInningsId;

  return (
    <section className="section">
      <div className="container">
        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            flexWrap: 'wrap',
            gap: '0.75rem',
            marginBottom: '1.25rem',
          }}
        >
          <Link to={`/matches/${id}`} className="btn btn-ghost">
            <ArrowLeft size={16} /> Back to Match Details
          </Link>

          <div style={{ display: 'flex', alignItems: 'center', gap: '0.65rem', flexWrap: 'wrap' }}>
            <span className="dash-badge dash-badge--neutral">
              <Radio size={13} /> WebSocket: {wsStatus}
            </span>

            {canScore && liveScore.inningsStatus === 'IN_PROGRESS' && (
              <button
                type="button"
                className="btn btn-secondary"
                onClick={handleCompleteInnings}
              >
                Complete Innings
              </button>
            )}

            {canScore && liveScore.matchStatus !== 'COMPLETED' && (
              <button
                type="button"
                className="btn btn-secondary"
                onClick={handleCompleteMatch}
              >
                <CheckCircle2 size={16} /> Complete Match
              </button>
            )}
          </div>
        </div>

        {alert.message && (
          <div
            className={`auth-alert ${
              alert.type === 'error' ? 'auth-alert--error' : 'auth-alert--success'
            }`}
            role="status"
          >
            {alert.type === 'error' ? (
              <AlertCircle size={18} className="auth-alert__icon" />
            ) : (
              <CheckCircle2 size={18} className="auth-alert__icon" />
            )}
            <span>{alert.message}</span>
          </div>
        )}

        <Scoreboard match={mapped.match} innings={mapped.innings} />

        {liveScore.matchStatus === 'COMPLETED' && (
          <div className="ch-alert ch-alert--success" role="status" style={{ marginBottom: '1.25rem' }}>
            <Trophy size={18} aria-hidden="true" />
            <div>
              <strong>Match Completed:</strong> {liveScore.resultSummary || 'Result recorded.'}
              {matchInfo?.playerOfTheMatchName ? ` • Player of the Match: ${matchInfo.playerOfTheMatchName}` : ''}
            </div>
          </div>
        )}

        {liveScore.inningsStatus === 'COMPLETED' && liveScore.matchStatus !== 'COMPLETED' && (
          <div className="ch-alert ch-alert--info" role="status" style={{ marginBottom: '1.25rem' }}>
            <strong>Innings Break:</strong> Innings {liveScore.inningsNumber || 1} is complete.
            {liveScore.targetRuns ? ` Target set: ${liveScore.targetRuns} runs.` : ''}
          </div>
        )}

        {canScore && liveScore.matchStatus !== 'COMPLETED' && liveScore.inningsStatus !== 'IN_PROGRESS' && matchInfo && (
          <section className="dash-panel" style={{ marginBottom: '1.25rem' }} aria-label="Start Innings">
            <div className="dash-panel__header">
              <h2 className="dash-panel__title">
                {liveScore.inningsNumber ? `Start Innings ${liveScore.inningsNumber + 1}` : 'Configure Toss & Start Innings 1'}
              </h2>
            </div>
            <form onSubmit={handleStartInnings} style={{ display: 'flex', flexDirection: 'column', gap: '0.85rem' }}>
              {!liveScore.inningsNumber && (
                <div className="teams-filter-grid" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))' }}>
                  <select
                    value={tossWinner}
                    onChange={(e) => setTossWinner(e.target.value)}
                    aria-label="Toss Winner"
                    className="teams-filter-select"
                  >
                    <option value="">Toss Winner (Optional)</option>
                    <option value={matchInfo.team1Name}>{matchInfo.team1Name}</option>
                    <option value={matchInfo.team2Name}>{matchInfo.team2Name}</option>
                  </select>
                  <select
                    value={tossDecision}
                    onChange={(e) => setTossDecision(e.target.value)}
                    aria-label="Toss Decision"
                    className="teams-filter-select"
                  >
                    <option value="BAT">Elected to Bat</option>
                    <option value="BOWL">Elected to Bowl</option>
                  </select>
                </div>
              )}

              {(() => {
                const batIsTeam1 = Number(battingTeamId) === matchInfo.team1Id;
                const batPlayers = (batIsTeam1 ? team1Detail?.players : team2Detail?.players) || [];
                const bowlPlayers = (batIsTeam1 ? team2Detail?.players : team1Detail?.players) || [];
                return (
                  <div className="teams-filter-grid" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))' }}>
                    <select
                      value={battingTeamId}
                      onChange={(e) => {
                        setBattingTeamId(e.target.value);
                        setStrikerId('');
                        setNonStrikerId('');
                        setBowlerId('');
                      }}
                      aria-label="Batting Team"
                      className="teams-filter-select"
                      required
                    >
                      <option value={matchInfo.team1Id}>Bat: {matchInfo.team1Name}</option>
                      <option value={matchInfo.team2Id}>Bat: {matchInfo.team2Name}</option>
                    </select>

                    <select
                      value={strikerId}
                      onChange={(e) => setStrikerId(e.target.value)}
                      aria-label="Opening Striker"
                      className="teams-filter-select"
                    >
                      <option value="">Opening Striker (Optional)</option>
                      {batPlayers.map((p) => (
                        <option key={p.id} value={p.id}>{p.fullName}</option>
                      ))}
                    </select>

                    <select
                      value={nonStrikerId}
                      onChange={(e) => setNonStrikerId(e.target.value)}
                      aria-label="Opening Non-Striker"
                      className="teams-filter-select"
                    >
                      <option value="">Opening Non-Striker (Optional)</option>
                      {batPlayers
                        .filter((p) => String(p.id) !== String(strikerId))
                        .map((p) => (
                          <option key={p.id} value={p.id}>{p.fullName}</option>
                        ))}
                    </select>

                    <select
                      value={bowlerId}
                      onChange={(e) => setBowlerId(e.target.value)}
                      aria-label="Opening Bowler"
                      className="teams-filter-select"
                    >
                      <option value="">Opening Bowler (Optional)</option>
                      {bowlPlayers.map((p) => (
                        <option key={p.id} value={p.id}>{p.fullName}</option>
                      ))}
                    </select>
                  </div>
                );
              })()}

              <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
                <button type="submit" className="btn btn-primary" disabled={startingInnings}>
                  {startingInnings ? 'Starting Innings...' : 'Start Innings'}
                </button>
              </div>
            </form>
          </section>
        )}

        <div className="scoring-grid">
          {canScore ? (
            <BallControls
              onRecordDelivery={handleRecordDelivery}
              onUndo={() => handleUndo()}
              onCorrectLast={handleCorrectLast}
              canUndo={(liveScore.lastSequenceNumber || 0) > 0}
              disabled={inningsFinished || isRecording}
              strikerName={liveScore.strikerName}
              nonStrikerName={liveScore.nonStrikerName}
            />
          ) : (
            <section className="dash-panel">
              <h2 className="dash-panel__title">Live Viewer Mode</h2>
              <p className="team-card__summary">
                You are watching live ball-by-ball updates in real time. Only authorized
                scorers or administrators can submit deliveries.
              </p>
            </section>
          )}

          <Commentary commentary={mapped.innings.commentary} />
        </div>

        <Scorecard innings={scorecard} />

        {analysis && (
          <div style={{ marginTop: '1.5rem' }}>
            <MatchAnalysisView analysis={analysis} />
          </div>
        )}
      </div>
    </section>
  );
}
