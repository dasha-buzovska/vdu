import type { Competition } from '../api/competitionsApi'

export type CompetitionTiming = 'upcoming' | 'active' | 'finished'

export function getCompetitionTiming(competition: Competition): CompetitionTiming {
  const today = new Date()
  const todayString = [
    today.getFullYear(),
    String(today.getMonth() + 1).padStart(2, '0'),
    String(today.getDate()).padStart(2, '0'),
  ].join('-')

  if (todayString < competition.startDate) return 'upcoming'
  if (todayString > competition.endDate) return 'finished'
  return 'active'
}

export function getCompetitionTimingLabel(timing: CompetitionTiming): string {
  switch (timing) {
    case 'upcoming':
      return 'Майбутнє'
    case 'active':
      return 'Триває'
    case 'finished':
      return 'Завершене'
  }
}

export function formatCompetitionDate(date: string): string {
  const [year, month, day] = date.split('-').map(Number)
  return new Intl.DateTimeFormat('uk-UA', { dateStyle: 'long', timeZone: 'UTC' }).format(
    new Date(Date.UTC(year, month - 1, day)),
  )
}
