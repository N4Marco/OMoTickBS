import { useQuery } from '@tanstack/react-query'
import { getMyBrands } from '@/api/brand.api'
import { QUERY_KEYS } from '@/constants/query-keys.constants'

/**
 * Hook lấy danh sách trạng thái hồ sơ thương hiệu đã nộp.
 */
export const useBrandOnboardingStatus = () => {
  return useQuery({
    queryKey: QUERY_KEYS.brands.my({ page: 0, size: 100 }),
    queryFn: () => getMyBrands(0, 100)
  })
}
