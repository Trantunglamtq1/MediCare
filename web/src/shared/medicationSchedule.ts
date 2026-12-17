import type { MedicationReminderPlan } from './api/patient'

function zonedParts(epochSec: number, timeZone: string) {
  const fmt = new Intl.DateTimeFormat('en-CA', {
    timeZone,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hourCycle: 'h23',
  })
  const map = new Map(fmt.formatToParts(new Date(epochSec * 1000)).map((p) => [p.type, p.value]))
  return {
    year: Number(map.get('year')),
    month: Number(map.get('month')),
    day: Number(map.get('day')),
    hour: Number(map.get('hour')),
    minute: Number(map.get('minute')),
    second: Number(map.get('second')),
  }
}

function zonedDateTimeToEpochSec(year: number, month: number, day: number, hour: number, minute: number, timeZone: string): number {
  const guessSec = Math.floor(Date.UTC(year, month - 1, day, hour, minute, 0) / 1000)
  const p1 = zonedParts(guessSec, timeZone)
  const asUtc1 = Math.floor(Date.UTC(p1.year, p1.month - 1, p1.day, p1.hour, p1.minute, p1.second) / 1000)
  const adjusted1 = guessSec - (asUtc1 - guessSec)
  const p2 = zonedParts(adjusted1, timeZone)
  const asUtc2 = Math.floor(Date.UTC(p2.year, p2.month - 1, p2.day, p2.hour, p2.minute, p2.second) / 1000)
  return adjusted1 - (asUtc2 - guessSec)
}

function parseIsoDate(iso?: string | null): { year: number; month: number; day: number } | null {
  if (!iso || !/^\d{4}-\d{2}-\d{2}$/.test(iso)) return null
  const [y, m, d] = iso.split('-').map(Number)
  return { year: y, month: m, day: d }
}

function compareDate(a: { year: number; month: number; day: number }, b: { year: number; month: number; day: number }): number {
  if (a.year !== b.year) return a.year - b.year
  if (a.month !== b.month) return a.month - b.month
  return a.day - b.day
}

function subtractDays(date: { year: number; month: number; day: number }, days: number) {
  const d = new Date(Date.UTC(date.year, date.month - 1, date.day - days))
  return { year: d.getUTCFullYear(), month: d.getUTCMonth() + 1, day: d.getUTCDate() }
}

function weekdayBit(date: { year: number; month: number; day: number }): number {
  // JS getUTCDay(): Sun=0, Mon=1..Sat=6 -> backend bitmask Mon=1 (1<<0) .. Sun=64 (1<<6)
  const jsDay = new Date(Date.UTC(date.year, date.month - 1, date.day)).getUTCDay()
  const isoDay = jsDay === 0 ? 7 : jsDay
  return 1 << (isoDay - 1)
}

function safeTimeZone(tz?: string | null): string {
  const candidate = (tz ?? '').trim() || 'Asia/Ho_Chi_Minh'
  try {
    new Intl.DateTimeFormat('en-US', { timeZone: candidate }).format(new Date())
    return candidate
  } catch {
    return 'Asia/Ho_Chi_Minh'
  }
}

/**
 * Computes the latest valid scheduled dose epoch (seconds) <= nowEpochSec that matches
 * the plan's startsOn..endsOn bounds, timezone, weekdaysMask, and HH:mm schedule times.
 */
export function latestDueScheduledEpoch(plan: MedicationReminderPlan, nowEpochSec = Math.floor(Date.now() / 1000)): number | null {
  if (!plan.times.length || nowEpochSec <= 0) return null
  const startsOn = parseIsoDate(plan.startsOn)
  if (!startsOn) return null
  const endsOn = parseIsoDate(plan.endsOn)
  if (endsOn && compareDate(endsOn, startsOn) < 0) return null

  const tz = safeTimeZone(plan.timezone)
  const nowParts = zonedParts(nowEpochSec, tz)
  const today = { year: nowParts.year, month: nowParts.month, day: nowParts.day }
  if (compareDate(today, startsOn) < 0) return null

  const latestDate = endsOn && compareDate(endsOn, today) < 0 ? endsOn : today
  const earliestCandidate = subtractDays(latestDate, 14)
  const earliestDate = compareDate(startsOn, earliestCandidate) > 0 ? startsOn : earliestCandidate

  let cursor = latestDate
  while (compareDate(cursor, earliestDate) >= 0) {
    const bit = weekdayBit(cursor)
    let bestEpoch: number | null = null
    for (const slot of plan.times) {
      if ((slot.weekdaysMask & bit) === 0) continue
      const match = /^([01]\d|2[0-3]):([0-5]\d)$/.exec(slot.localTime.trim())
      if (!match) continue
      const epoch = zonedDateTimeToEpochSec(cursor.year, cursor.month, cursor.day, Number(match[1]), Number(match[2]), tz)
      if (epoch <= nowEpochSec && (bestEpoch === null || epoch > bestEpoch)) {
        bestEpoch = epoch
      }
    }
    if (bestEpoch !== null) return bestEpoch
    cursor = subtractDays(cursor, 1)
  }
  return null
}
