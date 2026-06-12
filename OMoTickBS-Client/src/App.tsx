import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { RouterProvider } from 'react-router-dom'
import { ConfigProvider } from 'antd'
import { router } from '@/router/routes.config'
import { MediaPreviewProvider } from '@/components/ui/MediaPreviewProvider'
import './App.css'

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 1,
      staleTime: 1000 * 60, // 1 minute
      refetchOnWindowFocus: false
    }
  }
})

function App() {
  return (
    <ConfigProvider>
      <QueryClientProvider client={queryClient}>
        <MediaPreviewProvider>
          <RouterProvider router={router} />
        </MediaPreviewProvider>
      </QueryClientProvider>
    </ConfigProvider>
  )
}

export default App
