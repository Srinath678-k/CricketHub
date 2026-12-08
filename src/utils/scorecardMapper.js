export function mapScorecardDto(sc) {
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
