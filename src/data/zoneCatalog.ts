/**
 * Curated quick-pick zones matching Android ZoneCatalog.kt
 */
export const FAVORITE_ZONES: string[] = [
  'Europe/Stockholm',
  'Asia/Qatar',
  'Asia/Singapore',
  'Australia/Brisbane',
  'Asia/Bangkok',
  'Asia/Tokyo',
  'Asia/Seoul',
  'Asia/Shanghai',
  'Asia/Hong_Kong',
  'Asia/Dubai',
  'Asia/Kolkata',
  'Asia/Jakarta',
  'Asia/Manila',
  'Australia/Sydney',
  'Pacific/Auckland',
  'Pacific/Honolulu',
  'Europe/London',
  'Europe/Paris',
  'Europe/Berlin',
  'Europe/Moscow',
  'America/New_York',
  'America/Chicago',
  'America/Denver',
  'America/Los_Angeles',
  'America/Sao_Paulo',
  'Africa/Johannesburg',
  'Africa/Cairo',
  'UTC',
]

// Fallback comprehensive IANA list in case Intl.supportedValuesOf is not supported
const FALLBACK_ZONES = [
  'Africa/Abidjan', 'Africa/Accra', 'Africa/Addis_Ababa', 'Africa/Algiers', 'Africa/Cairo',
  'Africa/Casablanca', 'Africa/Johannesburg', 'Africa/Lagos', 'Africa/Nairobi',
  'America/Anchorage', 'America/Bogota', 'America/Buenos_Aires', 'America/Caracas',
  'America/Chicago', 'America/Denver', 'America/Halifax', 'America/Havana',
  'America/Lima', 'America/Los_Angeles', 'America/Mexico_City', 'America/New_York',
  'America/Phoenix', 'America/Santiago', 'America/Sao_Paulo', 'America/Toronto', 'America/Vancouver',
  'Asia/Almaty', 'Asia/Amman', 'Asia/Baghdad', 'Asia/Baku', 'Asia/Bangkok', 'Asia/Beirut',
  'Asia/Colombo', 'Asia/Dhaka', 'Asia/Dubai', 'Asia/Hong_Kong', 'Asia/Istanbul', 'Asia/Jakarta',
  'Asia/Jerusalem', 'Asia/Karachi', 'Asia/Kathmandu', 'Asia/Kolkata', 'Asia/Kuala_Lumpur',
  'Asia/Kuwait', 'Asia/Manila', 'Asia/Muscat', 'Asia/Qatar', 'Asia/Riyadh', 'Asia/Seoul',
  'Asia/Shanghai', 'Asia/Singapore', 'Asia/Taipei', 'Asia/Tashkent', 'Asia/Tehran', 'Asia/Tokyo',
  'Atlantic/Reykjavik',
  'Australia/Adelaide', 'Australia/Brisbane', 'Australia/Darwin', 'Australia/Melbourne',
  'Australia/Perth', 'Australia/Sydney',
  'Europe/Amsterdam', 'Europe/Athens', 'Europe/Belgrade', 'Europe/Berlin', 'Europe/Brussels',
  'Europe/Bucharest', 'Europe/Budapest', 'Europe/Copenhagen', 'Europe/Dublin', 'Europe/Helsinki',
  'Europe/Kyiv', 'Europe/Lisbon', 'Europe/London', 'Europe/Madrid', 'Europe/Moscow', 'Europe/Oslo',
  'Europe/Paris', 'Europe/Prague', 'Europe/Rome', 'Europe/Stockholm', 'Europe/Vienna', 'Europe/Warsaw',
  'Europe/Zurich',
  'Pacific/Auckland', 'Pacific/Fiji', 'Pacific/Guam', 'Pacific/Honolulu', 'Pacific/Noumea',
  'Pacific/Pago_Pago', 'Pacific/Port_Moresby', 'Pacific/Tahiti',
  'UTC',
]

/**
 * Get all available time zones sorted with favorites at the top
 */
export function getAllSortedZones(): string[] {
  let all: string[] = []
  try {
    if (typeof Intl !== 'undefined' && typeof Intl.supportedValuesOf === 'function') {
      all = Intl.supportedValuesOf('timeZone')
    }
  } catch {
    all = []
  }

  if (!all.length) {
    all = Array.from(new Set([...FAVORITE_ZONES, ...FALLBACK_ZONES]))
  }

  const favSet = new Set(FAVORITE_ZONES)
  const rest = all.filter(z => !favSet.has(z)).sort((a, b) => a.localeCompare(b))
  return [...FAVORITE_ZONES.filter(z => all.includes(z)), ...rest]
}

/**
 * Short label like "Bangkok", "New York", "Stockholm" from "Asia/Bangkok"
 */
export function getShortLabel(zoneId: string): string {
  if (zoneId === 'UTC') return 'UTC'
  const tail = zoneId.substring(zoneId.lastIndexOf('/') + 1)
  return tail.replace(/_/g, ' ')
}

/**
 * Validates whether a timezone identifier is valid in Intl
 */
export function isValidZone(zoneId: string): boolean {
  try {
    Intl.DateTimeFormat(undefined, { timeZone: zoneId })
    return true
  } catch {
    return false
  }
}

