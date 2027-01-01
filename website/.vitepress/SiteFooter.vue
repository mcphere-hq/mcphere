<script setup>
import { computed } from 'vue'
import { useData, withBase } from 'vitepress'

const { lang } = useData()
const t = (ru, en) => lang.value === 'ru' ? ru : en
const site = computed(() => 'https://mcphere.ru/' + t('', 'en/'))
</script>

<template>
  <footer class="site-footer">
    <div class="footer-inner">
      <div class="footer-contacts">
        <div>{{ t('Общие вопросы', 'General inquiries') }}<a href="mailto:hello@mcphere.ru">hello@mcphere.ru</a></div>
        <div>{{ t('Поддержка', 'Support') }}<a href="mailto:support@mcphere.ru">support@mcphere.ru</a></div>
        <div>{{ t('Сообщить об уязвимости', 'Report a vulnerability') }}<a href="mailto:security@mcphere.ru">security@mcphere.ru</a></div>
      </div>
      <div class="footer-legal">
        <a :href="site"><img :src="withBase('/mark.svg')" width="22" height="22" alt="">© 2027 MCPHere</a>
        <a href="https://github.com/mcphere-hq/mcphere/blob/main/LICENSE">Apache License 2.0</a>
        <a href="https://github.com/mcphere-hq/mcphere/blob/main/SECURITY.md">{{ t('Безопасность', 'Security') }}</a>
      </div>
    </div>
  </footer>
</template>

<style scoped>
@media (min-width:960px) {
  :global(.VPContent.has-sidebar ~ .site-footer) {
    margin-left:calc(var(--vp-sidebar-width) + max(0px, (100vw - var(--vp-layout-max-width)) / 2));
    margin-right:max(0px, (100vw - var(--vp-layout-max-width)) / 2);
  }
}

.site-footer {
  display:block;
  background:var(--vp-c-bg);
  color:var(--vp-c-text-2);
  border-top:1px solid var(--vp-c-divider);
  padding:0;
  font-size:14px;
  line-height:1.55;
}
.footer-inner { width:min(1160px,90%); margin:auto }
.site-footer a { display:inline-flex; align-items:center; gap:7px; color:inherit; font-weight:400; text-decoration:none }
.site-footer a[href^="https://"]::after {
  content:"";
  width:13px;
  height:13px;
  flex:none;
  margin-left:0;
  background:currentColor;
  mask:url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 16 16'%3E%3Cpath d='M2 14 14 2M6 2h8v8' fill='none' stroke='black' stroke-width='1.25' stroke-linecap='round' stroke-linejoin='round'/%3E%3C/svg%3E") center/contain no-repeat;
}
.site-footer a:hover,.site-footer a:focus-visible { color:var(--vp-c-brand-1); text-decoration:underline; text-underline-offset:4px }
.site-footer a:focus-visible { outline:2px solid var(--vp-c-brand-1); outline-offset:3px }
.footer-contacts {
  display:flex;
  flex-wrap:wrap;
  justify-content:space-between;
  gap:16px 32px;
  padding:22px 0;
  border-bottom:1px solid var(--vp-c-divider);
}
.footer-contacts div { display:grid; justify-items:start; gap:4px }
.footer-contacts a { color:var(--vp-c-brand-1); font-weight:550 }
@media (max-width:760px) {
  .footer-contacts { flex-direction:column }
}
.footer-legal { display:flex; flex-wrap:wrap; gap:12px 24px; align-items:center; padding:20px 0 }
.footer-legal a:first-child { margin-right:auto; display:flex; align-items:center; gap:10px; font-weight:450; color:var(--vp-c-text-2) }
@media (max-width:640px) {
  .footer-legal { flex-direction:column; align-items:start }
}
</style>
