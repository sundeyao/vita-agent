import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        // 直接管道转发响应，禁用上游压缩以逐帧送达。
        headers: { 'accept-encoding': 'identity' },
      },
    },
  },
})
