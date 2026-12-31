import test from 'node:test'
import assert from 'node:assert/strict'
import { cp, mkdtemp, readdir, readFile, rm, symlink, writeFile } from 'node:fs/promises'
import { tmpdir } from 'node:os'
import { join, resolve } from 'node:path'
import { spawnSync } from 'node:child_process'

test('Pages accepts only the expected root site and locale indexes', async t => {
  const cwd = await mkdtemp(join(tmpdir(), 'mcphere-pages-'))
  t.after(() => rm(cwd, { recursive: true, force: true }))
  const dist = '.generated/.vitepress/dist'
  const copy = join(cwd, dist)
  await cp(dist, copy, { recursive: true })
  const check = () => spawnSync(process.execPath, [resolve('scripts/check-pages.mjs')], { cwd, encoding: 'utf8' })
  const baseline = check()
  assert.equal(baseline.status, 0, baseline.stderr)
  assert.match(baseline.stdout.trim(), /^[a-f0-9]{64}$/)

  const extra = join(copy, 'unlisted.html')
  await writeFile(extra, 'unlisted')
  assert.notEqual(check().status, 0)
  await rm(extra)
  const link = join(copy, 'assets', 'extra.js')
  await symlink('../index.html', link)
  assert.notEqual(check().status, 0)
  await rm(link)

  const chunks = join(copy, 'assets', 'chunks')
  const index = join(chunks, (await readdir(chunks)).find(name => name.startsWith('@localSearchIndexen.')))
  const source = await readFile(index, 'utf8')
  await writeFile(index, source.replace('/en/', '/ru/'))
  assert.notEqual(check().status, 0)
  await writeFile(index, source)
  assert.equal(check().stdout, baseline.stdout)
  await rm(join(copy, 'ru/index.html'))
  assert.notEqual(check().status, 0)
})
