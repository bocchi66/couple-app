import type {
  AnniversaryRecord,
  ChoreLogRecord,
  ChoreTemplateRecord,
  CouponRecord,
  DiaryCommentRecord,
  DiaryReactionRecord,
  DiaryRecord,
  MoodRecord,
  PinRecord,
  PointsLedgerRecord,
  RecentActivityItem,
  RewardRecord,
  TodoRecord,
} from '@/types/api'
import { formatDateOnly } from '@/utils/date'

export const DEMO_START_DATE = '2024-05-20'
export const DEMO_SELF_ID = 'demo_self'
export const DEMO_PARTNER_ID = 'demo_partner'
export const DEMO_COUPLE_ID = 'demo_couple'

export function promptLoginOrPair(options: {
  isLoggedIn: boolean
  primaryColor: string
  t: (key: string) => string
}) {
  const { isLoggedIn, primaryColor, t } = options
  uni.showModal({
    title: isLoggedIn ? t('preview.pairPromptTitle') : t('preview.loginPromptTitle'),
    content: isLoggedIn ? t('preview.pairPromptContent') : t('preview.loginPromptContent'),
    confirmText: isLoggedIn ? t('preview.goPair') : t('preview.goLogin'),
    cancelText: t('preview.keepBrowsing'),
    confirmColor: primaryColor,
    success: (res) => {
      if (!res.confirm) return
      if (isLoggedIn) {
        uni.navigateTo({ url: '/pages/pairing/index' })
      } else {
        uni.navigateTo({ url: '/pages/login/index' })
      }
    },
  })
}

function addDays(base: Date, days: number): string {
  const d = new Date(base.getFullYear(), base.getMonth(), base.getDate() + days)
  return formatDateOnly(d)
}

export function getDemoAnniversaries(): AnniversaryRecord[] {
  const now = new Date()
  return [
    {
      id: 'demo_anniv_1',
      couple: DEMO_COUPLE_ID,
      title: '一起旅行纪念日',
      date: addDays(now, 18),
      is_lunar: false,
      yearly: true,
      pinned: true,
      is_milestone: false,
      sort_order: 1,
    },
    {
      id: 'demo_anniv_2',
      couple: DEMO_COUPLE_ID,
      title: '在一起 1000 天',
      date: addDays(now, 66),
      is_lunar: false,
      yearly: false,
      pinned: false,
      is_milestone: true,
      sort_order: 2,
    },
    {
      id: 'demo_anniv_3',
      couple: DEMO_COUPLE_ID,
      title: '第一次看日出',
      date: addDays(now, -35),
      is_lunar: false,
      yearly: false,
      pinned: false,
      is_milestone: false,
      sort_order: 3,
    },
  ]
}

export function getDemoMoods(year: number, month: number): MoodRecord[] {
  const now = new Date()
  const curY = now.getFullYear()
  const curM = now.getMonth() + 1
  if (year !== curY || month !== curM) return []

  const today = formatDateOnly(now)
  const yesterday = addDays(now, -1)
  const twoDaysAgo = addDays(now, -2)

  return [
    {
      id: 'demo_mood_1',
      couple: DEMO_COUPLE_ID,
      user: DEMO_SELF_ID,
      date: today,
      mood: 'happy',
      note: '天气很好，散步回来买了一束小雏菊',
    },
    {
      id: 'demo_mood_2',
      couple: DEMO_COUPLE_ID,
      user: DEMO_PARTNER_ID,
      date: today,
      mood: 'sweet',
      note: '晚上一起做番茄牛腩面',
    },
    {
      id: 'demo_mood_3',
      couple: DEMO_COUPLE_ID,
      user: DEMO_SELF_ID,
      date: yesterday,
      mood: 'calm',
      note: '早睡早起精神满满',
    },
    {
      id: 'demo_mood_4',
      couple: DEMO_COUPLE_ID,
      user: DEMO_PARTNER_ID,
      date: yesterday,
      mood: 'happy',
      note: '',
    },
    {
      id: 'demo_mood_5',
      couple: DEMO_COUPLE_ID,
      user: DEMO_SELF_ID,
      date: twoDaysAgo,
      mood: 'miss',
      note: '',
    },
  ]
}

