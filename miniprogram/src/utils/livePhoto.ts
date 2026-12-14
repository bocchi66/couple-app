export const LIVE_FRAGMENT_PREFIX = '#live='

const NEXT_MP4_BOXES = new Set([
  'moov',
  'mdat',
  'free',
  'wide',
  'meta',
  'uuid',
  'skip',
  'pdin',
])

export function stripLiveFragment(url: string): string {
  const raw = String(url || '')
  const idx = raw.indexOf(LIVE_FRAGMENT_PREFIX)
  return idx >= 0 ? raw.slice(0, idx) : raw
}

export function extractLiveVideoUrl(url: string): string | null {
  const raw = String(url || '')
  const idx = raw.indexOf(LIVE_FRAGMENT_PREFIX)
  if (idx < 0) return null
  const videoUrl = raw.slice(idx + LIVE_FRAGMENT_PREFIX.length).trim()
  return videoUrl.startsWith('http') ? videoUrl : null
}

export function isLivePhotoUrl(url: string): boolean {
  return extractLiveVideoUrl(url) !== null
}

export function buildLiveImageUrl(coverUrl: string, videoUrl: string): string {
  return `${stripLiveFragment(coverUrl)}${LIVE_FRAGMENT_PREFIX}${videoUrl}`
}

function bytesToLatin1(bytes: Uint8Array, start: number, end: number): string {
  let out = ''
  const chunkSize = 8192
  for (let i = start; i < end; i += chunkSize) {
    const sliceEnd = Math.min(end, i + chunkSize)
    out += String.fromCharCode(...bytes.subarray(i, sliceEnd))
  }
  return out
}

function looksLikeValidMp4Start(bytes: Uint8Array, offset: number): boolean {
  if (offset < 0 || offset + 16 >= bytes.length) return false
  // 'ftyp'
  if (
    bytes[offset + 4] !== 0x66 ||
    bytes[offset + 5] !== 0x74 ||
    bytes[offset + 6] !== 0x79 ||
    bytes[offset + 7] !== 0x70
  ) {
    return false
  }
  const boxSize =
    ((bytes[offset] & 0xff) << 24) |
    ((bytes[offset + 1] & 0xff) << 16) |
    ((bytes[offset + 2] & 0xff) << 8) |
    (bytes[offset + 3] & 0xff)
  if (boxSize < 16 || boxSize > 512) return false

  const nextBoxOffset = offset + boxSize
  if (nextBoxOffset + 8 > bytes.length) return false
  const nextType = String.fromCharCode(
    bytes[nextBoxOffset + 4],
    bytes[nextBoxOffset + 5],
    bytes[nextBoxOffset + 6],
    bytes[nextBoxOffset + 7]
  )
  return NEXT_MP4_BOXES.has(nextType)
}

function indexOfAscii(bytes: Uint8Array, ascii: string, start: number): number {
  const needle = new Uint8Array(ascii.length)
  for (let i = 0; i < ascii.length; i++) {
    needle[i] = ascii.charCodeAt(i) & 0xff
  }
  const maxStart = bytes.length - needle.length
  for (let i = start; i <= maxStart; i++) {
    let match = true
    for (let j = 0; j < needle.length; j++) {
      if (bytes[i + j] !== needle[j]) {
        match = false
        break
      }
    }
    if (match) return i
  }
  return -1
}

export function findEmbeddedMp4Offset(buffer: ArrayBuffer): number {
  const bytes = new Uint8Array(buffer)
  if (bytes.length < 4096) return -1

  // 1. Check first 128 KB XMP metadata
  const headerLen = Math.min(bytes.length, 131072)
  const headerStr = bytesToLatin1(bytes, 0, headerLen)

  const microMatch = /GCamera:MicroVideoOffset="(\d+)"/.exec(headerStr)
  if (microMatch?.[1]) {
    const tailLen = Number(microMatch[1])
    if (tailLen >= 4096 && tailLen < bytes.length) {
      const offset = bytes.length - tailLen
      if (looksLikeValidMp4Start(bytes, offset)) return offset
    }
  }

  const motionMatch =
    /Item:Semantic="MotionPhoto"[\s\S]{0,160}?Item:Length="(\d+)"|Item:Length="(\d+)"[\s\S]{0,160}?Item:Semantic="MotionPhoto"/.exec(
      headerStr
    ) ||
    /Item:Mime="video\/mp4"[\s\S]{0,160}?Item:Length="(\d+)"|Item:Length="(\d+)"[\s\S]{0,160}?Item:Mime="video\/mp4"/.exec(
      headerStr
    )
  if (motionMatch) {
    const tailLen = Number(motionMatch[1] || motionMatch[2] || 0)
    if (tailLen >= 4096 && tailLen < bytes.length) {
      const offset = bytes.length - tailLen
      if (looksLikeValidMp4Start(bytes, offset)) return offset
    }
  }

  // 2. Samsung MotionPhoto_Data marker
  const samsungIdx = indexOfAscii(bytes, 'MotionPhoto_Data', 4096)
  if (samsungIdx > 0) {
    const candidate = samsungIdx + 'MotionPhoto_Data'.length
    if (looksLikeValidMp4Start(bytes, candidate)) return candidate
  }

  // 3. Structured MP4 ftyp + next box scan
  const limit = bytes.length - 24
  for (let i = 4096; i < limit; i++) {
    if (
      bytes[i + 4] === 0x66 &&
      bytes[i + 5] === 0x74 &&
      bytes[i + 6] === 0x79 &&
      bytes[i + 7] === 0x70
    ) {
      if (looksLikeValidMp4Start(bytes, i) && bytes.length - i >= 4096) {
        return i
      }
    }
  }

  return -1
}

export function extractEmbeddedMp4(buffer: ArrayBuffer): ArrayBuffer | null {
  const offset = findEmbeddedMp4Offset(buffer)
  if (offset <= 0 || offset >= buffer.byteLength) return null
  if (buffer.byteLength - offset < 4096) return null
  return buffer.slice(offset)
}
