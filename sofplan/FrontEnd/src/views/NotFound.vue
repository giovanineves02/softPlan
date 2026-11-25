<template>
  <div class="flex min-h-screen flex-col items-center justify-center bg-[#030D24] px-6 text-center text-white">
    <main>
      <p class="text-[10px] font-semibold uppercase tracking-[0.28em] text-[#22D3EE]">Erro 404</p>
      <h1 class="mt-3 text-3xl font-bold md:text-4xl">Página não encontrada</h1>
      <p class="mt-3 text-sm text-[#6E8DCE]">O endereço <code class="text-[#93B8FF]">{{ route.fullPath }}</code> não existe no SOFTPLAN.</p>
      <RouterLink to="/" class="mt-8 inline-block rounded-lg bg-[#2563EB] px-5 py-3 text-sm font-semibold text-white transition hover:bg-[#22D3EE] hover:text-[#030D24]">
        Voltar ao início
      </RouterLink>
    </main>
  </div>
</template>

<script setup>
import { useRoute } from 'vue-router'

const route = useRoute()
</script>
