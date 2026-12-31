import { defineConfig } from 'vitepress'
import { guides, route } from '../scripts/guides.mjs'

function locale(lang, label) {
  const ru = lang === 'ru'
  const home = route(lang)
  return {
    lang, label, link: '/' + lang + '/',
    themeConfig: {
      logoLink: home,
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
  themeConfig: { search: { provider: 'local', options: { locales: { ru: {
    translations: { button: { buttonText: 'Поиск', buttonAriaLabel: 'Поиск' },
      modal: { displayDetails: 'Подробнее', resetButtonTitle: 'Сбросить', backButtonTitle: 'Назад',
        noResultsText: 'Ничего не найдено', footer: { selectText: 'выбрать', navigateText: 'перейти', closeText: 'закрыть' } } }
  } } } } }
})
