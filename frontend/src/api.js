function getTokenPayload() {
  try {
    const token = sessionStorage.getItem('incidentra_token')
    if (!token) return null

    const part = token.split('.')[1]
    if (!part) return null

    const normalized = part.replace(/-/g, '+').replace(/_/g, '/')
    return JSON.parse(atob(normalized))
  } catch {
    return null
  }
}

export function isAdminUser() {
  const payload = getTokenPayload()
  const roles = payload?.roles || payload?.authorities || []
  const values = Array.isArray(roles) ? roles : [roles]

  return values.some(role =>
    ['ADMIN', 'ROLE_ADMIN'].includes(String(role).toUpperCase())
  )
}

export function resolveApiUrl(input) {
  const token = sessionStorage.getItem('incidentra_token')
  if (!token || isAdminUser()) return input

  const url = new URL(input, window.location.origin)
  const path = url.pathname

  if (path === '/api/logs/count') {
    url.pathname = '/api/workspace/logs/count'
  } else if (path === '/api/incidents/count') {
    url.pathname = '/api/workspace/incidents/count'
  } else if (path === '/api/logs') {
    url.pathname = '/api/workspace/logs'
  } else if (path === '/api/incidents') {
    url.pathname = '/api/workspace/incidents'
  } else if (/^\/api\/incidents\/\d+\/status$/.test(path)) {
    url.pathname = path.replace('/api/incidents/', '/api/workspace/incidents/')
  } else if (/^\/api\/incidents\/\d+\/investigate$/.test(path)) {
    url.pathname = path.replace('/api/incidents/', '/api/workspace/incidents/')
  } else if (/^\/api\/incidents\/\d+$/.test(path)) {
    url.pathname = path.replace('/api/incidents/', '/api/workspace/incidents/')
  } else if (/^\/api\/ai\/investigate\/\d+$/.test(path)) {
    const id = path.split('/').pop()
    url.pathname = `/api/workspace/incidents/${id}/investigate`
  }

  return url.origin === window.location.origin
    ? `${url.pathname}${url.search}${url.hash}`
    : url.toString()
}

export async function authFetch(input, options = {}) {
  const token = sessionStorage.getItem('incidentra_token')
  const headers = new Headers(options.headers || {})

  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }

  if (!headers.has('Accept')) {
    headers.set('Accept', 'application/json')
  }

  return fetch(resolveApiUrl(input), {
    ...options,
    headers,
  })
}
