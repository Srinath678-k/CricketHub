export function downloadTextFile(filename, content, mimeType = 'text/plain;charset=utf-8') {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
}

function csvCell(value) {
  const str = value === null || value === undefined ? '' : String(value);
  return `"${str.replace(/"/g, '""')}"`;
}

export function exportScorecardCsv(match, matchScorecard) {
  const innings = matchScorecard?.innings || [];
  const lines = [
    ['Match', match?.matchTitle || `${match?.team1Name} vs ${match?.team2Name}`].map(csvCell).join(','),
    ['Format', match?.format || '', 'Date', match?.matchDate || '', 'Venue', match?.venue || ''].map(csvCell).join(','),
    ['Result', match?.resultSummary || match?.status || ''].map(csvCell).join(','),
    '',
  ];

  innings.forEach((rawInn, idx) => {
    const inn = rawInn?.scorecard || rawInn;
    lines.push(
      [`Innings ${idx + 1}: ${inn.battingTeamName}`, `${inn.totalRuns}/${inn.totalWickets}`, `Overs: ${inn.oversCompleted}`]
        .map(csvCell)
        .join(',')
    );
    lines.push(['Batter', 'Dismissal', 'Runs', 'Balls', '4s', '6s', 'SR'].map(csvCell).join(','));
    (inn.batting || []).forEach((b) => {
      const sr = b.ballsFaced > 0 ? ((b.runs / b.ballsFaced) * 100).toFixed(1) : '0.0';
      lines.push(
        [b.playerName, b.out ? b.dismissalText || 'Out' : 'Not Out', b.runs, b.ballsFaced, b.fours, b.sixes, sr]
          .map(csvCell)
          .join(',')
      );
    });
    lines.push(['Extras', `W:${inn.wides} NB:${inn.noBalls} B:${inn.byes} LB:${inn.legByes}`].map(csvCell).join(','));
    lines.push('');
    lines.push(['Bowler', 'Overs', 'Maidens', 'Runs', 'Wickets', 'Econ'].map(csvCell).join(','));
    (inn.bowling || []).forEach((bw) => {
      lines.push(
        [bw.playerName, bw.overs, bw.maidens, bw.runsConceded, bw.wicketsTaken, bw.economy ?? '']
          .map(csvCell)
          .join(',')
      );
    });
    lines.push('');
  });

  const safeTitle = (match?.matchTitle || `match-${match?.id || 'scorecard'}`)
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-');
  downloadTextFile(`${safeTitle}-scorecard.csv`, lines.join('\n'), 'text/csv;charset=utf-8');
}

export function exportMatchReport(match, matchScorecard, analysis) {
  const innings = matchScorecard?.innings || [];
  const lines = [
    '============================================================',
    `CRICKETHUB MATCH REPORT`,
    '============================================================',
    `Match:      ${match?.matchTitle || `${match?.team1Name} vs ${match?.team2Name}`}`,
    `Tournament: ${match?.tournamentName || 'Independent Fixture'}`,
    `Format:     ${match?.format || '—'} (${match?.overs || '—'} Overs)`,
    `Date/Time:  ${match?.matchDate || '—'} ${match?.matchTime || ''}`.trim(),
    `Venue:      ${match?.venue || '—'}`,
    `Status:     ${match?.status || '—'}`,
    `Toss:       ${match?.tossWinner ? `${match.tossWinner} elected to ${match.tossDecision || 'bat'}` : 'Pending'}`,
    `Result:     ${match?.resultSummary || 'In progress / Upcoming'}`,
    '',
  ];

  if (innings.length > 0) {
    lines.push('INNINGS SUMMARY');
    lines.push('------------------------------------------------------------');
    innings.forEach((rawInn, idx) => {
      const inn = rawInn?.scorecard || rawInn;
      lines.push(`Innings ${idx + 1}: ${inn.battingTeamName} - ${inn.totalRuns}/${inn.totalWickets} (${inn.oversCompleted} ov)`);
      const topBat = [...(inn.batting || [])].sort((a, b) => (b.runs || 0) - (a.runs || 0)).slice(0, 3);
      if (topBat.length > 0) {
        lines.push('  Top Batters: ' + topBat.map((b) => `${b.playerName} ${b.runs}(${b.ballsFaced})`).join(', '));
      }
      const topBowl = [...(inn.bowling || [])].sort((a, b) => (b.wicketsTaken || 0) - (a.wicketsTaken || 0)).slice(0, 3);
      if (topBowl.length > 0) {
        lines.push('  Top Bowlers: ' + topBowl.map((bw) => `${bw.playerName} ${bw.wicketsTaken}/${bw.runsConceded} (${bw.overs})`).join(', '));
      }
    });
    lines.push('');
  }

  if (analysis?.summary) {
    lines.push('MATCH ANALYSIS');
    lines.push('------------------------------------------------------------');
    lines.push(analysis.summary);
    lines.push('');
  }

  const safeTitle = (match?.matchTitle || `match-${match?.id || 'report'}`)
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-');
  downloadTextFile(`${safeTitle}-report.txt`, lines.join('\n'));
}

export function exportPlayerReport(player, careerStats, matchHistory = []) {
  const bat = careerStats?.batting || {};
  const bowl = careerStats?.bowling || {};
  const lines = [
    '============================================================',
    'CRICKETHUB PLAYER PERFORMANCE REPORT',
    '============================================================',
    `Player:       ${player?.fullName || '—'}`,
    `Role:         ${player?.playingRole || '—'}`,
    `Team:         ${player?.currentTeamName || 'Free Agent'}`,
    `Nationality:  ${player?.nationality || '—'}`,
    `Availability: ${player?.availability || 'AVAILABLE'}`,
    '',
    'BATTING STATISTICS',
    '------------------------------------------------------------',
    `Matches: ${bat.matchesPlayed ?? 0} | Innings: ${bat.inningsPlayed ?? 0} | Runs: ${bat.totalRuns ?? 0}`,
    `Average: ${bat.battingAverage ?? 0} | Strike Rate: ${bat.strikeRate ?? 0} | HS: ${bat.highestScore ?? '0'}`,
    `100s: ${bat.centuries ?? 0} | 50s: ${bat.halfCenturies ?? 0} | 4s: ${bat.fours ?? 0} | 6s: ${bat.sixes ?? 0}`,
    '',
    'BOWLING STATISTICS',
    '------------------------------------------------------------',
    `Overs: ${bowl.oversBowled ?? '0.0'} | Wickets: ${bowl.wickets ?? 0} | Economy: ${bowl.economyRate ?? 0}`,
    `Average: ${bowl.bowlingAverage ?? 0} | Strike Rate: ${bowl.bowlingStrikeRate ?? 0} | Best: ${bowl.bestBowlingFigures || '—'}`,
    `Maidens: ${bowl.maidens ?? 0} | 5W Hauls: ${bowl.fiveWicketHauls ?? 0}`,
    '',
  ];

  if (matchHistory.length > 0) {
    lines.push('RECENT MATCH HISTORY');
    lines.push('------------------------------------------------------------');
    matchHistory.slice(0, 10).forEach((m) => {
      lines.push(
        `${m.matchDate || '—'} | ${m.matchTitle} (${m.format}) | Bat: ${m.runsScored}(${m.ballsFaced})${m.out ? '' : '*'} | Bowl: ${m.wicketsTaken}/${m.runsConceded}`
      );
    });
  }

  const safeName = (player?.fullName || `player-${player?.id || 'report'}`)
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, '-');
  downloadTextFile(`${safeName}-performance-report.txt`, lines.join('\n'));
}
