import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  build: {
    // three.js makes the map code about 1.3 MB. That's expected: it's downloaded once, then cached.
    chunkSizeWarningLimit: 1600,
  },
  server: {
    // While developing, pass API calls and live connections through to the Java server on 8080
    proxy: {
      '/api': 'http://localhost:8080',
      '/ws': { target: 'ws://localhost:8080', ws: true },
    },
  },
})
