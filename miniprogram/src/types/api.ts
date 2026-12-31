export interface UserRecord {
  id: string
  email: string
  nickname: string
  avatar: string
  avatar_key: string
  couple: string
  birthday: string
  birthday_lunar: boolean
  is_bot?: boolean
  wx_openid?: string
  wx_openid_bound?: boolean
  is_wx_placeholder_email?: boolean
}

export interface WechatLoginResponse {
  token: string
  record: UserRecord
  is_new_user: boolean
  is_wx_placeholder_email: boolean
}

export interface EmailAuthResponse {
  token: string
  record: UserRecord
}

export interface PartnerRecord {
  id: string
  nickname: string
  email: string
  avatar: string
  avatar_key: string
  birthday: string
  birthday_lunar: boolean
  is_bot?: boolean
}

export interface CoupleRecord {
  id: string
  user_a: string
  user_b: string
  invite_code: string
  invite_expires: string
  start_date: string
  home_title: string
  is_bot_partner?: boolean
  milestones_seeded?: boolean
  custom_moods: unknown[]
  diary_mood_tags: string[]
  diary_weather_tags: string[]
}

export interface CoupleMeResponse {
  paired: boolean
  couple: CoupleRecord | null
  partner: PartnerRecord | null
}

export interface CoupleInviteResponse {
  couple_id: string
  invite_code: string
  invite_expires: string
}

export interface CoupleJoinResponse {
  paired: boolean
  restored: boolean
  couple: CoupleRecord
  partner: PartnerRecord
}

export interface CoupleUpdateResponse {
  couple: CoupleRecord
}

export interface UpdateBotResponse {
  partner: PartnerRecord
}

export interface RegisterWithCodePayload {
  email: string
  password: string
  passwordConfirm: string
  nickname: string
  code: string
}

export interface MoodOption {
  key: string
  emoji: string
  label: string
}

export interface PocketBaseListResponse<T> {
  page: number
  perPage: number
  totalItems: number
  totalPages: number
  items: T[]
}

export interface AnniversaryRecord {
  id: string
  couple: string
  title: string
  date: string
  is_lunar: boolean
  yearly: boolean
  pinned: boolean
  is_milestone?: boolean
  sort_order: number
}

export interface MoodRecord {
  id: string
  couple: string
  user: string
  date: string
  mood: string
  note: string
}

export interface AnnouncementRecord {
  id: string
  title: string
  content: string
  image: string
  images?: string[]
  image_url: string
  published: boolean
  pinned?: boolean
  created: string
  updated: string
}

export interface RecentActivityItem {
  id: string
  type: string
  title: string
  summary: string
  actor_name: string
  target_tab: 'home' | 'diary' | 'map' | 'house' | 'profile'
  created: string
}

export type DiaryVisibility = 'couple' | 'private'

export interface DiaryRecord {
  id: string
  couple: string
  author: string
  content: string
  mood: string
  weather: string
  images: string[]
  visibility: DiaryVisibility
  diary_date: string
  pin?: string
  pinned?: boolean
  created: string
  updated: string
}

export interface DiaryCommentRecord {
  id: string
  couple: string
  diary: string
  author: string
  content: string
  images?: string[]
  reply_to_name?: string
  created: string
}

export interface DiaryReactionRecord {
  id: string
  couple: string
  diary: string
  user: string
  emoji: string
  created: string
}

export interface PinRecord {
  id: string
  couple: string
  author: string
  category: string
  poi_id: string
  name: string
  address: string
  lat: number
  lng: number
  adcode: string
  city_code: string
  city: string
  rating: number
  review: string
  images: string[]
  visited_at: string
  created: string
  updated: string
}

export type PinCategory = 'food' | 'travel'

export interface UserLocationRecord {
  id: string
  couple: string
  user: string
  lat: number
  lng: number
  city: string
  address: string
  sharing: boolean
  updated_at: string
}

export interface TodoRecord {
  id: string
  couple: string
  title: string
  assignee: string
  due: string
  end_time?: string
  done: boolean
  done_by: string
  chore_template: string
  created: string
  updated: string
}

export interface ChoreTemplateRecord {
  id: string
  couple: string
  name: string
  icon: string
  points: number
  created: string
}

export type ChoreLogStatus = 'pending' | 'confirmed' | 'auto' | 'rejected'

export interface ChoreLogRecord {
  id: string
  couple: string
  user: string
  template: string
  template_name: string
  points: number
  photo: string
  note: string
  status: ChoreLogStatus
  bonus: number
  confirmed_by: string
  created: string
  updated: string
}

export interface PointsLedgerRecord {
  id: string
  couple: string
  user: string
  delta: number
  reason: string
  ref_type: string
  ref_id: string
  created: string
}

export interface RewardRecord {
  id: string
  couple: string
  name: string
  icon: string
  cost: number
  performer: string
  valid_days: number
  active: boolean
  created: string
}

export type CouponStatus = 'unused' | 'requested' | 'fulfilled' | 'expired'

export interface CouponRecord {
  id: string
  couple: string
  owner: string
  performer: string
  reward: string
  reward_name: string
  reward_icon: string
  cost: number
  status: CouponStatus
  expires_at: string
  use_note?: string
  reply_note?: string
  fulfilled_at?: string
  created: string
  updated: string
}

export interface BindEmailResponse {
  ok: boolean
  merged: boolean
  token: string
  record: UserRecord
  message: string
}

export interface UploadSignResponse {
  key: string
  upload_url: string
  public_url: string
  content_type: string
}

export interface UploadedImage {
  key: string
  publicUrl: string
}

export interface PoiItem {
  id: string
  name: string
  address: string
  province: string
  city: string
  district: string
  adcode: string
  longitude: number
  latitude: number
  type: string
}

export interface PoiSearchResponse {
  items: PoiItem[]
  count: number
}

export interface MsgSecCheckResponse {
  ok: boolean
  passed: boolean
  skipped: boolean
  label: number
}

export interface WechatPublicConfigResponse {
  show_diary: boolean
  diary_unavailable?: boolean
  show_partner_card?: boolean
  show_friend_pairing?: boolean
  show_solo_pairing?: boolean
  show_map?: boolean
  show_album?: boolean
  show_sponsor?: boolean
  show_home?: boolean
  show_house?: boolean
}

export interface WechatConfigResponse {
  show_diary?: boolean
  diary_unavailable?: boolean
  show_partner_card?: boolean
  show_friend_pairing?: boolean
  show_solo_pairing?: boolean
  show_map?: boolean
  show_album?: boolean
  show_sponsor?: boolean
  show_home?: boolean
  show_house?: boolean
  subscribe_templates: {
    todo: string
    anniversary: string
  }
}

export interface ApiErrorBody {
  code?: number
  message?: string
  data?: Record<string, { code?: string; message?: string }>
}
