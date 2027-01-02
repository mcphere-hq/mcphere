<script setup>
import { computed, inject, ref, watch } from 'vue'
import { useData, withBase } from 'vitepress'
import { current, versions, versionLink } from '../scripts/guides.mjs'

defineProps({ screenMenu: Boolean })
const { page, lang } = useData()
const closeScreen = inject('close-screen', () => {})
const ru = computed(() => lang.value === 'ru')
const parts = computed(() => page.value.relativePath.split('/'))
const version = computed(() => parts.value[2] || current)
const topic = computed(() => parts.value.length === 5 ? parts.value[3] : '')
const open = ref(false)
const toggle = ref()
watch(parts, () => { open.value = false })
function close() {
  open.value = false
  toggle.value?.focus()
}
</script>

<template>
  <div v-if="parts[1] !== 'changelog' && !page.isNotFound" class="guide-version"
    :class="{ mobile: screenMenu }" @keydown.esc.stop="close"
    @focusout="!$event.currentTarget.contains($event.relatedTarget) && (open = false)">
    <button ref="toggle" type="button" :aria-expanded="open"
      :aria-label="(ru ? 'Версия документации ' : 'Documentation version ') + 'v' + version"
      @click="open = !open">
      <span v-if="screenMenu">{{ ru ? 'Версия' : 'Version' }}</span>
      v{{ version }} <span class="vpi-chevron-down" aria-hidden="true" />
    </button>
    <div v-if="open" class="choices">
      <!-- Native navigation activates :target on a newly loaded fallback page. -->
      <a v-for="line in versions" :key="line" :href="withBase(versionLink(lang, topic, line))"
        :target="versionLink(lang, topic, line).includes('#topic-unavailable') ? '_self' : undefined"
        :aria-current="line === version ? 'true' : undefined"
        @click="open = false; closeScreen()">
        <span>v{{ line }}</span>
        <span>{{ line === current ? (ru ? 'Актуальная' : 'Current') : '' }}</span>
        <span v-if="line === version" aria-hidden="true">✓</span>
      </a>
    </div>
  </div>
</template>

<style scoped>
.guide-version { position:relative; font-size:14px; font-weight:500; color:var(--vp-c-text-1) }
button { display:flex; align-items:center; gap:6px; height:100%; padding:0 12px }
button:hover,button[aria-expanded=true],a[aria-current] { color:var(--vp-c-brand-1) }
.choices { position:absolute; right:0; top:calc(100% - 6px); min-width:194px; padding:8px;
  background:var(--vp-c-bg-elv); border:1px solid var(--vp-c-divider); border-radius:12px; box-shadow:var(--vp-shadow-3) }
a { display:flex; align-items:center; gap:12px; padding:9px 12px; border-radius:6px }
a:hover,a:focus-visible { background:var(--vp-c-default-soft) }
a span:nth-child(2) { flex:1; font-size:13px }
.mobile { border-bottom:1px solid var(--vp-c-divider) }
.mobile button { width:100%; height:48px; padding:0 }
.mobile button span:first-child { margin-right:auto }
.mobile .choices { position:static; border:0; box-shadow:none; padding:0 0 8px }
</style>
