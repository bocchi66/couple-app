import { ApiError, http } from './http'
import type { UploadedImage, UploadSignResponse } from '@/types/api'

function resolveExt(filePath: string): 'jpg' | 'jpeg' | 'png' | 'webp' {
  const cleanPath = filePath.split('?')[0].toLowerCase()
  const dotIdx = cleanPath.lastIndexOf('.')
  const ext = dotIdx >= 0 ? cleanPath.slice(dotIdx + 1) : 'jpg'
  if (ext === 'png' || ext === 'webp' || ext === 'jpeg' || ext === 'jpg') {
    return ext
  }
  return 'jpg'
}

function readFileAsArrayBuffer(filePath: string): Promise<ArrayBuffer> {
  return new Promise((resolve, reject) => {
    const fs = uni.getFileSystemManager()
    fs.readFile({
      filePath,
      success: (res) => {
        const raw = res.data as unknown
        if (
          raw instanceof ArrayBuffer ||
          Object.prototype.toString.call(raw) === '[object ArrayBuffer]' ||
          (raw && typeof (raw as ArrayBuffer).byteLength === 'number' && !ArrayBuffer.isView(raw))
        ) {
          resolve(raw as ArrayBuffer)
          return
        }
        if (ArrayBuffer.isView(raw)) {
          resolve(raw.buffer.slice(raw.byteOffset, raw.byteOffset + raw.byteLength) as ArrayBuffer)
          return
        }
        reject(new ApiError(0, '读取本地图片二进制数据失败'))
      },
      fail: (err) => {
        reject(new ApiError(0, err.errMsg || '读取本地图片失败'))
      },
    })
  })
}

function putToPresignedUrl(
  uploadUrl: string,
  contentType: string,
  data: ArrayBuffer
): Promise<void> {
  return new Promise((resolve, reject) => {
    uni.request({
      url: uploadUrl,
      method: 'PUT',
      header: {
        'Content-Type': contentType,
      },
      data,
      timeout: 30000,
      success: (res) => {
        if (res.statusCode >= 200 && res.statusCode < 300) {
          resolve()
          return
        }
        reject(new ApiError(res.statusCode, `对象存储上传失败 (${res.statusCode})`))
      },
      fail: (err) => {
        reject(new ApiError(0, err.errMsg || '直传对象存储网络失败'))
      },
    })
  })
}

export async function uploadImage(filePath: string): Promise<UploadedImage> {
  const ext = resolveExt(filePath)
  const sign = await http.post<UploadSignResponse>('/api/upload/sign', { ext })
  const buffer = await readFileAsArrayBuffer(filePath)
  await putToPresignedUrl(sign.upload_url, sign.content_type, buffer)
  return {
    key: sign.key,
    publicUrl: sign.public_url,
  }
}
