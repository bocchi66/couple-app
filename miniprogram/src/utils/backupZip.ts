import { strFromU8, strToU8, unzipSync, zipSync, type Zippable } from 'fflate'
import { exportBackup } from '@/api/auth'
import { uploadBytes } from '@/api/upload'
import { buildLiveImageUrl, extractLiveVideoUrl, stripLiveFragment } from '@/utils/livePhoto'

export interface ExportBackupResult {
  filePath: string
  fileName: string
  jsonStr: string
  isZip: boolean
  sizeBytes: number
  downloadedCount: number
  failedCount: number
}

export interface ShareFileResult {
  ok: boolean
  cancelled?: boolean
  errMsg?: string
}

export interface ParsedBackupFile {
  isZip: boolean
  rawJson: string
  mediaCount: number
  zipBytes?: Uint8Array
}

function getUserDataPath(): string {
  const wxGlobal = (globalThis as { wx?: { env?: { USER_DATA_PATH?: string } } }).wx
  return wxGlobal?.env?.USER_DATA_PATH || ''
}

function readLocalFileBytes(filePath: string): Promise<Uint8Array> {
  return new Promise((resolve, reject) => {
    const fs = uni.getFileSystemManager()
    fs.readFile({
      filePath,
      success: (res) => {
        const raw = res.data as unknown
        if (raw instanceof ArrayBuffer || Object.prototype.toString.call(raw) === '[object ArrayBuffer]') {
          resolve(new Uint8Array(raw as ArrayBuffer))
          return
        }
        if (ArrayBuffer.isView(raw)) {
          resolve(new Uint8Array(raw.buffer, raw.byteOffset, raw.byteLength))
          return
        }
        reject(new Error('Failed to read file bytes'))
      },
      fail: (err) => reject(new Error(err.errMsg || 'Failed to read file')),
    })
  })
}

function writeLocalFileBytes(filePath: string, data: ArrayBuffer | string): Promise<void> {
  return new Promise((resolve, reject) => {
    const fs = uni.getFileSystemManager()
    fs.writeFile({
      filePath,
      data,
      encoding: typeof data === 'string' ? 'utf8' : undefined,
      success: () => resolve(),
      fail: (err) => reject(new Error(err.errMsg || 'Failed to write file')),
    })
  })
}

function downloadRemoteMedia(url: string): Promise<{ bytes: Uint8Array; ext: string }> {
  return new Promise((resolve, reject) => {
    uni.downloadFile({
      url,
      timeout: 30000,
      success: async (res) => {
        if (res.statusCode < 200 || res.statusCode >= 300 || !res.tempFilePath) {
          reject(new Error(`HTTP ${res.statusCode}`))
          return
        }
        try {
          const bytes = await readLocalFileBytes(res.tempFilePath)
          const ext = resolveExtension(url)
          resolve({ bytes, ext })
        } catch (err) {
          reject(err)
        }
      },
      fail: (err) => reject(new Error(err.errMsg || 'Download failed')),
    })
  })
}

function resolveExtension(url: string): 'jpg' | 'jpeg' | 'png' | 'webp' | 'mp4' {
  const path = url.split('?')[0].split('#')[0].toLowerCase()
  const ext = path.includes('.') ? path.slice(path.lastIndexOf('.') + 1) : ''
  if (ext === 'jpeg' || ext === 'png' || ext === 'webp' || ext === 'mp4') {
    return ext
  }
  return 'jpg'
}

function collectMediaUrls(data: Record<string, unknown>): string[] {
  const seen = new Set<string>()
  const result: string[] = []

  const addRawMedia = (raw: unknown) => {
    const trimmed = String(raw || '').trim()
    if (!trimmed) return
    const cover = stripLiveFragment(trimmed).trim()
    if ((cover.startsWith('http://') || cover.startsWith('https://')) && !seen.has(cover)) {
      seen.add(cover)
      result.push(cover)
    }
    const live = extractLiveVideoUrl(trimmed)
    if (live && !seen.has(live)) {
      seen.add(live)
      result.push(live)
    }
  }

  const scanArrayField = (collectionKey: string, fieldKey: string) => {
    const arr = data[collectionKey]
    if (!Array.isArray(arr)) return
    for (const item of arr) {
      if (!item || typeof item !== 'object') continue
      const imgs = (item as Record<string, unknown>)[fieldKey]
      if (!Array.isArray(imgs)) continue
      for (const u of imgs) {
        addRawMedia(u)
      }
    }
  }

  scanArrayField('diaries', 'images')
  scanArrayField('diary_comments', 'images')
  scanArrayField('pins', 'images')

  const choreLogs = data.chore_logs
  if (Array.isArray(choreLogs)) {
    for (const item of choreLogs) {
      if (item && typeof item === 'object') {
        addRawMedia((item as Record<string, unknown>).photo)
      }
    }
  }

  return result
}

