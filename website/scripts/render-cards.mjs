// Run manually when the branding changes. Commit the reviewed PNGs for deterministic builds.
import { chromium } from 'playwright'
import { readFile } from 'node:fs/promises'

const logo = await readFile('../src/main/resources/static/mark.svg', 'utf8')
const browser = await chromium.launch()
try {
  const page = await browser.newPage({ viewport: { width: 1200, height: 630 } })
  for (const [lang, heading, topics] of [
    ['en', 'Documentation', 'Installation · Permissions · MCP setup'],
    ['ru', 'Документация', 'Установка · Права доступа · Настройка MCP']
  ]) {
    await page.setContent(`<!doctype html><html lang="${lang}"><style>
      body { margin:0; color:white; background:linear-gradient(115deg,#091739,#112e79 64%,#255be6);
        font: 32px Arial,sans-serif; padding:76px 78px; box-sizing:border-box; height:630px; overflow:hidden }
      header { font:bold 26px monospace; letter-spacing:3px; color:#a4ecff }
      h1 { font-size:115px; letter-spacing:-6px; margin:72px 0 0; line-height:1 }
      h2 { font-size:64px; letter-spacing:-2px; margin:10px 0 0 }
      footer { position:absolute; bottom:74px; color:#d5e6ff }
      aside { position:absolute; top:188px; right:115px; transform:rotate(-12deg) }
      svg { display:block; width:240px; height:240px; border-radius:24%; outline:2px solid #99dfff }
      i { position:absolute; border:2px solid #a4ecff66; border-radius:24%; inset:calc(-46px * var(--n)) }
      i:after { content:''; position:absolute; top:-8px; left:45%; background:#a4ecff;
        width:14px; height:14px; border-radius:50% }
      i:nth-child(even) { transform:rotate(90deg) }
    </style><header>DOCS.MCPHERE.RU</header>
    <aside>${logo}${[1,2,3,4].map(n => '<i style="--n:'+n+'"></i>').join('')}</aside>
    <h1>MCPHere</h1><h2>${heading}</h2><footer>${topics}</footer></html>`)
    await page.screenshot({path: 'cards/docs-' + lang + '.png'})
  }
} finally {
  await browser.close()
}
