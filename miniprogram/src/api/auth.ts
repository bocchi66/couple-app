import { http } from './http'
import type {
  BindEmailResponse,
  EmailAuthResponse,
  MsgSecCheckResponse,
  PoiSearchResponse,
  RegisterWithCodePayload,
  UserRecord,
  WechatConfigResponse,
  WechatLoginResponse,
} from '@/types/api'

export function wechatLogin(code: string, nickname?: string) {
  return http.post<WechatLoginResponse>(
    '/api/wechat/login',
    { code, nickname },
    false
  )
}

export function emailLogin(identity: string, password: string) {
  return http.post<EmailAuthResponse>(
    '/api/collections/users/auth-with-password',
    { identity, password },
    false
  )
}

export function registerWithCode(payload: RegisterWithCodePayload) {
  return http.post<{ ok: boolean; message: string }>(
    '/api/auth/register-with-code',
    { ...payload },
    false
  )
}

export function updateUserProfile(
  userId: string,
  payload: Partial<Pick<UserRecord, 'nickname' | 'birthday' | 'birthday_lunar' | 'avatar_key'>>
) {
  return http.patch<UserRecord>(`/api/collections/users/records/${userId}`, { ...payload })
}

export function sendEmailCode(purpose: 'register' | 'change_password' | 'bind_email', email?: string) {
  return http.post<{ ok: boolean; message: string }>(
    '/api/auth/send-code',
    { purpose, email },
    purpose !== 'register'
  )
}

export function bindEmailMerge(email: string, password: string) {
  return http.post<BindEmailResponse>('/api/wechat/bind-email', {
    mode: 'merge_existing',
    email,
    password,
  })
}

export function bindEmailSet(payload: {
  email: string
  password: string
  passwordConfirm: string
  code: string
}) {
  return http.post<BindEmailResponse>('/api/wechat/bind-email', {
    mode: 'set_email',
    ...payload,
  })
}

export function getWechatConfig() {
  return http.get<WechatConfigResponse>('/api/wechat/config')
}

export function unbindWechat() {
  return http.post<{ ok: boolean; record: UserRecord; message: string }>('/api/wechat/unbind-wechat')
}

export function msgSecCheck(content: string, scene = 2) {
  return http.post<MsgSecCheckResponse>('/api/wechat/msg-sec-check', {
    content,
    scene,
  })
}

export function searchPoi(params: {
  keywords: string
  city?: string
  location?: string
  page?: number
  page_size?: number
}) {
  return http.get<PoiSearchResponse>('/api/wechat/poi-search', params)
}

export function changePasswordWithCode(payload: {
  code: string
  new_password: string
  new_password_confirm: string
}) {
  return http.post<{ ok: boolean; token: string; message: string }>(
    '/api/auth/change-password-with-code',
    payload
  )
}

export function exportBackup() {
  return http.post<Record<string, unknown>>('/api/backup/export')
}

export function importBackup(payload: Record<string, unknown>) {
  return http.post<{ ok: boolean; message?: string; summary?: Record<string, number> }>(
    '/api/backup/import',
    payload
  )
}
