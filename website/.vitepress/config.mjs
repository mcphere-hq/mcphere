import { defineConfig } from 'vitepress'
import { guides, route } from '../scripts/guides.mjs'

function locale(lang, label) {
  const ru = lang === 'ru'
  const home = route(lang)
  return {
    lang, label, link: '/' + lang + '/',
    themeConfig: {
      nav: [{ text: ru ? 'Руководство' : 'Guide', link: home }],
      sidebar: [{ text: 'MCPHere OSS · 0.1', items: guides.map(guide => ({
        text: guide[lang], link: route(lang, guide.source.split('/')[1])
      })) }],
      docFooter: ru ? { prev: 'Назад', next: 'Далее' } : {},
      sidebarMenuLabel: ru ? 'Меню' : 'Menu',
      langMenuLabel: ru ? 'Сменить язык' : 'Change language',
      outline: { label: ru ? 'На этой странице' : 'On this page' }
    }
  }
}

export default defineConfig({
  title: 'MCPHere',
  base: process.env.DOCS_BASE || '/',
  locales: { en: locale('en', 'English'), ru: locale('ru', 'Русский') },
  themeConfig: {
    logo: 'data:image/svg+xml,' + encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 32 32"><rect width="32" height="32" rx="8" fill="#08795d"/><path d="m6 12 10-6 10 6-10 6zM6 17l10 6 10-6M6 22l10 6 10-6" fill="none" stroke="white" stroke-width="2.3" stroke-linejoin="round"/></svg>'),
    socialLinks: [{ icon: 'github', link: 'https://github.com/mcphere-hq/mcphere' }],
    search: { provider: 'local', options: { locales: { ru: {
    translations: { button: { buttonText: 'Поиск', buttonAriaLabel: 'Поиск' },
      modal: { displayDetails: 'Подробнее', resetButtonTitle: 'Сбросить', backButtonTitle: 'Назад',
        noResultsText: 'Ничего не найдено', footer: { selectText: 'выбрать', navigateText: 'перейти', closeText: 'закрыть' } } }
  } } } } }
})
