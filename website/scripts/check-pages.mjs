import assert from 'node:assert/strict'
import { createHash } from 'node:crypto'
import { lstat, readFile, readdir } from 'node:fs/promises'
import { join } from 'node:path'
import { guides, route } from './guides.mjs'

// Only the root build is eligible for the custom domain.
const root = '.generated/.vitepress/dist'
const locales = ['en', 'ru']
const topics = guides.map(g => g.source.split('/')[1])
const routes = ['/', ...locales.flatMap(lang => [
  '/' + lang + '/', route(lang), ...topics.map(topic => route(lang, topic))
])]
const expected = new Set(['mark.svg', 'favicon.ico', 'apple-touch-icon.png',
  'docs-en.png', 'docs-ru.png', '404.html', 'hashmap.json', 'vp-icons.css',
  ...routes.map(path => path.slice(1) + 'index.html')])
const digest = createHash('sha256')
const indexes = new Set(['root', ...locales])

async function inspect(dir) {
  assert((await lstat(join(root, dir))).isDirectory(), dir)
  for (const name of (await readdir(join(root, dir))).sort()) {
    const path = join(dir, name)
    const file = join(root, path)
    const stat = await lstat(file)
    if (stat.isDirectory()) {
      await inspect(path)
      continue
    }
    assert(stat.isFile() && stat.nlink === 1 && stat.size > 0, path)
    assert(expected.delete(path) || /^assets\/(chunks\/)?[\w@.-]+\.(css|js|woff2)$/.test(path), path)
    const data = await readFile(file)
    digest.update(path + '\0').update(createHash('sha256').update(data).digest())
    if (name.startsWith('@localSearchIndex')) {
      const lang = name.split('.')[0].slice('@localSearchIndex'.length)
      assert(indexes.delete(lang), name)
      const content = data.toString()
      const ids = JSON.parse(content.match(/"documentIds":(\{[^}]*\})/)[1])
      const urls = Object.values(ids).map(id => id.split('#')[0])
      const allowed = lang === 'root' ? [] : [route(lang), ...topics.map(t => route(lang, t))]
      assert.deepEqual(new Set(urls), new Set(allowed), name)
    }
  }
}
await inspect('')
assert.equal(expected.size, 0, [...expected].join(', '))
assert.equal(indexes.size, 0, [...indexes].join(', '))
console.log(digest.digest('hex'))
