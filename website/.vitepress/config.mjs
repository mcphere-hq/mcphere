import { social } from '../scripts/social.mjs'
import { defineConfig } from 'vitepress'
import { guidesFor, route, versions } from '../scripts/guides.mjs'

function locale(lang, label) {
  const ru = lang === 'ru'
  const home = route(lang)
  return {
    lang, label, link: '/' + lang + '/',
    themeConfig: {
      nav: [
        { text: ru ? 'Руководство' : 'Guide', link: home },
        { text: ru ? 'Проект' : 'Project', items: [
          { text: ru ? 'История изменений' : 'Changelog', link: '/' + lang + '/changelog/' },
          { text: ru ? 'Релизы' : 'Releases', link: 'https://github.com/mcphere-hq/mcphere/releases' }
        ] },
        { component: 'GuideVersion' }
      ],
      sidebar: Object.fromEntries(versions.map(version => [
        route(lang, '', version), [{ text: 'MCPHere OSS · ' + version, items: guidesFor(version).map(guide => ({
          text: guide[lang], link: route(lang, guide.source.split('/')[1], version)
        })) }]
      ])),
      docFooter: ru ? { prev: 'Назад', next: 'Далее' } : {},
      sidebarMenuLabel: ru ? 'Меню' : 'Menu',
      langMenuLabel: ru ? 'Сменить язык' : 'Change language',
      outline: { label: ru ? 'На этой странице' : 'On this page' }
    }
  }
}

const base = process.env.DOCS_BASE || '/'
export default defineConfig({
  title: 'MCPHere',
  base,
  transformPageData: social,
  head: [
    ['link', { rel: 'icon', href: base + 'favicon.ico', sizes: '16x16 32x32 48x48' }],
    ['link', { rel: 'icon', href: base + 'mark.svg', type: 'image/svg+xml', sizes: 'any' }],
    ['link', { rel: 'apple-touch-icon', href: base + 'apple-touch-icon.png', sizes: '180x180' }]
  ],
  locales: { en: locale('en', 'English'), ru: locale('ru', 'Русский') },
  themeConfig: {
    logo: '/mark.svg',
    socialLinks: [{ icon: 'github', link: 'https://github.com/mcphere-hq/mcphere' }],
    search: { provider: 'local', options: { locales: { ru: {
    translations: { button: { buttonText: 'Поиск', buttonAriaLabel: 'Поиск' },
      modal: { displayDetails: 'Подробнее', resetButtonTitle: 'Сбросить', backButtonTitle: 'Назад',
        noResultsText: 'Ничего не найдено', footer: { selectText: 'выбрать', navigateText: 'перейти', closeText: 'закрыть' } } }
  } } } } }
})
