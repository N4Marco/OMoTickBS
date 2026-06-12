import { useEffect, useRef } from 'react'

export function useResizeObserver(
  callback: (entry: ResizeObserverEntry) => void
) {
  const ref = useRef<HTMLDivElement | null>(null)

  useEffect(() => {
    const element = ref.current
    if (!element) return

    const observer = new ResizeObserver((entries) => {
      if (!entries.length) return
      callback(entries[0])
    })

    observer.observe(element)

    return () => {
      observer.unobserve(element)
      observer.disconnect()
    }
  }, [callback])

  return ref
}
