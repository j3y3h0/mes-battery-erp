import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')

  return {
    plugins: [react()],
    server: {
      port: 5173,
      // 백엔드(Spring Boot)로 API 요청을 넘긴다. CORS 설정 없이 개발 가능.
      // 백엔드 포트를 바꿨다면 frontend/.env.local 에 VITE_API_TARGET 지정
      proxy: {
        '/api': env.VITE_API_TARGET || 'http://localhost:8080',
      },
    },
  }
})
