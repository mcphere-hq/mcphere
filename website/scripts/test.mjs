import assert from 'node:assert/strict'
import { chromium } from 'playwright'
import { start } from './preview.mjs'
import { guides, route } from './guides.mjs'

const server = await start(0)
const url = 'http://127.0.0.1:' + server.httpServer.address().port + (process.env.DOCS_BASE || '/')
let browser
try {
  browser = await chromium.launch()
  const failures = []
  for (const width of [1440, 390]) {
    const page = await browser.newPage({ viewport: { width, height: 850 } })
    page.setDefaultTimeout(5000)
    page.on('pageerror', e => failures.push(e.message))
    page.on('response', r => { if (r.status() >= 400) failures.push(r.url()) })
    for (const lang of ['ru', 'en']) {
      const home = url + route(lang).slice(1)
      for (const guide of guides) {
        await page.goto(home)
        await page.locator('.vp-doc').getByRole('link', { name: guide[lang], exact: true }).click()
        await page.waitForURL(home + guide.source.split('/')[1] + '/')
        const expected = { installation: 'scripts/build-demo.sh', search: 'documents.write', mcp: 'search_servers' }
        await page.locator('.vp-doc').getByText(expected[guide.source.split('/')[1]], { exact: false }).first().waitFor()
        assert.equal(await page.locator('html').getAttribute('lang'), lang)
        assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth))
      }
      assert.match(await page.locator('.vp-doc').innerText(), /search_servers/)
    }
    if (width === 1440) {
      await page.locator('.VPNavBarTranslations').hover()
      await page.locator('.VPNavBarTranslations').getByText('Русский').click()
      await page.waitForURL(url + 'ru/oss/0.1/mcp/')
      await page.keyboard.press('Control+k')
      await page.locator('#localsearch-input').fill('documents.write')
      await page.locator('.VPLocalSearchBox a[href*="/ru/oss/0.1/search/"]').first().waitFor()
    }
    await page.close()
  }
  assert.deepEqual(failures, [])
  assert.equal((await fetch(url + 'missing/')).status, 404)
  console.log('Passed: EN/RU, 1440/390, navigation, language switch, search, 404')
} finally {
  await browser?.close()
  server.httpServer.close()
}
