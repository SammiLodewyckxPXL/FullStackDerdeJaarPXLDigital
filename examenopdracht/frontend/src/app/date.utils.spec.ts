import { addDays, currentWeekStart, formatLongDate, toDateInput } from './date.utils';

describe('date utils', () => {
  it('returns the Monday of the current week', () => {
    expect(currentWeekStart(new Date(2026, 10, 29))).toBe('2026-11-23');
    expect(currentWeekStart(new Date(2026, 10, 30))).toBe('2026-11-30');
  });

  it('adds days across month and year boundaries', () => {
    expect(addDays('2026-12-30', 2)).toBe('2027-01-01');
    expect(addDays('2026-12-01', -1)).toBe('2026-11-30');
  });

  it('formats dates for date inputs and long labels', () => {
    expect(toDateInput(new Date(2026, 0, 5))).toBe('2026-01-05');
    expect(formatLongDate('2026-12-01')).toContain('2026');
  });
});
