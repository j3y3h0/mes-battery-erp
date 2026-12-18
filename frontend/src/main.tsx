import { QueryCache, QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { RouterProvider } from 'react-router'
import { LoadingBar } from './components/feedback/LoadingBar'
import { ToastHost } from './components/feedback/ToastHost'
import { toast } from './components/feedback/toast'
import './index.css'
import { router } from './routes/router'

const queryClient = new QueryClient({
  queryCache: new QueryCache({
    onError: (error) => toast.error(error instanceof Error ? error.message : '요청에 실패했습니다.'),
  }),
  defaultOptions: {
    queries: { retry: 1, refetchOnWindowFocus: false },
  },
})

async function enableMocking() {
  if (import.meta.env.VITE_USE_MOCK !== 'true') return
  const { worker } = await import('./mocks/browser')
  await worker.start({ onUnhandledFrame: 'bypass' })
}

enableMocking().then(() => {
  createRoot(document.getElementById('root')!).render(
    <StrictMode>
      <QueryClientProvider client={queryClient}>
        <LoadingBar />
        <ToastHost />
        <RouterProvider router={router} />
      </QueryClientProvider>
    </StrictMode>,
  )
})
