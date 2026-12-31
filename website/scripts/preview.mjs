import { preview } from 'vite'
import { pathToFileURL } from 'node:url'

export async function start(port) {
  return preview({
    configFile: false,
    appType: 'mpa',
    base: process.env.DOCS_BASE || '/',
    build: { outDir: '.generated/.vitepress/dist' },
    preview: { host: '127.0.0.1', port, strictPort: true }
  })
}

if (import.meta.url === pathToFileURL(process.argv[1]).href) {
  const server = await start(Number(process.env.PORT || 4173))
  server.printUrls()
}
