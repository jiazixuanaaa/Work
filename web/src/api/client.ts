import { OpenAPI } from '@/api/generated'

const SAME_ORIGIN_API_LABEL = '同源 /api'

export interface ApiFailure {
  code: string
  message: string
}

interface ErrorWithBody {
  body?: unknown
  message?: unknown
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null
}

function getTextField(source: Record<string, unknown>, field: string) {
  const value = source[field]

  return typeof value === 'string' && value.trim() ? value : undefined
}

export function configureApi() {
  OpenAPI.BASE = import.meta.env.VITE_API_BASE_URL || ''
  OpenAPI.WITH_CREDENTIALS = false
}

export function getApiBaseLabel() {
  return import.meta.env.VITE_API_BASE_URL || SAME_ORIGIN_API_LABEL
}

export function unwrapData<T>(response: { code: string; message: string; data?: T }): T {
  if (response.code !== 'SUCCESS') {
    throw {
      code: response.code,
      message: response.message
    } satisfies ApiFailure
  }

  if (response.data === undefined) {
    throw {
      code: 'INTERNAL_ERROR',
      message: '响应数据为空'
    } satisfies ApiFailure
  }

  return response.data
}

export function resolveApiError(error: unknown): ApiFailure {
  if (!isRecord(error)) {
    return {
      code: 'INTERNAL_ERROR',
      message: typeof error === 'string' && error.trim() ? error : '请求失败'
    }
  }

  const apiError = error as ErrorWithBody

  if (isRecord(apiError.body)) {
    return {
      code: getTextField(apiError.body, 'code') || 'INTERNAL_ERROR',
      message: getTextField(apiError.body, 'message') || '请求失败'
    }
  }

  const code = getTextField(error, 'code')
  const message = getTextField(error, 'message')

  if (code || message) {
    return {
      code: code || 'INTERNAL_ERROR',
      message: message || '请求失败'
    }
  }

  return {
    code: 'INTERNAL_ERROR',
    message: typeof apiError.message === 'string' && apiError.message.trim()
      ? apiError.message
      : '请求失败'
  }
}
