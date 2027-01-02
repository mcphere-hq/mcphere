<script setup>
import { ref, computed } from 'vue'
import { withBase } from 'vitepress'
import { guides, release, route } from '../scripts/guides.mjs'

const props = defineProps({ lang: { type: String, required: true } })
const ru = computed(() => props.lang === 'ru')
const readOnly = ref(false)
const topic = guide => withBase(route(props.lang, guide.source.split('/')[1]))
const descriptions = {
  ru: ['Запустите локальное демо с учебными данными или настройте PostgreSQL.',
    'Проверьте ход импорта и продолжите загрузку после сбоя.',
    'Сравните профили и проверьте, какие данные сможет менять агент.',
    'Подключите каталог к MCP-клиенту и выполните первый поиск.'],
  en: ['Run the local demo with sample data or set up PostgreSQL.',
    'Check import progress and resume after an interruption.',
    'Compare profiles and check which data your agent can change.',
    'Connect your MCP client to the catalog and run your first search.']
}
const icons = [
  'M4 5h16v14H4z M8 9l3 3-3 3 M13 15h3',
  'M20 5v5h-5 M4 19v-5h5 M20 10a8 8 0 0 0-14-3 M4 14a8 8 0 0 0 14 3',
  'M12 3l8 3v6q0 5-8 9-8-4-8-9V6z M9 12l2 2 4-4',
  'M8 3v5m8-5v5M5 8h14v3a7 7 0 0 1-14 0z M12 18v4'
]
</script>

<template>
  <main class="portal">
    <div class="hero">
      <section>
        <div class="label"><i></i>MCPHere OSS &nbsp; / &nbsp; v{{ release }}</div>
        <h1 v-if="ru">Документация<br><em>MCPHere</em></h1>
        <h1 v-else><em>MCPHere</em><br>Documentation</h1>
        <p>{{ ru ? 'Найдите MCP-сервер для своей задачи и выберите профиль с нужными правами до подключения агента.' :
          'Find an MCP server for your task and choose a profile with just the permissions your agent needs.' }}</p>
        <div class="actions">
          <a class="start" :href="topic(guides[0])">{{ ru ? 'Начать установку' : 'Get started' }} <span>→</span></a>
          <a :href="withBase(ru ? '/en/' : '/ru/')" :lang="ru ? 'en' : 'ru'">{{ ru ? 'English' : 'Русский' }}</a>
        </div>
      </section>
      <section class="demo">
        <div class="label">{{ ru ? 'Учебный пример' : 'Interactive example' }}</div>
        <h2>{{ ru ? 'Поиск по документам' : 'Document search' }}</h2>
        <button role="switch" :aria-checked="readOnly" @click="readOnly = !readOnly">
          <span class="toggle"></span>{{ ru ? 'Только чтение' : 'Read only' }}
        </button>
        <div aria-live="polite">
          <div class="profile"><b>A</b><code>documents.read</code></div>
          <div v-if="!readOnly" class="profile"><b>B</b><code>documents.read</code><code class="write">documents.write</code></div>
          <p v-else class="reason">{{ ru ? 'B исключён из-за права записи. Профили с неизвестными правами тоже скрыты.' :
            'B requires write access. Profiles with unknown permissions are also excluded.' }}</p>
        </div>
      </section>
    </div>
    <h2>{{ ru ? 'Разделы руководства' : 'Explore the guide' }}</h2>
    <nav :aria-label="ru ? 'Разделы' : 'Topics'">
      <a v-for="(guide, i) of guides" :key="guide.source" :href="topic(guide)">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path :d="icons[i]" /></svg>
        <span aria-hidden="true">→</span>
        <h3>{{ guide[lang] }}</h3>
        <p>{{ descriptions[lang][i] }}</p>
      </a>
    </nav>
  </main>
</template>

