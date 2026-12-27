import { ApiError, ApiNetworkError, type ApiErrorDetails } from './apiError'
import { getToken } from './tokenStorage'

const DEFAULT_API_BASE_URL = '/api'
const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || DEFAULT_API_BASE_URL).replace(/\/+$/, '')

type QueryParameters = Record<string, string | number | boolean | null | undefined>

export interface ApiRequestOptions {
  authenticated?: boolean
  params?: QueryParameters | URLSearchParams
  headers?: HeadersInit
}

interface BackendErrorBody {
  title?: unknown
  detail?: unknown
}

function getSafeErrorText(value: unknown): string | undefined {
  if (
    typeof value !== 'string' ||
    value.length > 500 ||
    /[\r\n]/.test(value) ||
    /\b(?:at\s+[\w.$]+\s*\(|(?:Exception|Error):)/i.test(value)
  ) {
    return undefined
  }

  const text = value.trim()
  return text.length > 0 ? text : undefined
}

function parseErrorDetails(responseText: string): ApiErrorDetails | undefined {
  try {
    const body: unknown = JSON.parse(responseText)
    if (typeof body !== 'object' || body === null || Array.isArray(body)) {
      return undefined
    }

    const errorBody = body as BackendErrorBody
    const title = getSafeErrorText(errorBody.title)
    const detail = getSafeErrorText(errorBody.detail)

    return title || detail ? { ...(title ? { title } : {}), ...(detail ? { detail } : {}) } : undefined
  } catch {
    return undefined
  }
}

function buildUrl(path: string, params?: ApiRequestOptions['params']): string {
  const normalizedPath = path.replace(/^\/+/, '')
  const url = new URL(`${API_BASE_URL}/${normalizedPath}`, window.location.origin)

  if (params instanceof URLSearchParams) {
    params.forEach((value, key) => url.searchParams.append(key, value))
  } else if (params) {
    for (const [key, value] of Object.entries(params)) {
      if (value !== null && value !== undefined) {
        url.searchParams.set(key, String(value))
      }
    }
  }

  return url.toString()
}

async function request<T>(
  method: 'GET' | 'POST' | 'PUT' | 'DELETE',
  path: string,
  body?: unknown,
  options: ApiRequestOptions = {},
): Promise<T> {
  const headers = new Headers(options.headers)
  headers.set('Accept', 'application/json')

  if (body !== undefined) {
    headers.set('Content-Type', 'application/json')
  }

  if (options.authenticated) {
    const token = getToken()
    if (token) {
      headers.set('Authorization', `Bearer ${token}`)
    }
  }

  let response: Response
  try {
    response = await fetch(buildUrl(path, options.params), {
      method,
      headers,
      ...(body !== undefined ? { body: JSON.stringify(body) } : {}),
    })
  } catch {
    throw new ApiNetworkError()
  }

  let responseText: string
  try {
    responseText = await response.text()
  } catch {
    if (response.ok) {
      throw new ApiNetworkError()
    }
    responseText = ''
  }

  if (!response.ok) {
    const details = parseErrorDetails(responseText)
    const message = details?.detail ?? details?.title ?? `Request failed with status ${response.status}`
    throw new ApiError(response.status, message, details)
  }

  if (response.status === 204 || responseText.length === 0) {
    return undefined as T
  }

  return JSON.parse(responseText) as T
}

export const apiClient = {
  get<T>(path: string, options?: ApiRequestOptions): Promise<T> {
    return request<T>('GET', path, undefined, options)
  },
  post<T>(path: string, body?: unknown, options?: ApiRequestOptions): Promise<T> {
    return request<T>('POST', path, body, options)
  },
  put<T>(path: string, body?: unknown, options?: ApiRequestOptions): Promise<T> {
    return request<T>('PUT', path, body, options)
  },
  delete<T = void>(path: string, options?: ApiRequestOptions): Promise<T> {
    return request<T>('DELETE', path, undefined, options)
  },
}
