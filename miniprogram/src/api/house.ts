import { http } from './http'
import type {
  ChoreLogRecord,
  ChoreTemplateRecord,
  CouponRecord,
  PocketBaseListResponse,
  PointsLedgerRecord,
  RewardRecord,
  TodoRecord,
} from '@/types/api'

// --- 待办 ---
export function listTodos() {
  return http.get<PocketBaseListResponse<TodoRecord>>('/api/collections/todos/records', {
    perPage: 200,
    sort: 'done,due,-created',
  })
}

export function createTodo(payload: {
  couple: string
  title: string
  assignee?: string
  due?: string
  end_time?: string
  chore_template?: string
}) {
  return http.post<TodoRecord>('/api/collections/todos/records', {
    ...payload,
    assignee: payload.assignee || '',
    due: payload.due || '',
    end_time: payload.end_time || '',
    chore_template: payload.chore_template || '',
    done: false,
    done_by: '',
  })
}

export function updateTodo(
  id: string,
  payload: Partial<{
    title: string
    assignee: string
    due: string
    end_time: string
    done: boolean
    done_by: string
    chore_template: string
  }>
) {
  return http.patch<TodoRecord>(`/api/collections/todos/records/${id}`, { ...payload })
}

export function deleteTodo(id: string) {
  return http.delete<void>(`/api/collections/todos/records/${id}`)
}

// --- 家务模板与打卡 ---
export function listChoreTemplates() {
  return http.get<PocketBaseListResponse<ChoreTemplateRecord>>(
    '/api/collections/chore_templates/records',
    {
      perPage: 100,
      sort: 'created',
    }
  )
}

export function createChoreTemplate(payload: {
  couple: string
  name: string
  icon?: string
  points: number
}) {
  return http.post<ChoreTemplateRecord>('/api/collections/chore_templates/records', {
    ...payload,
    icon: payload.icon || '🏠',
  })
}

export function deleteChoreTemplate(id: string) {
  return http.delete<void>(`/api/collections/chore_templates/records/${id}`)
}

export function listChoreLogs() {
  return http.get<PocketBaseListResponse<ChoreLogRecord>>(
    '/api/collections/chore_logs/records',
    {
      perPage: 100,
      sort: '-created',
    }
  )
}

export function createChoreLog(payload: {
  couple: string
  user: string
  template?: string
  template_name: string
  points: number
  photo?: string
  note?: string
}) {
  return http.post<ChoreLogRecord>('/api/collections/chore_logs/records', {
    ...payload,
    template: payload.template || '',
    photo: payload.photo || '',
    note: payload.note || '',
    status: 'pending',
    bonus: 0,
  })
}

export function confirmChoreLog(
  logId: string,
  action: 'confirm' | 'reject',
  bonus = 0
) {
  return http.post<{ status: string; points_awarded: number }>('/api/chore/confirm', {
    log_id: logId,
    action,
    bonus,
  })
}

export function withdrawChoreLog(logId: string) {
  return http.post<{ ok: boolean; id: string }>('/api/chore/withdraw', {
    log_id: logId,
  })
}

// --- 积分流水 ---
export function listPointsLedger() {
  return http.get<PocketBaseListResponse<PointsLedgerRecord>>(
    '/api/collections/points_ledger/records',
    {
      perPage: 500,
      sort: '-created',
    }
  )
}

// --- 奖励商店与券包 ---
export function listRewards() {
  return http.get<PocketBaseListResponse<RewardRecord>>(
    '/api/collections/rewards/records',
    {
      perPage: 100,
      sort: 'cost,created',
    }
  )
}

export function createReward(payload: {
  couple: string
  name: string
  icon?: string
  cost: number
  performer?: string
  valid_days?: number
}) {
  return http.post<RewardRecord>('/api/collections/rewards/records', {
    ...payload,
    icon: payload.icon || '🎁',
    performer: payload.performer || '',
    valid_days: payload.valid_days ?? 30,
    active: true,
  })
}

export function updateReward(
  id: string,
  payload: Partial<{
    name: string
    icon: string
    cost: number
    performer: string
    valid_days: number
    active: boolean
  }>
) {
  return http.patch<RewardRecord>(`/api/collections/rewards/records/${id}`, { ...payload })
}

export function redeemReward(rewardId: string) {
  return http.post<{ coupon: { id: string; reward_name: string }; balance: number }>(
    '/api/reward/redeem',
    { reward_id: rewardId }
  )
}

export function listCoupons() {
  return http.get<PocketBaseListResponse<CouponRecord>>(
    '/api/collections/coupons/records',
    {
      perPage: 100,
      sort: '-updated,-created',
    }
  )
}

export function useCoupon(couponId: string, useNote = '') {
  return http.post<{ status: string }>('/api/coupon/use', {
    coupon_id: couponId,
    use_note: useNote,
  })
}

export function cancelCouponUse(couponId: string) {
  return http.post<{ status: string }>('/api/coupon/cancel', {
    coupon_id: couponId,
  })
}

export function fulfillCoupon(
  couponId: string,
  action: 'fulfill' | 'return',
  replyNote = ''
) {
  return http.post<{ status: string }>('/api/coupon/fulfill', {
    coupon_id: couponId,
    action,
    reply_note: replyNote,
  })
}

export async function seedDefaultChores(coupleId: string) {
  const presets = [
    { name: '洗碗', icon: '🍽️', points: 5 },
    { name: '倒垃圾', icon: '🗑️', points: 5 },
    { name: '买菜', icon: '🛒', points: 10 },
    { name: '做饭', icon: '🍳', points: 15 },
    { name: '洗晒衣服', icon: '👕', points: 10 },
    { name: '大扫除', icon: '🏠', points: 30 },
  ]
  for (const item of presets) {
    await createChoreTemplate({ couple: coupleId, ...item })
  }
}

export async function seedDefaultRewards(coupleId: string, partnerId: string) {
  const presets = [
    { name: '奶茶券', icon: '🥤', cost: 20 },
    { name: '按摩 20 分钟', icon: '💆', cost: 35 },
    { name: '免洗碗一次', icon: '✨', cost: 25 },
    { name: '指定周末吃什么', icon: '🍲', cost: 50 },
  ]
  for (const item of presets) {
    await createReward({
      couple: coupleId,
      ...item,
      performer: partnerId,
      valid_days: 30,
    })
  }
}
