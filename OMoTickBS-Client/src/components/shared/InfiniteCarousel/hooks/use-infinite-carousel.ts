import { useRef, useState, useEffect, useCallback } from 'react'

interface UseInfiniteCarouselOptions {
  itemsCount: number
  itemWidth: number
  gap: number
}

/**
 * Custom hook quản lý logic cho Infinite Carousel.
 * Xử lý việc nhân bản item, tính toán khoảng cách cuộn và thao tác kéo thả (drag).
 */
export function useInfiniteCarousel({
  itemsCount,
  itemWidth,
  gap
}: UseInfiniteCarouselOptions) {
  const containerRef = useRef<HTMLDivElement>(null)

  // Trạng thái kiểm soát quá trình kéo chuột
  const [isDragging, setIsDragging] = useState(false)
  const [startX, setStartX] = useState(0)
  const [scrollLeftState, setScrollLeftState] = useState(0)
  const [isMoved, setIsMoved] = useState(false)

  // Chiều rộng của 1 mảng dữ liệu gốc (bao gồm cả khoảng cách gap)
  const singleSetWidth = itemsCount * (itemWidth + gap)

  /**
   * Thiết lập vị trí cuộn ban đầu nằm ở [Set 2]
   */
  useEffect(() => {
    if (containerRef.current) {
      containerRef.current.scrollLeft = singleSetWidth
    }
  }, [singleSetWidth])

  /**
   * Xử lý sự kiện khi phần tử được cuộn (scroll).
   * Kiểm tra nếu người dùng cuộn đến ranh giới của Set 1 hoặc Set 3 thì sẽ reset vị trí về Set 2.
   */
  const handleScroll = useCallback(() => {
    if (!containerRef.current) return
    const currentScrollLeft = containerRef.current.scrollLeft

    // Khi cuộn chạm mốc bắt đầu của Set 1 -> Dịch chuyển mượt về Set 2
    if (currentScrollLeft <= 0) {
      containerRef.current.scrollLeft = currentScrollLeft + singleSetWidth
    }
    // Khi cuộn chạm mốc bắt đầu của Set 3 -> Dịch chuyển mượt về Set 2
    else if (currentScrollLeft >= singleSetWidth * 2) {
      containerRef.current.scrollLeft = currentScrollLeft - singleSetWidth
    }
  }, [singleSetWidth])

  /**
   * Bắt đầu sự kiện kéo khi nhấn chuột (Pointer Down)
   */
  const handlePointerDown = useCallback((e: React.PointerEvent) => {
    if (!containerRef.current) return
    setIsDragging(true)
    setIsMoved(false)
    setStartX(e.pageX - containerRef.current.offsetLeft)
    setScrollLeftState(containerRef.current.scrollLeft)

    // Tắt chế độ bắt điểm cuộn mượt (scroll-snap) để tránh giật lag khi kéo
    containerRef.current.style.cursor = 'grabbing'
    containerRef.current.style.scrollBehavior = 'auto'
    containerRef.current.style.scrollSnapType = 'none'
  }, [])

  /**
   * Kết thúc sự kiện kéo khi nhả chuột hoặc di chuột ra ngoài vùng Carousel
   */
  const handlePointerUpOrLeave = useCallback(() => {
    if (!isDragging) return
    setIsDragging(false)

    if (containerRef.current) {
      containerRef.current.style.cursor = 'grab'
      // Bật lại chế độ bắt điểm cuộn khi đã nhả chuột
      containerRef.current.style.scrollSnapType = 'x mandatory'
    }
  }, [isDragging])

  /**
   * Cập nhật vị trí cuộn khi người dùng đang giữ và di chuyển chuột
   */
  const handlePointerMove = useCallback(
    (e: React.PointerEvent) => {
      if (!isDragging || !containerRef.current) return

      const x = e.pageX - containerRef.current.offsetLeft
      const walk = (x - startX) * 2 // Nhân hệ số 2 để cuộn nhanh hơn khi kéo chuột

      if (Math.abs(walk) > 5) {
        setIsMoved(true)
      }

      containerRef.current.scrollLeft = scrollLeftState - walk
    },
    [isDragging, scrollLeftState, startX]
  )

  /**
   * Chặn sự kiện click nếu người dùng vừa thực hiện thao tác kéo thả.
   */
  const handleDragClickPrevent = useCallback(
    (e: React.MouseEvent) => {
      if (isMoved) {
        e.stopPropagation()
        e.preventDefault()
      }
    },
    [isMoved]
  )

  return {
    containerRef,
    handleScroll,
    handlePointerDown,
    handlePointerUpOrLeave,
    handlePointerMove,
    handleDragClickPrevent
  }
}
