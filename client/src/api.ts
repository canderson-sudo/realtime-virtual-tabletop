// Small helpers for talking to the server's /api URLs.

/** Thrown when the server answers with an error code like 401 or 404. */
export class ApiError extends Error {
  status: number
  constructor(status: number) {
    super(`server answered ${status}`)
    this.status = status
  }
}

// The server puts a CSRF token in a cookie; we must echo it back in a header
function csrfToken() {
  const match = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]+)/)
  return match ? decodeURIComponent(match[1]) : ''
}

async function request<T>(method: string, path: string, body?: BodyInit, type?: string): Promise<T> {
  const headers: Record<string, string> = { 'X-XSRF-TOKEN': csrfToken() }
  if (type) headers['Content-Type'] = type
  const response = await fetch(path, { method, body, headers, credentials: 'same-origin' })
  if (!response.ok) throw new ApiError(response.status)
  const text = await response.text()
  return (text ? JSON.parse(text) : undefined) as T
}

export const api = {
  get: <T,>(path: string) => request<T>('GET', path),
  post: <T,>(path: string, data?: unknown) =>
    request<T>('POST', path, data === undefined ? undefined : JSON.stringify(data), 'application/json'),
  put: <T,>(path: string, data: unknown) => request<T>('PUT', path, JSON.stringify(data), 'application/json'),
  // file uploads: the browser fills in the Content-Type (with its "boundary") by itself
  upload: <T,>(path: string, file: File) => {
    const form = new FormData()
    form.append('file', file)
    return request<T>('POST', path, form)
  },
  // logging in uses a plain form, which is what Spring Security expects
  login: (username: string, password: string) =>
    request<void>('POST', '/api/auth/login', new URLSearchParams({ username, password }),
      'application/x-www-form-urlencoded'),
  logout: () => request<void>('POST', '/api/auth/logout'),
}
