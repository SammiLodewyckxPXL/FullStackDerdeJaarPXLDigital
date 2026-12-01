export function currentWeekStart(today = new Date()): string {
  const date = new Date(today.getFullYear(), today.getMonth(), today.getDate());
  const weekday = date.getDay() === 0 ? 7 : date.getDay();
  date.setDate(date.getDate() - weekday + 1);
  return toDateInput(date);
}

export function addDays(dateInput: string, days: number): string {
  const [year, month, day] = dateInput.split('-').map(Number);
  const date = new Date(year, month - 1, day + days);
  return toDateInput(date);
}

export function toDateInput(date: Date): string {
  const year = date.getFullYear();
  const month = `${date.getMonth() + 1}`.padStart(2, '0');
  const day = `${date.getDate()}`.padStart(2, '0');
  return `${year}-${month}-${day}`;
}

export function formatLongDate(dateInput: string): string {
  const [year, month, day] = dateInput.split('-').map(Number);
  return new Intl.DateTimeFormat('nl-BE', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  }).format(new Date(year, month - 1, day));
}

export function formatDateTime(value: string): string {
  return new Intl.DateTimeFormat('nl-BE', {
    day: 'numeric',
    month: 'short',
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(value));
}
