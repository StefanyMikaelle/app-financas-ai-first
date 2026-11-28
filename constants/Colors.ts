export const palette = {
  primary: '#4f46e5',
  primarySoft: '#eef2ff',
  income: '#16a34a',
  incomeSoft: '#dcfce7',
  expense: '#dc2626',
  expenseSoft: '#fee2e2',
  text: '#0f172a',
  muted: '#64748b',
  border: '#e2e8f0',
  background: '#f8fafc',
  card: '#ffffff',
  warning: '#d97706',
  warningSoft: '#fef3c7',
};

const theme = {
  text: palette.text,
  background: palette.background,
  tint: palette.primary,
  tabIconDefault: '#94a3b8',
  tabIconSelected: palette.primary,
};

export default { light: theme, dark: theme };
