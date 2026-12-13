import type { ApiErrorBody } from '@/types/api'

export const TOKEN_STORAGE_KEY = 'er_auth_token'
export const USER_STORAGE_KEY = 'er_auth_user'

export class ApiError extends Error {
  statusCode: number
  body?: ApiErrorBody

  constructor(statusCode: number, message: string, body?: ApiErrorBody) {
    super(message)
    this.name = 'ApiError'
    this.statusCode = statusCode
    this.body = body
  }
}

export function getApiBaseUrl(): string {
  const raw = import.meta.env.VITE_API_BASE_URL || 'http://127.0.0.1:8090'
  return raw.replace(/\/+$/, '')
}

function buildQuery(params?: Record<string, string | number | boolean | undefined>): string {
  if (!params) return ''
  const parts: string[] = []
  for (const [k, v] of Object.entries(params)) {
    if (v === undefined || v === null || v === '') continue
    parts.push(`${encodeURIComponent(k)}=${encodeURIComponent(String(v))}`)
  }
  return parts.length > 0 ? `?${parts.join('&')}` : ''
}

function extractErrorMessage(statusCode: number, rawData: unknown): { message: string; body?: ApiErrorBody } {
  if (rawData && typeof rawData === 'object') {
    const body = rawData as ApiErrorBody
    if (body.data && typeof body.data === 'object') {
      const firstField = Object.values(body.data)[0]
      if (firstField?.message) {
        return { message: firstField.message, body }
      }
    }
    if (body.message) {
      return { message: body.message, body }
    }
  }
  if (statusCode === 401) return { message: '登录状态已失效，请重新登录' }
  if (statusCode === 403) return { message: '没有权限执行该操作' }
  if (statusCode === 404) return { message: '请求的资源不存在' }
  if (statusCode >= 500) return { message: '服务器开小差了，请稍后再试' }
  return { message: `请求失败 (${statusCode})` }
}

export interface RequestOptions {
  method?: 'GET' | 'POST' | 'PATCH' | 'PUT' | 'DELETE'
  data?: Record<string, unknown> | string | ArrayBuffer
  query?: Record<string, string | number | boolean | undefined>
  auth?: boolean
  header?: Record<string, string>
  timeout?: number
}

export function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const {
    method = 'GET',
    data,
    query,
    auth = true,
    header = {},
    timeout = 15000,
  } = options

  const url = `${getApiBaseUrl()}${path.startsWith('/') ? path : `/${path}`}${buildQuery(query)}`
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...header,
  }

  if (auth) {
    const token = uni.getStorageSync(TOKEN_STORAGE_KEY)
    if (token) {
      headers.Authorization = `Bearer ${token}`
    }
  }

  return new Promise<T>((resolve, reject) => {
    uni.request({
      url,
      method: method as UniApp.RequestOptions['method'],
      data,
      header: headers,
      timeout,
      success: (res) => {
        if (res.statusCode >= 200 && res.statusCode < 300) {
          resolve(res.data as T)
          return
        }
        if (res.statusCode === 401 && auth) {
          uni.removeStorageSync(TOKEN_STORAGE_KEY)
          uni.removeStorageSync(USER_STORAGE_KEY)
        }
        const parsed = extractErrorMessage(res.statusCode, res.data)
        reject(new ApiError(res.statusCode, parsed.message, parsed.body))
      },
      fail: (err) => {
        reject(new ApiError(0, err.errMsg || '网络连接失败，请检查网络或服务地址'))
      },
    })
  })
}

export const http = {
  get: <T>(path: string, query?: RequestOptions['query'], auth = true) =>
    request<T>(path, { method: 'GET', query, auth }),
  post: <T>(path: string, data?: Record<string, unknown>, auth = true) =>
    request<T>(path, { method: 'POST', data, auth }),
  patch: <T>(path: string, data?: Record<string, unknown>, auth = true) =>
    request<T>(path, { method: 'PATCH', data, auth }),
  delete: <T>(path: string, auth = true) =>
    request<T>(path, { method: 'DELETE', auth }),
}