function rewriteMediaUrls(data: Record<string, unknown>, replacementMap: Record<string, string>) {
  const rewriteSingle = (raw: string): string => {
    const trimmed = raw.trim()
    if (!trimmed) return raw
    const oldCover = stripLiveFragment(trimmed).trim()
    const oldLive = extractLiveVideoUrl(trimmed)
    const newCover = replacementMap[oldCover] || oldCover
    if (oldLive) {
      const newLive = replacementMap[oldLive] || oldLive
      return buildLiveImageUrl(newCover, newLive)
    }
    return newCover
  }

  const rewriteArrayField = (collectionKey: string, fieldKey: string) => {
    const arr = data[collectionKey]
    if (!Array.isArray(arr)) return
    for (const item of arr) {
      if (!item || typeof item !== 'object') continue
      const obj = item as Record<string, unknown>
      const imgs = obj[fieldKey]
      if (!Array.isArray(imgs)) continue
      obj[fieldKey] = imgs.map((u) => rewriteSingle(String(u || '')))
    }
  }

  rewriteArrayField('diaries', 'images')
  rewriteArrayField('diary_comments', 'images')
  rewriteArrayField('pins', 'images')

  const choreLogs = data.chore_logs
  if (Array.isArray(choreLogs)) {
    for (const item of choreLogs) {
      if (!item || typeof item !== 'object') continue
      const obj = item as Record<string, unknown>
      const oldPhoto = String(obj.photo || '')
      if (oldPhoto.trim()) {
        obj.photo = rewriteSingle(oldPhoto)
      }
    }
  }
}

export async function exportBackupToFile(options: {
  includeImages: boolean
  onProgress?: (current: number, total: number) => void
}): Promise<ExportBackupResult> {
  const root = await exportBackup()
  const baseDir = getUserDataPath()
  const stamp = new Date().toISOString().replace(/[:.]/g, '-').slice(0, 19)

  if (!options.includeImages) {
    const jsonStr = JSON.stringify(root, null, 2)
    const fileName = `er-backup-${stamp}.json`
    const filePath = baseDir ? `${baseDir}/${fileName}` : ''
    if (filePath) {
      await writeLocalFileBytes(filePath, jsonStr)
    }
    return {
      filePath,
      fileName,
      jsonStr,
      isZip: false,
      sizeBytes: strToU8(jsonStr).byteLength,
      downloadedCount: 0,
      failedCount: 0,
    }
  }

  const dataObj = (root.data && typeof root.data === 'object' ? root.data : {}) as Record<string, unknown>
  const urls = collectMediaUrls(dataObj)
  const mediaFilesMap: Record<string, string> = {}
  const entries: Zippable = {}
  let downloaded = 0
  let failed = 0

  for (let i = 0; i < urls.length; i++) {
    options.onProgress?.(i + 1, urls.length)
    const url = urls[i]
    try {
      const { bytes, ext } = await downloadRemoteMedia(url)
      if (bytes.length > 0) {
        const entryName = `media/${String(i + 1).padStart(4, '0')}.${ext}`
        entries[entryName] = [bytes, { level: 0 }]
        mediaFilesMap[url] = entryName
        downloaded++
      } else {
        failed++
      }
    } catch {
      failed++
    }
  }

  const rootWithMedia = {
    ...root,
    media_files: mediaFilesMap,
  }
  const jsonStr = JSON.stringify(rootWithMedia, null, 2)
  entries['backup.json'] = [strToU8(jsonStr), { level: 6 }]

  const zipBytes = zipSync(entries)
  const fileName = `er-backup-${stamp}.zip`
  const filePath = baseDir ? `${baseDir}/${fileName}` : ''
  if (filePath) {
    const buffer = zipBytes.buffer.slice(zipBytes.byteOffset, zipBytes.byteOffset + zipBytes.byteLength) as ArrayBuffer
    await writeLocalFileBytes(filePath, buffer)
  }

  return {
    filePath,
    fileName,
    jsonStr,
    isZip: true,
    sizeBytes: zipBytes.byteLength,
    downloadedCount: downloaded,
    failedCount: failed,
  }
}

