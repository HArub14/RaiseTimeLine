import { axiosInstance } from './axiosInstance'

interface PresignResponse {
  uploadUrl: string
  imageUrl: string
}

export async function getPresignedUrl(
  file: File,
  folder: 'posts' | 'avatars'
): Promise<PresignResponse> {
  const res = await axiosInstance.post<PresignResponse>('/upload/presign', {
    fileName: file.name,
    contentType: file.type,
    folder,
  })
  return res.data
}

export async function uploadToS3(uploadUrl: string, file: File): Promise<void> {
  await fetch(uploadUrl, {
    method: 'PUT',
    headers: { 'Content-Type': file.type },
    body: file,
  })
}
