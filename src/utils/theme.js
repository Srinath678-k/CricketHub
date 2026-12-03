const THEME_KEY = 'crickethub_ui_theme';

export function getStoredTheme() {
  try {
    return localStorage.getItem(THEME_KEY) || 'dark';
  } catch {
    return 'dark';
  }
}

export function applyTheme(theme) {
  const normalized = theme === 'light' ? 'light' : 'dark';
  try {
    localStorage.setItem(THEME_KEY, normalized);
  } catch {
    // Ignore storage errors
  }
  if (typeof document !== 'undefined') {
    document.documentElement.setAttribute('data-theme', normalized);
  }
}
