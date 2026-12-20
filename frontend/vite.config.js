import process from 'node:process'
import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'
import tailwindcss from '@tailwindcss/vite'

function socialMetaUrlPlugin(rawSiteUrl) {
  const siteUrl = (rawSiteUrl || '').trim().replace(/\/+$/, '')
  return {
    name: 'krishinova-social-meta-url',
    transformIndexHtml(html) {
      if (!siteUrl) {
        return html
      }
      const absoluteImage = `${siteUrl}/krishinova-social-preview.png`
      let updated = html.replaceAll('content="/krishinova-social-preview.png"', `content="${absoluteImage}"`)
      if (!updated.includes('property="og:url"')) {
        updated = updated.replace(
          '    <meta property="og:type"',
          `    <meta property="og:url" content="${siteUrl}/" />\n    <meta property="og:type"`
        )
      }
      return updated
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
