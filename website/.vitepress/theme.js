import DefaultTheme from 'vitepress/theme'
import { h } from 'vue'
import GuideVersion from './GuideVersion.vue'
import SiteFooter from './SiteFooter.vue'
import './brand.css'

export default {
  extends: DefaultTheme,
  enhanceApp({ app }) {
    app.component('GuideVersion', GuideVersion)
  },
  Layout: () => h(DefaultTheme.Layout, null, { 'layout-bottom': () => h(SiteFooter) })
}