export function getDemoActivities(): RecentActivityItem[] {
  const isoNow = new Date().toISOString()
  return [
    {
      id: 'demo_act_1',
      type: 'diary',
      title: '记录了一篇日常日记',
      summary: '傍晚一起在湖边吹风，拍到了好看的晚霞',
      actor_name: '我',
      target_tab: 'diary',
      created: isoNow,
    },
    {
      id: 'demo_act_2',
      type: 'pin',
      title: '点亮了新足迹 · 大明湖风景区',
      summary: '济南市 · 散步拍照的好去处',
      actor_name: 'TA',
      target_tab: 'map',
      created: isoNow,
    },
    {
      id: 'demo_act_3',
      type: 'todo',
      title: '完成了待办「周末一起买菜做饭」',
      summary: '今天 09:30–11:00',
      actor_name: '我',
      target_tab: 'diary',
      created: isoNow,
    },
  ]
}

export function getDemoPins(): PinRecord[] {
  const now = new Date()
  const isoNow = now.toISOString()
  return [
    {
      id: 'demo_pin_1',
      couple: DEMO_COUPLE_ID,
      author: DEMO_SELF_ID,
      category: 'travel',
      poi_id: 'demo_poi_1',
      name: '大明湖风景区',
      address: '山东省济南市历下区大明湖路271号',
      lat: 36.6743,
      lng: 117.0249,
      adcode: '370102',
      city_code: '0531',
      city: '济南市',
      rating: 5,
      review: '傍晚湖边散步非常惬意，微风和晚霞都刚刚好。',
      images: [],
      visited_at: addDays(now, -5),
      created: isoNow,
      updated: isoNow,
    },
    {
      id: 'demo_pin_2',
      couple: DEMO_COUPLE_ID,
      author: DEMO_PARTNER_ID,
      category: 'food',
      poi_id: 'demo_poi_2',
      name: '巷口暖汤小馆',
      address: '北京市东城区南锣鼓巷附近',
      lat: 39.9369,
      lng: 116.4032,
      adcode: '110101',
      city_code: '010',
      city: '北京市',
      rating: 5,
      review: '冬天喝一碗热呼呼的菌菇汤，幸福感拉满。',
      images: [],
      visited_at: addDays(now, -14),
      created: isoNow,
      updated: isoNow,
    },
  ]
}

export function getDemoDiaries(): DiaryRecord[] {
  const now = new Date()
  const isoNow = now.toISOString()
  return [
    {
      id: 'demo_diary_1',
      couple: DEMO_COUPLE_ID,
      author: DEMO_SELF_ID,
      content: '今天一起去湖边走了好久，路过花店顺手挑了两枝洋桔梗。回家煮了一锅番茄汤面，平淡又开心的一天。',
      mood: '开心',
      weather: '晴',
      images: [],
      visibility: 'couple',
      diary_date: formatDateOnly(now),
      pin: 'demo_pin_1',
      pinned: true,
      created: isoNow,
      updated: isoNow,
    },
    {
      id: 'demo_diary_2',
      couple: DEMO_COUPLE_ID,
      author: DEMO_PARTNER_ID,
      content: '偷偷记下周末想去吃的那家小馆子，下次路过一定要再点一次菌菇锅。',
      mood: '甜蜜',
      weather: '多云',
      images: [],
      visibility: 'couple',
      diary_date: addDays(now, -2),
      pin: 'demo_pin_2',
      pinned: false,
      created: isoNow,
      updated: isoNow,
    },
  ]
}

export function getDemoDiaryComments(): DiaryCommentRecord[] {
  const isoNow = new Date().toISOString()
  return [
    {
      id: 'demo_comment_1',
      couple: DEMO_COUPLE_ID,
      diary: 'demo_diary_1',
      author: DEMO_PARTNER_ID,
      content: '洋桔梗插在窗台很好看！',
      images: [],
      reply_to_name: '',
      created: isoNow,
    },
    {
      id: 'demo_comment_2',
      couple: DEMO_COUPLE_ID,
      diary: 'demo_diary_1',
      author: DEMO_SELF_ID,
      content: '下次再一起去买～',
      images: [],
      reply_to_name: 'TA',
      created: isoNow,
    },
  ]
}

export function getDemoDiaryReactions(): DiaryReactionRecord[] {
  const isoNow = new Date().toISOString()
  return [
    {
      id: 'demo_react_1',
      couple: DEMO_COUPLE_ID,
      diary: 'demo_diary_1',
      user: DEMO_PARTNER_ID,
      emoji: '💗',
      created: isoNow,
    },
  ]
}

