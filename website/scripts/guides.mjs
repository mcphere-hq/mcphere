// Public OSS pages only. Keep the same topic IDs in both locales.
export const guides = [
  { source: 'oss/installation', ru: 'Установка', en: 'Installation' },
  { source: 'common/search', ru: 'Поиск и права', en: 'Search and permissions' },
  { source: 'common/mcp', ru: 'Подключение MCP', en: 'Connect MCP' }
]
export const edition = 'oss/0.1'
export const route = (lang, topic = '') => '/' + lang + '/' + edition + '/' + (topic ? topic + '/' : '')
