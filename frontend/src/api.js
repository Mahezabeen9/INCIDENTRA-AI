export async function authFetch(input, options = {}) {
  const token = sessionStorage.getItem('incidentra_token')
  const headers = new Headers(options.headers || {})

  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }

  if (!headers.has('Accept')) {
    headers.set('Accept', 'application/json')
  }

  return fetch(input, {
    ...options,
    headers,
  })
}
