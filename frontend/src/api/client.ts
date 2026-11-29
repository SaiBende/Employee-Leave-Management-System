const BASE_URL = '/api'

export interface ApiErrorPayload {
  success?: boolean
  message?: string
  code?: string
  data?: unknown
}

export class ApiError extends Error {
  status: number
  payload: ApiErrorPayload | null

  constructor(message: string, status: number, payload: ApiErrorPayload | null) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.payload = payload
  }
}

let csrfToken: string | null = null
let csrfPromise: Promise<string> | null = null

function isStateChanging(method: string) {
  return method !== 'GET' && method !== 'HEAD' && method !== 'OPTIONS'
}

async function fetchCsrfToken(force = false): Promise<string> {
  if (!force && csrfToken) return csrfToken
  if (csrfPromise) return csrfPromise

  if (force) {
    csrfToken = null
  }

  csrfPromise = (async () => {
    const res = await fetch(`${BASE_URL}/auth/csrf`, {
      credentials: 'same-origin',
      headers: { Accept: 'application/json' },
    })
    if (!res.ok) {
      throw new ApiError('Could not initialize a secure session', res.status, null)
    }
    const body = (await res.json()) as { data?: { token?: string } }
    const token = body?.data?.token
    if (!token) {
      throw new ApiError('Could not initialize a secure session', res.status, null)
    }
    csrfToken = token
    return token
  })()

  try {
    return await csrfPromise
  } finally {
    csrfPromise = null
  }
}

export function resetCsrfToken() {
  csrfToken = null
}

async function request<T>(
  endpoint: string,
  options: RequestInit = {},
  retryCsrf = true,
): Promise<T> {
  const method = (options.method ?? 'GET').toUpperCase()
  const headers: Record<string, string> = {
    Accept: 'application/json',
    ...(options.headers as Record<string, string> | undefined),
  }

  if (options.body !== undefined && !headers['Content-Type']) {
    headers['Content-Type'] = 'application/json'
  }

  if (isStateChanging(method)) {
    headers['X-XSRF-TOKEN'] = await fetchCsrfToken()
  }

  const res = await fetch(`${BASE_URL}${endpoint}`, {
    ...options,
    method,
    headers,
    credentials: 'same-origin',
  })

  let data: ApiErrorPayload | null = null
  try {
    data = await res.json()
  } catch {
    // empty or non-JSON body
  }

  if (!res.ok) {
    // A stale double-submit token can happen after the browser discards
    // cookies. Refresh it once and replay the request.
    if (res.status === 403 && data?.code === 'CSRF' && retryCsrf) {
      await fetchCsrfToken(true)
      return request<T>(endpoint, options, false)
    }

    const isAuthEndpoint = endpoint.startsWith('/auth/')
    if (res.status === 401 && !isAuthEndpoint) {
      window.dispatchEvent(new Event('auth:expired'))
    }

    throw new ApiError(
      data?.message || `Request failed (${res.status} ${res.statusText})`,
      res.status,
      data,
    )
  }

  return data as T
}

export const api = {
  get: <T>(endpoint: string) => request<T>(endpoint),
  post: <T>(endpoint: string, body?: unknown) =>
    request<T>(endpoint, {
      method: 'POST',
      body: body !== undefined ? JSON.stringify(body) : undefined,
    }),
  put: <T>(endpoint: string, body?: unknown) =>
    request<T>(endpoint, {
      method: 'PUT',
      body: body !== undefined ? JSON.stringify(body) : undefined,
    }),
  delete: <T>(endpoint: string) => request<T>(endpoint, { method: 'DELETE' }),
}
