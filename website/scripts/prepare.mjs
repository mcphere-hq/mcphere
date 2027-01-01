import { fileURLToPath } from 'node:url'
import { copyFile, mkdir, readFile, realpath, rm, writeFile } from 'node:fs/promises'
import { resolve } from 'node:path'
import { current, guides, route, versions } from './guides.mjs'

const out = resolve('.generated')
if (fileURLToPath(new URL('../', import.meta.url)) !== process.cwd() + '/') {
  throw new Error('Run from website/')
}
const docs = await realpath('../docs')
const pages = new Map()
function add(path, text) {
  if (pages.has(path)) throw new Error('Duplicate route ' + path)
  pages.set(path, text)
}
function landing(lang, prefix) {
  const title = lang === 'ru' ? 'Документация' : 'Documentation'
  return `---
layout: page
sidebar: false
title: ${title}
---
<script setup>
import Portal from '${prefix}.vitepress/Portal.vue'
</script>

<Portal lang="${lang}" />
`
}
async function prepareGuide(lang, version) {
  const archived = version !== current
  const root = archived ? resolve('archive', version) : docs
  const ru = lang === 'ru'
  function addTopic(topic, text) {
    const other = archived ? current : '0.1'
    const label = archived ? (ru ? 'Открыть актуальную версию' : 'View current version')
      : (ru ? 'Архив' : 'Archive')
    const link = '[' + label + ' ' + other + '](' + route(lang, topic, other) + ')'
    const note = archived ? ' (' + version + ')\n\n> ' + (ru ? 'Архив' : 'Archive') + ' · ' + link : ''
    add(route(lang, topic, version), archived ? text.replace(/^# .+/, '$&' + note) : text + '\n' + link + '\n')
  }
  const links = []
  for (const guide of guides) {
    if (!/^(common|oss)\/[a-z0-9-]+$/.test(guide.source)) throw new Error(guide.source)
    const source = resolve(root, lang, guide.source + '.md')
    if (await realpath(source) !== source) throw new Error('Unexpected input ' + source)
    const content = await readFile(source, 'utf8')
    const topic = guide.source.split('/')[1]
    const destination = route(lang, topic, version)
    addTopic(topic, content)
    links.push('- [' + guide[lang] + '](' + destination + ')')
  }
  const heading = lang === 'ru' ? 'Руководство MCPHere' : 'MCPHere guide'
  const intro = lang === 'ru' ? 'Начните с локальной установки и выберите профиль без права записи.' :
    'Start locally and find a connection profile without write access.'
  addTopic('', '# ' + heading + '\n\n' + intro + '\n\n' + links.join('\n') + '\n')
}
for (const lang of ['ru', 'en']) {
  for (const version of versions) await prepareGuide(lang, version)
  add('/' + lang + '/', landing(lang, '../../'))
}
add('/', landing('en', '../'))
await rm(out, { recursive: true, force: true })
await mkdir(out + '/public', { recursive: true })
for (const card of ['docs-en.png', 'docs-ru.png']) {
  const source = resolve('cards', card)
  if (await realpath(source) !== source) throw new Error('Unexpected input ' + source)
  await copyFile(source, out + '/public/' + card)
}
for (const icon of ['mark.svg', 'favicon.ico', 'apple-touch-icon.png']) {
  const source = resolve('../src/main/resources/static', icon)
  if (await realpath(source) !== source) throw new Error('Unexpected input ' + source)
  await copyFile(source, out + '/public/' + icon)
}
for (const [path, content] of pages) {
  await mkdir(out + path, { recursive: true })
  await writeFile(out + path + 'index.md', content)
}
await mkdir(out + '/.vitepress/theme', { recursive: true })
await writeFile(out + '/.vitepress/theme/index.js',
  "export { default } from '../../../.vitepress/theme.js'\n")
await writeFile(out + '/.vitepress/config.mjs', "export { default } from '../../.vitepress/config.mjs'\n")