export function getDemoTodos(): TodoRecord[] {
  const now = new Date()
  const today = formatDateOnly(now)
  const tomorrow = addDays(now, 1)
  const isoNow = now.toISOString()
  return [
    {
      id: 'demo_todo_1',
      couple: DEMO_COUPLE_ID,
      title: '周末一起逛超市买菜',
      assignee: DEMO_SELF_ID,
      due: `${today} 09:30`,
      end_time: '11:00',
      done: false,
      done_by: '',
      chore_template: 'demo_chore_1',
      created: isoNow,
      updated: isoNow,
    },
    {
      id: 'demo_todo_2',
      couple: DEMO_COUPLE_ID,
      title: '一起看新上映的电影',
      assignee: '',
      due: `${tomorrow} 19:30`,
      end_time: '21:40',
      done: false,
      done_by: '',
      chore_template: '',
      created: isoNow,
      updated: isoNow,
    },
    {
      id: 'demo_todo_3',
      couple: DEMO_COUPLE_ID,
      title: '整理书桌和阳台绿植',
      assignee: DEMO_PARTNER_ID,
      due: today,
      end_time: '',
      done: true,
      done_by: DEMO_PARTNER_ID,
      chore_template: '',
      created: isoNow,
      updated: isoNow,
    },
  ]
}

export function getDemoChoreTemplates(): ChoreTemplateRecord[] {
  const isoNow = new Date().toISOString()
  return [
    { id: 'demo_chore_1', couple: DEMO_COUPLE_ID, name: '买菜做饭', icon: '🍳', points: 15, created: isoNow },
    { id: 'demo_chore_2', couple: DEMO_COUPLE_ID, name: '洗碗收拾', icon: '🍽️', points: 10, created: isoNow },
    { id: 'demo_chore_3', couple: DEMO_COUPLE_ID, name: '洗晒衣物', icon: '👕', points: 10, created: isoNow },
  ]
}

export function getDemoChoreLogs(): ChoreLogRecord[] {
  const isoNow = new Date().toISOString()
  return [
    {
      id: 'demo_log_1',
      couple: DEMO_COUPLE_ID,
      user: DEMO_SELF_ID,
      template: 'demo_chore_1',
      template_name: '买菜做饭',
      points: 15,
      photo: '',
      note: '番茄牛腩面大成功',
      status: 'confirmed',
      bonus: 5,
      confirmed_by: DEMO_PARTNER_ID,
      created: isoNow,
      updated: isoNow,
    },
  ]
}

export function getDemoRewards(): RewardRecord[] {
  const isoNow = new Date().toISOString()
  return [
    {
      id: 'demo_reward_1',
      couple: DEMO_COUPLE_ID,
      name: '奶茶兑换券',
      icon: '🥤',
      cost: 20,
      performer: DEMO_PARTNER_ID,
      valid_days: 30,
      active: true,
      created: isoNow,
    },
    {
      id: 'demo_reward_2',
      couple: DEMO_COUPLE_ID,
      name: '肩颈按摩 20 分钟',
      icon: '💆',
      cost: 35,
      performer: DEMO_PARTNER_ID,
      valid_days: 30,
      active: true,
      created: isoNow,
    },
  ]
}

export function getDemoCoupons(): CouponRecord[] {
  const now = new Date()
  const isoNow = now.toISOString()
  const expiresIso = new Date(now.getTime() + 15 * 86400000).toISOString()
  return [
    {
      id: 'demo_coupon_1',
      couple: DEMO_COUPLE_ID,
      owner: DEMO_SELF_ID,
      performer: DEMO_PARTNER_ID,
      reward: 'demo_reward_1',
      reward_name: '奶茶兑换券',
      reward_icon: '🥤',
      cost: 20,
      status: 'unused',
      expires_at: expiresIso,
      created: isoNow,
      updated: isoNow,
    },
  ]
}

export function getDemoPointsLedger(): PointsLedgerRecord[] {
  const isoNow = new Date().toISOString()
  return [
    {
      id: 'demo_ledger_1',
      couple: DEMO_COUPLE_ID,
      user: DEMO_SELF_ID,
      delta: 20,
      reason: '完成家务「买菜做饭」(+5 额外奖励)',
      ref_type: 'chore',
      ref_id: 'demo_log_1',
      created: isoNow,
    },
    {
      id: 'demo_ledger_2',
      couple: DEMO_COUPLE_ID,
      user: DEMO_PARTNER_ID,
      delta: 30,
      reason: '完成家务「周末大扫除」',
      ref_type: 'chore',
      ref_id: 'demo_log_2',
      created: isoNow,
    },
  ]
}
