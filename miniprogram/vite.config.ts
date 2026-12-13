import fs from 'node:fs'
import path from 'node:path'
import { defineConfig, loadEnv, type Plugin } from 'vite'
import uni from '@dcloudio/vite-plugin-uni'

function injectWxAppIdPlugin(wxAppId: string): Plugin {
  let outDir = ''
  return {
    name: 'inject-wx-appid',
    enforce: 'post',
    configResolved(config) {
      outDir = config.build.outDir
    },
    generateBundle(_, bundle) {
      if (!wxAppId) return
      const asset = bundle['project.config.json']
      if (!asset || asset.type !== 'asset') return
      try {
        const raw = typeof asset.source === 'string' ? asset.source : Buffer.from(asset.source).toString('utf-8')
        const cfg = JSON.parse(raw)
        cfg.appid = wxAppId
        asset.source = JSON.stringify(cfg, null, 2)
      } catch {
        // Ignore malformed project.config.json
      }
    },
    closeBundle() {
      if (!wxAppId) return
      const targetDir = process.env.UNI_OUTPUT_DIR || outDir
      if (!targetDir) return
      const cfgPath = path.resolve(targetDir, 'project.config.json')
      if (!fs.existsSync(cfgPath)) return
      try {
        const cfg = JSON.parse(fs.readFileSync(cfgPath, 'utf-8'))
        if (cfg.appid !== wxAppId) {
          cfg.appid = wxAppId
          fs.writeFileSync(cfgPath, JSON.stringify(cfg, null, 2), 'utf-8')
        }
      } catch {
        // Ignore malformed project.config.json
      }
    },
  }
}

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), 'VITE_')
  const wxAppId = (env.VITE_WX_APP_ID || '').trim()

  return {
    plugins: [uni(), injectWxAppIdPlugin(wxAppId)],
    build: {
      target: 'es6',
    },
  }
})
