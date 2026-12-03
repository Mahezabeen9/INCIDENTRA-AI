const INDIA_TIMEZONE = 'Asia/Kolkata'

export function parseBackendDate(value) {
  if (!value) return null

  if (value instanceof Date) {
    return Number.isNaN(value.getTime()) ? null : value
  }

  let timestamp = String(value).trim()

  if (!timestamp) return null

  // Backend LocalDateTime values represent UTC.
  // Append Z only when no timezone is already specified.
  const hasTimezone = /(?:Z|[+-]\d{2}:\d{2})$/i.test(timestamp)

  if (!hasTimezone) {
    timestamp += 'Z'
  }

  const date = new Date(timestamp)

  return Number.isNaN(date.getTime()) ? null : date
}

export function formatDateTime(value) {
  const date = parseBackendDate(value)

  if (!date) return value ? String(value) : '—'

  return date.toLocaleString('en-IN', {
    timeZone: INDIA_TIMEZONE,
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: true,
  })
}

export function formatTimeAgo(value) {
  const date = parseBackendDate(value)

  if (!date) return '—'

  const difference = Math.max(0, Date.now() - date.getTime())
  const minutes = Math.floor(difference / 60000)

  if (minutes < 1) return 'Just now'
  if (minutes < 60) return `${minutes} min ago`

  const hours = Math.floor(minutes / 60)

  if (hours < 24) return `${hours} hr ago`

  return `${Math.floor(hours / 24)} days ago`
}
