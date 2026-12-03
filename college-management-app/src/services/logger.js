const LOG_API = '/api/logs'
const ANALYZE_API = '/api/ai/analyze'

export async function sendLog(level, message) {
  try {
    const endpoint =
      level === 'ERROR' || level === 'CRITICAL' || level === 'WARNING'
        ? ANALYZE_API
        : LOG_API

    const response = await fetch(endpoint, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        application: 'CVR-CampusConnect',
        level,
        message,
      }),
    })

    if (!response.ok) {
      throw new Error(`Logging API failed: ${response.status}`)
    }

    const result = await response.json()
    console.log('[CampusConnect → INCIDENTRA]', result)
    return result
  } catch (error) {
    console.error('[INCIDENTRA Integration Error]', error)
    return null
  }
}