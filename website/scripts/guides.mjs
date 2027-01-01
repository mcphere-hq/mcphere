// Public OSS pages only. Keep the same topic IDs in both locales.
export const guides = [
  { source: 'oss/installation', ru: 'Установка', en: 'Installation' },
  { source: 'common/search', ru: 'Поиск и права', en: 'Search and permissions' },
  { source: 'common/mcp', ru: 'Подключение MCP', en: 'Connect MCP' }
]
export const release = '0.2.0'
export const current = release.split('.').slice(0, 2).join('.')
export const versions = [current, '0.1']
export const route = (lang, topic = '', version = current) =>
  '/' + lang + '/oss/' + version + '/' + (topic ? topic + '/' : '')
export const documentPaths = lang => ['/' + lang + '/changelog/', ...versions.flatMap(version => [
  route(lang, '', version), ...guides.map(g => route(lang, g.source.split('/')[1], version))
])]
