import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    // 백엔드(Spring Boot, 8080)로 API 요청을 넘긴다. CORS 설정 없이 개발 가능.
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
