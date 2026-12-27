import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import {defineConfig} from 'vitest/config'
export default defineConfig({plugins:[react(),tailwindcss()],server:{proxy:{'/api':process.env.API_TARGET||'http://localhost:8080'}},test:{environment:'jsdom'},build:{chunkSizeWarningLimit:2500}})
