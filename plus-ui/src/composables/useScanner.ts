import { onMounted, onBeforeUnmount, ref } from 'vue'

export function useScanner(onScan: (code: string) => void, options?: { scanInterval?: number; enabled?: () => boolean }) {
  const enabled = ref(options?.enabled?.() ?? true)
  let buffer = ''
  let timer: any = null
  const scanInterval = options?.scanInterval ?? 30

  function handleKeydown(e: KeyboardEvent) {
    if (!enabled.value) return
    const target = e.target as HTMLElement
    if (target && (target.tagName === 'INPUT' || target.tagName === 'TEXTAREA')) return

    if (e.key === 'Enter') {
      if (buffer.length >= 3) {
        onScan(buffer.trim())
      }
      buffer = ''
      return
    }

    if (e.key.length === 1) {
      buffer += e.key
      if (timer) clearTimeout(timer)
      timer = setTimeout(() => { buffer = '' }, scanInterval)
    }
  }

  onMounted(() => { window.addEventListener('keydown', handleKeydown) })
  onBeforeUnmount(() => { window.removeEventListener('keydown', handleKeydown); if (timer) clearTimeout(timer) })

  function setEnabled(v: boolean) { enabled.value = v }
  return { setEnabled }
}