/**
 * Định dạng chuỗi ngày (ISO string) thành định dạng ngày Việt Nam (dd/mm/yyyy).
 * Trả về '-' nếu chuỗi ngày không hợp lệ hoặc rỗng.
 */
export function formatDate(dateStr?: string | null): string {
  if (!dateStr) return ''
  try {
    const d = new Date(dateStr)
    if (isNaN(d.getTime())) return String(dateStr)
    return d.toLocaleDateString('vi-VN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit'
    })
  } catch {
    return String(dateStr)
  }
}