export function shareLocalBackupFile(filePath: string, fileName: string): Promise<ShareFileResult> {
  return new Promise((resolve) => {
    const wxGlobal = (
      globalThis as {
        wx?: {
          shareFileMessage?: (opts: {
            filePath: string
            fileName?: string
            success?: () => void
            fail?: (err: { errMsg?: string }) => void
          }) => void
        }
      }
    ).wx
    if (!filePath || typeof wxGlobal?.shareFileMessage !== 'function') {
      resolve({ ok: false, errMsg: 'wx.shareFileMessage unavailable' })
      return
    }
    wxGlobal.shareFileMessage({
      filePath,
      fileName,
      success: () => resolve({ ok: true }),
      fail: (err) => {
        const msg = String(err?.errMsg || '')
        resolve({
          ok: false,
          cancelled: /cancel/i.test(msg),
          errMsg: msg,
        })
      },
    })
  })
}

export async function parseBackupFile(filePath: string): Promise<ParsedBackupFile> {
  const bytes = await readLocalFileBytes(filePath)
  const isZip = bytes.length >= 2 && bytes[0] === 0x50 && bytes[1] === 0x4b
  if (!isZip) {
    return {
      isZip: false,
      rawJson: strFromU8(bytes),
      mediaCount: 0,
    }
  }

  const unzipped = unzipSync(bytes)
  const jsonKey = Object.keys(unzipped).find(
    (name) => name === 'backup.json' || name.endsWith('/backup.json')
  )
  if (!jsonKey) {
    throw new Error('backup.json not found in zip')
  }

  const rawJson = strFromU8(unzipped[jsonKey])
  const mediaEntries = Object.keys(unzipped).filter((name) => name.startsWith('media/')).length
  let mapCount = 0
  try {
    const parsed = JSON.parse(rawJson) as { media_files?: Record<string, string> }
    if (parsed.media_files && typeof parsed.media_files === 'object') {
      mapCount = Object.keys(parsed.media_files).length
    }
  } catch {
    // ignore
  }

  return {
    isZip: true,
    rawJson,
    mediaCount: Math.max(mediaEntries, mapCount),
    zipBytes: bytes,
  }
}

export async function prepareZipImportPayload(
  rawJson: string,
  zipBytes: Uint8Array,
  onProgress?: (current: number, total: number) => void
): Promise<Record<string, unknown>> {
  const root = JSON.parse(rawJson) as Record<string, unknown>
  const mediaFiles = root.media_files as Record<string, string> | undefined
  if (!mediaFiles || typeof mediaFiles !== 'object') {
    return root
  }

  const entryToOriginalUrls = new Map<string, string[]>()
  for (const [originalUrl, entryName] of Object.entries(mediaFiles)) {
    if (!entryName) continue
    const list = entryToOriginalUrls.get(entryName) || []
    list.push(originalUrl)
    entryToOriginalUrls.set(entryName, list)
  }

  if (entryToOriginalUrls.size === 0) {
    delete root.media_files
    return root
  }

  const unzipped = unzipSync(zipBytes)
  const entries = Array.from(entryToOriginalUrls.entries())
  const replacementMap: Record<string, string> = {}

  for (let i = 0; i < entries.length; i++) {
    const [entryName, originalUrls] = entries[i]
    const entryBytes = unzipped[entryName]
    if (!entryBytes || entryBytes.length === 0) continue
    onProgress?.(i + 1, entries.length)
    const ext = resolveExtension(entryName)
    const uploaded = await uploadBytes(entryBytes, ext)
    for (const oldUrl of originalUrls) {
      replacementMap[oldUrl] = uploaded.publicUrl
    }
  }

  if (root.data && typeof root.data === 'object' && Object.keys(replacementMap).length > 0) {
    rewriteMediaUrls(root.data as Record<string, unknown>, replacementMap)
  }
  delete root.media_files
  return root
}
