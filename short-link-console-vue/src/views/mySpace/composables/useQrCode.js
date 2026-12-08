import { onBeforeUnmount, ref } from 'vue'
import { ElMessage } from 'element-plus'

export function useQrCode({ api, normalizeUrl }) {
  const qrCodeDrawer = ref(false)
  const qrCodeOssUrl = ref('')
  const qrCodeLoading = ref(false)
  const qrTarget = ref(null)
  let qrCodeObjectUrl = ''

  const releaseQrCodeObjectUrl = () => {
    if (!qrCodeObjectUrl) return
    URL.revokeObjectURL(qrCodeObjectUrl)
    qrCodeObjectUrl = ''
  }

  const closeQrCode = () => {
    qrCodeDrawer.value = false
    qrCodeOssUrl.value = ''
    qrTarget.value = null
    releaseQrCodeObjectUrl()
  }

  const showQrCode = async (row) => {
    qrCodeLoading.value = true
    releaseQrCodeObjectUrl()
    qrCodeOssUrl.value = ''
    qrTarget.value = {
      describe: row?.describe || '',
      fullShortUrl: normalizeUrl(row?.fullShortUrl)
    }
    qrCodeDrawer.value = true
    try {
      const url = normalizeUrl(row.fullShortUrl)
      const res = await api.smallLinkPage.generateQrCode({ url, width: 300, height: 300 })
      if (!res?.data?.success) {
        ElMessage.error(res?.data?.message || '生成二维码失败')
        return
      }
      const previewUrl = res.data.data?.url
      const objectKey = new URL(previewUrl, window.location.origin).searchParams.get('objectKey')
      const previewRes = await api.smallLinkPage.previewQrCode({ objectKey })
      qrCodeObjectUrl = URL.createObjectURL(previewRes.data)
      qrCodeOssUrl.value = qrCodeObjectUrl
    } catch {
      ElMessage.error('生成二维码失败')
    } finally {
      qrCodeLoading.value = false
    }
  }

  const downloadQrCode = () => {
    if (!qrCodeOssUrl.value) return
    const a = document.createElement('a')
    a.href = qrCodeOssUrl.value
    a.download = '二维码.png'
    a.target = '_blank'
    a.click()
    ElMessage.success('二维码已下载')
  }

  onBeforeUnmount(releaseQrCodeObjectUrl)

  return {
    qrCodeDrawer,
    qrCodeOssUrl,
    qrCodeLoading,
    qrTarget,
    showQrCode,
    closeQrCode,
    downloadQrCode
  }
}
