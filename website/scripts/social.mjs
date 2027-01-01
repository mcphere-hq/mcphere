const descriptions = {
  changelog: ['See what changed in each MCPHere OSS release.', 'История изменений и даты выпусков MCPHere OSS.'],
  installation: ['Run MCPHere locally with Java 21 and try the sample catalog.',
    'Запустите MCPHere локально на Java 21 и изучите учебный каталог.'],
  search: ['Find MCP servers and compare read and write permissions before connecting.',
    'Найдите MCP-серверы и сравните права на чтение и запись до подключения.'],
  mcp: ['Connect your MCP client to the local MCPHere catalog over Streamable HTTP.',
    'Подключите MCP-клиент к локальному каталогу MCPHere через Streamable HTTP.'],
  default: ['Run MCPHere locally, compare server permissions and connect your MCP client.',
    'Запустите MCPHere локально, сравните права серверов и подключите MCP-клиент.']
}

export function social(page) {
  if (!page.relativePath.endsWith('index.md')) return
  const path = page.relativePath.slice(0, -'index.md'.length)
  const ru = path.startsWith('ru/')
  const topic = path.split('/').at(-2)
  const description = (descriptions[topic] ?? descriptions.default)[ru ? 1 : 0]
  const origin = 'https://docs.mcphere.ru/'
  const url = origin + path
  const title = page.title + ' | MCPHere OSS'
  const image = origin + (ru ? 'docs-ru.png' : 'docs-en.png')
  const alt = ru ? 'Документация MCPHere' : 'MCPHere documentation'
  page.description = description
  const tags = {
    'og:type': 'website', 'og:site_name': 'MCPHere', 'og:url': url,
    'og:locale': ru ? 'ru_RU' : 'en_US', 'og:title': title, 'og:description': description,
    'og:image': image, 'og:image:type': 'image/png', 'og:image:alt': alt,
    'og:image:width': '1200', 'og:image:height': '630',
    'twitter:card': 'summary_large_image', 'twitter:title': title,
    'twitter:description': description, 'twitter:image': image, 'twitter:image:alt': alt
  }
  const head = page.frontmatter.head ??= []
  head.push(['link', { rel: 'canonical', href: url }])
  for (const [key, content] of Object.entries(tags)) {
    head.push(['meta', { [key.startsWith('og:') ? 'property' : 'name']: key, content }])
  }
}
