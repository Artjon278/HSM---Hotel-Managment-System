import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  plugins: [react()],
  server: {
    // The browser sees one address, so the session cookie works as in production.
    proxy: { '/api': 'http://localhost:8080' },
  },
})
