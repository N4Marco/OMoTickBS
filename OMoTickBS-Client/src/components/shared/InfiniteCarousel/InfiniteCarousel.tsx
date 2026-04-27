import React from 'react'
import { useInfiniteCarousel } from './hooks/use-infinite-carousel'

interface InfiniteCarouselProps {
  /** Danh sách các React Node sẽ được render trong Carousel */
  items: React.ReactNode[]
  /** Chiều rộng cố định của mỗi phần tử (pixel) */
  itemWidth: number
  /** Khoảng cách giữa các phần tử (pixel) */
  gap: number
}

/**
 * Component hiển thị danh sách kéo trượt ngang lặp vô hạn (Infinite Carousel).
 * Hỗ trợ kéo thả bằng chuột (Drag & Drop) và cảm ứng, tự động loop lại khi kéo đến hai đầu.
 */
export function InfiniteCarousel({
  items,
  itemWidth,
  gap
}: InfiniteCarouselProps) {
  const {
    containerRef,
    handleScroll,
    handlePointerDown,
    handlePointerUpOrLeave,
    handlePointerMove,
    handleDragClickPrevent
  } = useInfiniteCarousel({
    itemsCount: items.length,
    itemWidth,
    gap
  })

  /**
   * Thủ thuật Infinite Scroll cơ bản:
   * Nhân bản danh sách items lên 3 lần [Set 1] [Set 2] [Set 3]
   */
  const itemsTriple = [...items, ...items, ...items]

  return (
    <div
      ref={containerRef}
      className='flex overflow-x-auto cursor-grab touch-pan-x [&::-webkit-scrollbar]:hidden'
      style={{ gap: `${gap}px` }}
      onScroll={handleScroll}
      onPointerDown={handlePointerDown}
      onPointerUp={handlePointerUpOrLeave}
      onPointerLeave={handlePointerUpOrLeave}
      onPointerMove={handlePointerMove}
      onClickCapture={handleDragClickPrevent}
    >
      {itemsTriple.map((item, index) => (
        <div
          key={index}
          className='shrink-0 snap-center select-none'
          style={{ width: `${itemWidth}px` }}
        >
          {item}
        </div>
      ))}
    </div>
  )
}
