import { testSocial } from './test-social.mjs'
import assert from 'node:assert/strict'
import { chromium } from 'playwright'
import { start } from './preview.mjs'
import { current, guides, route, versionLink } from './guides.mjs'

const server = await start(0)
const url = 'http://127.0.0.1:' + server.httpServer.address().port + (process.env.DOCS_BASE || '/')
let browser
try {
  // Headless Chromium hides scrollbars by default, masking layout shifts.
  browser = await chromium.launch({
    ignoreDefaultArgs: ['--hide-scrollbars'],
    args: ['--disable-features=OverlayScrollbar']
  })
  const desktop = await browser.newPage({ viewport: { width: 1512, height: 850 } })
  const positions = () => desktop.evaluate(async () => {
    await document.fonts.ready
    return ['.VPNavBarTitle img', '.VPNavBarSearch', '.vp-doc h1'].map(
      selector => document.querySelector(selector).getBoundingClientRect().left)
  })
  for (const lang of ['ru', 'en']) {
    await desktop.goto(url + route(lang).slice(1))
    const before = await positions()
    await desktop.locator('.vp-doc a[href$="/installation/"]').click()
    await desktop.waitForURL(url + route(lang, 'installation').slice(1))
    await desktop.locator('.vp-doc pre').first().waitFor()
    assert.deepEqual(await positions(), before, lang + ' guide navigation shifted horizontally')
  }
  await browser.close()
  browser = await chromium.launch()
  await testSocial(browser, url)
  const failures = []
  for (const width of [1440, 390]) {
    const page = await browser.newPage({ viewport: { width, height: 850 } })
    page.setDefaultTimeout(5000)
    page.on('pageerror', e => failures.push(e.message))
    page.on('response', r => { if (r.status() >= 400) failures.push(r.url()) })
    await page.goto(url)
    const icons = await page.locator('link[rel="icon"],link[rel="apple-touch-icon"]').evaluateAll(
      links => links.map(link => link.href))
    assert.deepEqual(icons, ['favicon.ico', 'mark.svg', 'apple-touch-icon.png'].map(file => url + file))
    for (const icon of icons) assert.equal((await fetch(icon)).status, 200)
    await page.locator('.portal a[lang="ru"]').click()
    await page.waitForURL(url + 'ru/')
    for (const lang of ['ru', 'en']) {
      await page.goto(url + lang + '/changelog/')
      assert.equal(await page.locator('.guide-version').count(), 0)
      assert.equal((await page.locator('.vp-doc h1').innerText()).replace(/\u200b/g,'').trim(),
        lang === 'ru' ? 'История изменений' : 'Changelog')
      assert.match(await page.locator('.vp-doc').innerText(), /Unreleased[\s\S]*0\.3\.0[\s\S]*0\.2\.0[\s\S]*0\.1\.0/)
      assert(await page.locator('.vp-doc a[href*="blob/main/docs/"]').count() > 0)
      assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth))
      if (width === 1440) await page.locator('.VPDocAsideOutline a').filter({hasText:'0.2.0'}).waitFor()
      const landing = url + lang + '/'
      await page.goto(landing)
      assert.deepEqual(await page.locator('.footer-contacts a').evaluateAll(links => links.map(a => [a.textContent, a.href])),
        ['hello', 'support', 'security'].map(name => [name+'@mcphere.ru', 'mailto:'+name+'@mcphere.ru']))
      assert.deepEqual(await page.locator('.footer-legal a').allTextContents(),
        ['© 2027 MCPHere', 'Apache License 2.0', lang === 'ru' ? 'Безопасность' : 'Security'])
      const portal = page.locator('.portal')
      const filter = portal.getByRole('switch')
      await filter.focus()
      await page.keyboard.press('Space')
      await portal.locator('.reason').waitFor()
      assert.equal(await portal.locator('.profile').count(), 1)
      assert.equal(await portal.locator('code').innerText(), 'documents.read')
      await filter.click()
      await portal.locator('.write').waitFor()
      assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth))
      assert.deepEqual(await portal.locator('nav a').evaluateAll(links => links.map(a => a.href)),
        guides.map(g => url + route(lang, g.source.split('/')[1]).slice(1)))
      await portal.locator('.start').click()
      await page.waitForURL(url + route(lang, 'installation').slice(1))
      await page.locator('.VPNavBarTitle a').click()
      await page.waitForURL(landing)
      const home = url + route(lang).slice(1)
      for (const guide of guides) {
        await page.goto(home)
        await page.locator('.vp-doc').getByRole('link', { name: guide[lang], exact: true }).click()
        await page.waitForURL(home + guide.source.split('/')[1] + '/')
        const expected = { installation: 'scripts/build-demo.sh', search: 'documents.write', mcp: 'search_servers', registry: 'MCPHERE_REGISTRY_ENABLED' }
        await page.locator('.vp-doc').getByText(expected[guide.source.split('/')[1]], { exact: false }).first().waitFor()
        assert.equal(await page.locator('html').getAttribute('lang'), lang)
        assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth))
      }
      assert.match(await page.locator('.vp-doc').innerText(), /search_servers/)
    }
    async function switchVersion(target, lang = 'en', topic = 'mcp') {
      if (width === 390) await page.locator('.VPNavBarHamburger').click()
      const menu = page.locator('.guide-version:visible')
      const toggle = menu.locator('button')
      await toggle.press('Enter')
      await menu.locator('.choices').waitFor()
      await toggle.press('Escape')
      await menu.locator('.choices').waitFor({state:'hidden'})
      await toggle.press('Enter')
      await menu.locator('a').filter({ hasText: 'v' + target }).press('Enter')
      await page.waitForURL(url + versionLink(lang, topic, target).slice(1))
      await page.locator('.vp-doc h1').filter({ hasText: target === current ? 'Connect' : '(' + target + ')' }).waitFor()
    }
    await switchVersion('0.6')
    await switchVersion('0.5')
    await switchVersion('0.1')
    await switchVersion('0.2')
    assert.doesNotMatch(await page.locator('.vp-doc').innerText(), /FORMAT_ONLY/)
    await switchVersion(current)
    await page.locator('.vp-doc').getByText('FORMAT_ONLY', { exact: true }).waitFor()
    if (width === 1440) {
      await page.locator('.VPNavBarTranslations').hover()
      await page.locator('.VPNavBarTranslations').getByText('Русский').click()
      await page.waitForURL(url + 'ru/oss/' + current + '/mcp/')
      assert.match(await page.locator('.vp-doc').innerText(), /updatedAt/)
      assert.equal(await page.locator('.vp-doc a[href*="/oss/0.1/"]').count(), 0)
      await page.goto(url + 'ru/oss/0.1/mcp/')
      await page.waitForLoadState('networkidle')
      await page.waitForURL(url + 'ru/oss/0.1/mcp/')
      await page.locator('.vp-doc h1').filter({ hasText: '(0.1)' }).waitFor()
      assert.doesNotMatch(await page.locator('.vp-doc').innerText(), /updatedAt/)
      await page.locator('.VPNavBarTranslations').hover()
      await page.locator('.VPNavBarTranslations').getByText('English').click()
      await page.waitForURL(url + 'en/oss/0.1/mcp/')
      await page.locator('.vp-doc a[href$="/en/oss/' + current + '/mcp/"]').click()
      await page.waitForURL(url + 'en/oss/' + current + '/mcp/')
      await page.goto(url + 'ru/oss/' + current + '/mcp/')
      await page.waitForLoadState('networkidle')
      await page.keyboard.press('Control+k')
      await page.locator('#localsearch-input').fill('documents.write')
      await page.locator('.VPLocalSearchBox a[href*="/ru/oss/' + current + '/search/"]').first().waitFor()
    }
    for (const lang of ['ru', 'en']) {
      await page.goto(url + route(lang, 'installation').slice(1))
      await page.locator('.vp-doc a[href$="/registry/"]').click()
      await page.waitForURL(url + route(lang, 'registry').slice(1))
      await page.waitForLoadState('networkidle')
      await switchVersion('0.5', lang, 'registry')
      await page.locator('#topic-unavailable').waitFor()
      assert.equal(await page.locator('.vp-doc a[href$="/registry/"]').count(), 0)
    }
    await page.goto(url + versionLink('ru', 'missing', '0.1').slice(1))
    await page.locator('#topic-unavailable').waitFor()
    assert.equal(new URL(page.url()).pathname, new URL(url + 'ru/oss/0.1/').pathname)
    await page.close()
  }
  assert.deepEqual(failures, [])
  assert.equal((await fetch(url + 'missing/')).status, 404)
  console.log('Passed: EN/RU, 1440/390, profile filter, navigation, language and version switching, topic fallback, search, 404')
} finally {
  await browser?.close()
  server.httpServer.close()
}
