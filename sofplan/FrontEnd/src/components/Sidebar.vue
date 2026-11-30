<script setup>
import { useRouter } from 'vue-router'
import logo from '../assets/logo.png'
import { useuploadStore } from '../store/uploadStore'
import { removerToken } from '../composables/useApi'

const router = useRouter()
const uploadStore = useuploadStore()

const items = [
  { label: 'Dashboard', to: '/dashboard', icon: 'M3 3h8v8H3zM13 3h8v5h-8zM13 10h8v11h-8zM3 13h8v8H3z' },
  { label: 'Relatórios', to: '/relatorio', icon: 'M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zm3 12 2.5-3 2.5 2 3.5-5' },
  { label: 'Importar planilha', to: '/upload', icon: 'M12 16V4m0 0L8 8m4-4 4 4M4 14v4a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2v-4' },
  { label: 'Clientes', to: '/clientes', icon: 'M3 21h18M5 21V7l7-4 7 4v14M9 21v-4h6v4M9 10h.01M15 10h.01M9 14h.01M15 14h.01' },
  { label: 'Consultores', to: '/consultores', icon: 'M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8zm13 10v-2a4 4 0 0 0-3-3.87M16 3.13a4 4 0 0 1 0 7.75' },
  { label: 'Configurações', to: '/configuracoes', icon: 'M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8zm0-5v2m0 14v2m9-9h-2M5 12H3m15.36-6.36-1.42 1.42M7.06 16.94l-1.42 1.42m12.72 0-1.42-1.42M7.06 7.06 5.64 5.64' },
]

function sair() {
  removerToken()
  uploadStore.$reset()
  router.replace({ name: 'Login' })
}
</script>

<template>
  <aside class="flex w-full shrink-0 flex-col border-b border-[#172B5A] bg-[#061536] px-4 py-3 md:sticky md:top-0 md:h-screen md:w-[260px] md:border-b-0 md:border-r md:px-5 md:py-6">
    <RouterLink to="/dashboard" class="mb-5 flex shrink-0 items-center gap-3 md:mb-10">
      <img :src="logo" alt="Logo SOFTPLAN" class="h-10 w-10 rounded-lg object-cover" />
      <span class="flex items-center text-lg font-bold tracking-tight text-white">
        SOFT<span class="text-[#22D3EE]">PLAN</span>
      </span>
    </RouterLink>

    <p class="mb-3 hidden px-3 text-[10px] font-semibold uppercase tracking-[0.22em] text-[#5B80B8] md:block">Menu principal</p>
    <nav aria-label="Menu principal" class="flex gap-1 overflow-x-auto md:flex-col md:overflow-visible">
      <RouterLink
        v-for="item in items"
        :key="item.to"
        :to="item.to"
        class="flex shrink-0 items-center gap-3 rounded-lg px-3 py-2.5 text-xs font-medium transition-colors md:text-sm"
        :class="$route.path === item.to ? 'bg-[#12336F] text-[#22D3EE]' : 'text-[#93B8FF] hover:bg-[#0C2858] hover:text-white'"
        :aria-current="$route.path === item.to ? 'page' : undefined"
      >
        <svg aria-hidden="true" class="h-[18px] w-[18px] shrink-0" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round">
          <path :d="item.icon" />
        </svg>
        {{ item.label }}
      </RouterLink>
    </nav>

    <button
      type="button"
      class="mt-3 flex shrink-0 items-center gap-3 rounded-lg px-3 py-2.5 text-left text-xs font-medium text-[#93B8FF] transition-colors hover:bg-[#0C2858] hover:text-white md:mt-auto md:text-sm"
      @click="sair"
    >
      <svg aria-hidden="true" class="h-[18px] w-[18px]" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="M10 17l5-5-5-5m5 5H3m9-9h6a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2h-6" /></svg>
      Sair
    </button>
  </aside>
</template>
