import assert from 'node:assert/strict'
import { guides, route } from './guides.mjs'

export async function testSocial(browser, url) {
  const page = await browser.newPage({ javaScriptEnabled: false })
  const origin = 'https://docs.mcphere.ru/'
  for (const lang of ['en', 'ru']) {
    const file = 'docs-' + lang + '.png'
    const response = await page.request.get(url + file)
    assert.equal(response.status(), 200)
    assert.match(response.headers()['content-type'], /^image\/png/)
    const size = await page.evaluate(async src => {
      const image = new Image()
      image.src = src
      await image.decode()
      return [image.width, image.height]
    }, url + file)
    assert.deepEqual(size, [1200, 630])
    const paths = ['/' + lang + '/', route(lang), ...guides.map(g => route(lang, g.source.split('/')[1]))]
    if (lang === 'en') paths.push('/')
    for (const path of paths) {
      assert.equal((await page.goto(url + path.slice(1))).status(), 200)
      const canonical = origin + path.slice(1)
      assert.equal(await page.locator('link[rel="canonical"]').getAttribute('href'), canonical)
      const meta = key => page.locator('meta[' + (key.startsWith('og:') ? 'property' : 'name') +
        '="' + key + '"]').getAttribute('content', {timeout: 2000})
      assert.equal(await meta('og:url'), canonical)
      assert.equal(await meta('og:locale'), lang === 'ru' ? 'ru_RU' : 'en_US')
      assert.equal(await meta('twitter:card'), 'summary_large_image')
      assert.equal(await meta('og:image:width'), '1200')
      assert.equal(await meta('og:image:height'), '630')
      const description = await meta('description')
      assert.match(description, lang === 'ru' ? /[а-я]/ : /^[A-Z].{30,}/)
      for (const key of ['og', 'twitter']) {
        assert.equal(await meta(key + ':image'), origin + file)
        assert.equal(await meta(key + ':description'), description)
        assert.equal(await meta(key + ':title'), await page.title() + ' OSS')
        assert.ok(await meta(key + ':image:alt'))
      }
    }
  }
  await page.close()
}
