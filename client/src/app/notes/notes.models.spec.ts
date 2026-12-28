import { isOverdue, todayIso } from './notes.models';

describe('notes.models', () => {
  const today = '2026-12-28';

  it('todayIso() should format a date as AAAA-MM-JJ in local time', () => {
    expect(todayIso(new Date(2026, 0, 5))).toBe('2026-01-05'); // janvier = mois 0
  });

  it('isOverdue() should be true for an unfinished note with a past date', () => {
    expect(isOverdue({ date: '2026-12-27', status: 'active' }, today)).toBe(true);
    expect(isOverdue({ date: '2026-11-01', status: 'draft' }, today)).toBe(true);
  });

  it('isOverdue() should be false for today, the future or no date', () => {
    expect(isOverdue({ date: today, status: 'active' }, today)).toBe(false);
    expect(isOverdue({ date: '2027-01-01', status: 'active' }, today)).toBe(false);
    expect(isOverdue({ date: null, status: 'active' }, today)).toBe(false);
  });

  it('isOverdue() should be false for a completed or archived note', () => {
    expect(isOverdue({ date: '2026-12-01', status: 'completed' }, today)).toBe(false);
    expect(isOverdue({ date: '2026-12-01', status: 'archived' }, today)).toBe(false);
  });
});
