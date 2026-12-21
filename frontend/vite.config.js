import process from 'node:process'
import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'
import tailwindcss from '@tailwindcss/vite'

const DEFAULT_SITE_URL = 'https://krishi-nova-ai.vercel.app'

function socialMetaUrlPlugin(rawSiteUrl) {
  const siteUrl = (rawSiteUrl || '').trim().replace(/\/+$/, '')
  return {
    name: 'krishinova-social-meta-url',
    transformIndexHtml(html) {
      if (!siteUrl || siteUrl === DEFAULT_SITE_URL) {
        return html
      }
      return html.replaceAll(DEFAULT_SITE_URL, siteUrl)
    },
  }
}

// https://vite.dev/config/
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  return {
    plugins: [react(), tailwindcss(), socialMetaUrlPlugin(env.VITE_SITE_URL)],
  }
})