<style scoped>
.portal {
  --accent: var(--vp-c-brand-1);
  --soft: #edf3ff;
  --line: var(--vp-c-divider);
  max-width: 1200px;
  margin: auto;
  padding: 38px 32px 64px;
}
:global(.dark .portal) { --soft: #1c3057; }
.hero {
  display: grid;
  grid-template-columns: 1.1fr 1fr;
  align-items: center;
  gap: 48px;
  padding: 52px;
  margin-bottom: 42px;
  border: 1px solid var(--line);
  border-radius: 22px;
  background: linear-gradient(105deg, var(--vp-c-bg) 34%, transparent 90%),
    radial-gradient(color-mix(in srgb, var(--accent) 18%, transparent) 1px, transparent 1px) 0 0/16px 16px, var(--soft);
}
.label { display:flex; align-items:center; gap:9px; color:var(--accent); font:600 12px/1.5 var(--vp-font-family-mono); letter-spacing:.06em; text-transform:uppercase }
i { width:8px; height:8px; background:currentColor; border-radius:50% }
h1 { margin:20px 0; font-size:clamp(38px, 4.65vw, 58px); font-weight:730; line-height:1.04; letter-spacing:-.05em }
em { color:var(--accent); font-style:normal }
p { color:var(--vp-c-text-2); line-height:1.55; font-size:17px; max-width:455px }
.actions, .start, button, .profile { display:flex; align-items:center }
.actions { margin-top:28px; gap:24px; font-size:15px; font-weight:600 }
.start { background:#1d53d9; color:white; padding:12px 20px; border-radius:10px; gap:16px }
.start:hover { background:#133da9 }
.actions a:last-child:hover { text-decoration:underline }
.actions span, nav span { font-size:22px }
h2 { font-size:24px; font-weight:650; letter-spacing:-.025em; line-height:1.25 }
.demo { padding:30px; background:var(--vp-c-bg); border:1px solid var(--line); border-radius:16px; box-shadow:0 12px 32px #10214812 }
.demo h2 { margin:10px 0 }
button { min-height:44px; gap:10px; font-size:14px; font-weight:550; margin-bottom:10px }
.toggle { padding:3px; border-radius:15px; background:#757e86; width:36px }
.toggle::before { content:''; display:block; border-radius:50%; height:16px; width:16px; background:white }
[aria-checked=true] .toggle { background:#1d53d9 }
[aria-checked=true] .toggle::before { transform:translateX(14px) }
.profile, .reason { min-height:58px; border-top:1px solid var(--line); gap:8px; flex-wrap:wrap; padding:10px 0 }
b { margin-right:6px; font-size:15px }
code { padding:3px 7px; color:#08694a; background:#dcf7ea; border-radius:5px; font-size:13px }
.write { background:#fff0dd; color:#914900 }
.reason { font-size:14px }
nav { display:grid; grid-template-columns:repeat(4, minmax(0, 1fr)); gap:18px; margin-top:20px }
nav a { display:block; border:1px solid var(--line); border-radius:15px; padding:24px }
nav a:hover { border-color:var(--accent) }
nav span { float:right; color:var(--vp-c-text-2) }
svg { width:42px; padding:9px; border-radius:10px; background:var(--soft); fill:none; stroke:var(--accent); stroke-width:1.75; stroke-linejoin:round; stroke-linecap:round }
h3 { font-weight:650; font-size:18px; margin:16px 0 7px }
nav p { font-size:15px }
@media (max-width:1180px) {
  nav { grid-template-columns:repeat(2, 1fr) }
}
@media (max-width:1050px) {
  .hero { padding:32px; gap:24px }
  .demo { padding:20px }
}
@media (max-width:850px) {
  .portal { max-width:620px; padding:20px 16px 44px }
  .hero, nav { grid-template-columns:1fr }
  .hero { padding:24px 16px 16px; margin-bottom:28px; background:linear-gradient(var(--vp-c-bg),var(--soft)) }
  .demo { padding:16px }
  h1 { font-size:clamp(28px,9vw,46px) }
  h2 { font-size:21px }
  p { font-size:16px }
  .actions { flex-wrap:wrap; gap:14px; font-size:14px }
  .start { padding:10px 14px; gap:8px }
  .profile { display:grid; grid-template-columns:auto 1fr; justify-items:start; gap:4px }
  .write { grid-column:2 }
}
</style>
