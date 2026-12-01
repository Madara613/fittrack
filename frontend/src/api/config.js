// Backend API base URL configuration
export const API_BASE_URL = (
  import.meta.env.VITE_API_URL || import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080'
).replace(/\/+$/, '')

// Request timeout for cold-start wakeups (90 seconds)
export const DEFAULT_TIMEOUT_MS = 90000

// Wake-up warning delay threshold (4 seconds)
export const WAKEUP_THRESHOLD_MS = 4000

/**
 * Returns an absolute URL pointing to the backend.
 * e.g. getApiUrl('/auth/login') -> 'http://localhost:8080/auth/login'
 */
export const getApiUrl = (endpoint) => {
  if (endpoint.startsWith('http://') || endpoint.startsWith('https://')) {
    return endpoint
  }
  const cleanPath = endpoint.startsWith('/') ? endpoint : `/${endpoint}`
  return `${API_BASE_URL}${cleanPath}`
}

/**
 * Fetch wrapper that automatically prepends API_BASE_URL and enforces a 90s timeout.
 */
export const apiFetch = async (endpoint, options = {}, timeoutMs = DEFAULT_TIMEOUT_MS) => {
  const url = getApiUrl(endpoint)
  const controller = new AbortController()
  const { signal: externalSignal, ...fetchOptions } = options

  if (externalSignal) {
    if (externalSignal.aborted) {
      controller.abort()
    } else {
      externalSignal.addEventListener('abort', () => controller.abort())
    }
  }

  const timeoutTimer = setTimeout(() => {
    controller.abort('timeout')
  }, timeoutMs)

  try {
    const response = await fetch(url, {
      ...fetchOptions,
      signal: controller.signal
    })
    return response
  } catch (err) {
    if (err.name === 'AbortError' || err === 'timeout' || controller.signal.aborted) {
      throw new Error('Request timed out. The server took too long to respond. Please try again.')
    }
    throw err
  } finally {
    clearTimeout(timeoutTimer)
  }
}

export const API_ENDPOINTS = {
  LOGIN: getApiUrl('/auth/login'),
  SIGNUP: getApiUrl('/auth/signup'),
  WORKOUTS: getApiUrl('/workouts'),
  WORKOUT_BY_ID: (id) => getApiUrl(`/workouts/${id}`),
  PROFILE: getApiUrl('/profile'),
  PROGRESS: getApiUrl('/progress')
}
