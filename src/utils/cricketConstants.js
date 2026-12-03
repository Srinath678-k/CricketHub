export const CRICKET_FORMATS = ['T20', 'ODI', 'Test', 'Turf 10', 'Box Cricket'];
export const TEAM_FORMATS = ['T20', 'ODI', 'Test', 'Turf 10', 'Box Cricket'];
export const MATCH_FORMATS = ['T10', 'T20', 'ODI', 'Test', 'Turf 10'];
export const TOURNAMENT_FORMATS = ['T20', 'ODI', 'Test', 'Turf 10'];
export const TOURNAMENT_TYPES = ['League', 'Knockout', 'Group stage', 'Group stage followed by knockout'];
export const PLAYER_ROLES = ['Batter', 'Bowler', 'All-rounder', 'Wicketkeeper'];
export const BATTING_STYLES = ['Right-hand', 'Left-hand'];
export const FIXTURE_STAGES = ['LEAGUE', 'GROUP_A', 'GROUP_B', 'QUARTER_FINAL', 'SEMI_FINAL', 'FINAL'];

export function getInitials(name) {
  const parts = String(name || '')
    .trim()
    .split(/\s+/)
    .filter(Boolean);
  if (parts.length === 0) return 'CH';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

export function formatOvers(legalBalls) {
  const balls = Number(legalBalls) || 0;
  return `${Math.floor(balls / 6)}.${balls % 6}`;
}

export function calculateRunRate(runs, legalBalls) {
  const balls = Number(legalBalls) || 0;
  if (balls <= 0) return '0.00';
  return ((Number(runs || 0) * 6) / balls).toFixed(2);
}

export function calculateRequiredRunRate(targetRuns, currentRuns, oversLimit, legalBalls) {
  const remainingRuns = Number(targetRuns || 0) - Number(currentRuns || 0);
  const remainingBalls = Number(oversLimit || 0) * 6 - Number(legalBalls || 0);
  if (remainingRuns <= 0 || remainingBalls <= 0) return '0.00';
  return ((remainingRuns * 6) / remainingBalls).toFixed(2);
}

export function calculateStrikeRate(runs, balls) {
  const b = Number(balls) || 0;
  if (b <= 0) return '0.00';
  return ((Number(runs || 0) * 100) / b).toFixed(2);
}

export function calculateEconomy(runsConceded, legalBalls) {
  const balls = Number(legalBalls) || 0;
  if (balls <= 0) return '0.00';
  return ((Number(runsConceded || 0) * 6) / balls).toFixed(2);
}

export function getTotalExtras(extras) {
  if (!extras) return 0;
  if (typeof extras === 'number') return extras;
  return (
    Number(extras.wides || 0) +
    Number(extras.noBalls || 0) +
    Number(extras.byes || 0) +
    Number(extras.legByes || 0)
  );
}