/**
 * Returns formatted offset like "UTC+07:00", "UTC-05:00", "UTC"
 */
export function getOffsetLabel(zoneId: string, date: Date = new Date()): string {
  try {
    const formatter = new Intl.DateTimeFormat('en-US', {
      timeZone: zoneId,
      timeZoneName: 'longOffset',
    })
    const parts = formatter.formatToParts(date)
    const tzPart = parts.find(p => p.type === 'timeZoneName')
    if (tzPart && tzPart.value) {
      if (tzPart.value === 'GMT' || tzPart.value === 'UTC') return 'UTC+00:00'
      return tzPart.value.replace('GMT', 'UTC')
    }
  } catch {
    // fallback offset calculation
  }
  return 'UTC'
}

/**
 * Format time in 24-hour ("HH:mm") or 12-hour ("hh:mm a")
 */
export function formatTime(date: Date, zoneId: string | null, use24Hour = true): string {
  if (use24Hour) {
    return formatTime24(date, zoneId)
  }
  const options: Intl.DateTimeFormatOptions = {
    hour: 'numeric',
    minute: '2-digit',
    hour12: true,
  }
  if (zoneId) {
    options.timeZone = zoneId
  }
  try {
    return new Intl.DateTimeFormat('en-US', options).format(date)
  } catch {
    return date.toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit', hour12: true })
  }
}

/**
 * Format 24-hour time "HH:mm"
 */
export function formatTime24(date: Date, zoneId: string | null): string {
  const options: Intl.DateTimeFormatOptions = {
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  }
  if (zoneId) {
    options.timeZone = zoneId
  }
  try {
    const formatted = new Intl.DateTimeFormat('en-GB', options).format(date)
    // Handle 24:00 edge case from en-GB if any, convert to 00:00
    if (formatted.startsWith('24:')) {
      return '00:' + formatted.slice(3)
    }
    return formatted
  } catch {
    const h = String(date.getHours()).padStart(2, '0')
    const m = String(date.getMinutes()).padStart(2, '0')
    return `${h}:${m}`
  }
}

/**
 * Format full uppercase weekday e.g. "SATURDAY", "MONDAY"
 */
export function formatWeekday(date: Date, zoneId: string | null): string {
  const options: Intl.DateTimeFormatOptions = {
    weekday: 'long',
  }
  if (zoneId) {
    options.timeZone = zoneId
  }
  try {
    return new Intl.DateTimeFormat('en-US', options).format(date).toUpperCase()
  } catch {
    return date.toLocaleDateString('en-US', { weekday: 'long' }).toUpperCase()
  }
}

/**
 * Detect user's local timezone
 */
export function getLocalZoneId(): string {
  try {
    return Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC'
  } catch {
    return 'UTC'
  }
}

/**
 * Calculates day difference relative to another timezone or base date
 * e.g. "+1d" or "-1d" or "" if same day
 */
export function getDayDifference(date: Date, targetZone: string, baseZone?: string | null): string {
  try {
    const baseOpt: Intl.DateTimeFormatOptions = {
      day: 'numeric',
      month: 'numeric',
      year: 'numeric',
    }
    if (baseZone) {
      baseOpt.timeZone = baseZone
    }

    const targetOpt: Intl.DateTimeFormatOptions = {
      day: 'numeric',
      month: 'numeric',
      year: 'numeric',
      timeZone: targetZone,
    }

    const baseFormatter = new Intl.DateTimeFormat('en-CA', baseOpt) // YYYY-MM-DD
    const targetFormatter = new Intl.DateTimeFormat('en-CA', targetOpt)

    const baseStr = baseFormatter.format(date)
    const targetStr = targetFormatter.format(date)

    if (baseStr === targetStr) return ''

    const baseTime = new Date(baseStr).getTime()
    const targetTime = new Date(targetStr).getTime()
    const diffDays = Math.round((targetTime - baseTime) / (1000 * 60 * 60 * 24))

    if (diffDays > 0) return `+${diffDays}d`
    if (diffDays < 0) return `${diffDays}d`
    return ''
  } catch {
    return ''
  }
}

/**
 * Format Day and Date string according to style (e.g. "SATURDAY · 12 NOV")
 */
export function formatDayDate(
  date: Date,
  zoneId: string | null,
  format: 'weekdayDate' | 'dayDateYear' | 'short' | 'weekdayOnly' = 'weekdayDate'
): string {
  const timeZone = zoneId || undefined

  if (format === 'weekdayOnly') {
    return formatWeekday(date, zoneId)
  }

  try {
    const weekday = new Intl.DateTimeFormat('en-US', {
      timeZone,
      weekday: format === 'short' ? 'short' : 'long',
    }).format(date).toUpperCase()

    const day = new Intl.DateTimeFormat('en-US', {
      timeZone,
      day: 'numeric',
    }).format(date)

    const month = new Intl.DateTimeFormat('en-US', {
      timeZone,
      month: 'short',
    }).format(date).toUpperCase()

    if (format === 'dayDateYear') {
      const year = new Intl.DateTimeFormat('en-US', {
        timeZone,
        year: 'numeric',
      }).format(date)
      return `${weekday} · ${day} ${month} ${year}`
    }

    return `${weekday} · ${day} ${month}`
  } catch {
    return formatWeekday(date, zoneId)
  }
}

