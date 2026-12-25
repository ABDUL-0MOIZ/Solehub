const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || ''

export function normalizeToken(value) {
  return String(value || '')
    .replace(/^Bearer\\s+/i, '')
    .replace(/^JWT Token:\\s*/i, '')
    .replace(/^['\"]|['\"]$/g, '')
    .trim()
}

async function readResponse(response) {
  const body = await response.text()
  if (!body) return null
  try { return JSON.parse(body) } catch { return body }
}

export async function apiRequest(path, { token, ...options } = {}) {
  const headers = new Headers(options.headers || {})
  const cleanToken = normalizeToken(token)
  if (cleanToken) headers.set('Authorization', `Bearer ${cleanToken}`)
  if (options.body && !(options.body instanceof FormData) && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }

  let response
  try {
    response = await fetch(`${API_BASE_URL}${path}`, { ...options, headers })
  } catch {
    throw new Error('Unable to reach SoleHub services. Check your connection and try again.')
  }

  const data = await readResponse(response)
  if (!response.ok) {
    const serverMessage = typeof data === 'string' ? data : data?.detail || data?.message || data?.error
    const message = response.status === 401
      ? 'Your session is missing, expired, or invalid. Please sign in again.'
      : response.status === 403
        ? 'Your account does not have permission to perform this action.'
        : serverMessage || `Request failed (${response.status}).`
    const error = new Error(String(message).replace(/^JWT Token:\\s*/i, ''))
    error.status = response.status
    throw error
  }
  return data
}
