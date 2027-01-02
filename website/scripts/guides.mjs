// Public OSS pages only. Keep the same topic IDs in both locales.
export const guides = [
  { source: 'oss/installation', ru: 'Установка', en: 'Installation' },
  { source: 'oss/registry', ru: 'Синхронизация реестра', en: 'Registry sync', versions: ['0.6', '0.7'] },
  { source: 'common/search', ru: 'Поиск и права', en: 'Search and permissions' },
  { source: 'common/mcp', ru: 'Подключение MCP', en: 'Connect MCP' }
]
export const release = '0.7.0'
export const current = release.split('.').slice(0, 2).join('.')
export const versions = [current, '0.6', '0.5', '0.4', '0.3', '0.2', '0.1']
export const route = (lang, topic = '', version = current) =>
  '/' + lang + '/oss/' + version + '/' + (topic ? topic + '/' : '')
// A guide can limit its availability to specific major.minor lines.
export const guidesFor = version => guides.filter(g => !g.versions || g.versions.includes(version))
export function versionLink(lang, topic, version) {
  if (!topic || guidesFor(version).some(g => g.source.split('/')[1] === topic))
    return route(lang, topic, version)
  return route(lang, '', version) + '#topic-unavailable'
}
export const documentPaths = lang => ['/' + lang + '/changelog/', ...versions.flatMap(version => [
  route(lang, '', version), ...guidesFor(version).map(g => route(lang, g.source.split('/')[1], version))
])]
