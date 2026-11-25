<template>
  <div>
      <div class="mb-6">
        <p class="mb-2 text-[8px] font-semibold uppercase tracking-[0.28em] text-[#22D3EE]">Análise de dados</p>
        <div class="flex flex-wrap items-end justify-between gap-3">
          <div>
            <h1 class="text-2xl font-bold tracking-tight text-[#EAF1FF]">Dashboard</h1>
            <p class="mt-1 text-[11px] text-[#6E8DCE]">Visão consolidada dos dados importados — clientes, faturamento e serviços.</p>
          </div>
          <span v-if="store.arquivo" class="max-w-[210px] truncate text-[9px] text-[#5B80B8]" :title="store.arquivo.name">{{ store.arquivo.name }}</span>
        </div>
      </div>

      <section v-if="!store.dadosTratados.length" class="rounded-xl border border-[#142D5C] bg-[#071632] p-8 text-center">
        <div class="mx-auto mb-3 flex h-10 w-10 items-center justify-center rounded-lg border border-[#16427C] bg-[#0C234B] text-[#22D3EE]">
          <svg class="h-5 w-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="1.6"><path stroke-linecap="round" stroke-linejoin="round" d="M4 19V5m0 14h16M8 15v-4m4 4V7m4 8V9" /></svg>
        </div>
        <h2 class="text-sm font-semibold text-white">Seu dashboard aparecerá aqui</h2>
        <p class="mx-auto mt-2 max-w-md text-xs leading-5 text-[#6E8DCE]">Envie uma planilha para calcular indicadores e distribuições automaticamente com os dados importados.</p>
        <button type="button" class="mt-5 rounded-md bg-[#2563EB] px-4 py-2 text-xs font-semibold text-white transition hover:bg-[#1D4ED8]" @click="router.push('/upload')">Enviar planilha</button>
      </section>

      <template v-else>
        <section class="grid gap-3 sm:grid-cols-3">
          <article v-for="card in cards" :key="card.titulo" class="min-h-[82px] rounded-[10px] border border-[#142D5C] bg-[#071632] px-4 py-4">
            <p class="text-[7px] font-semibold uppercase tracking-[0.24em] text-[#5B80B8]">{{ card.titulo }}</p>
            <p class="mt-2 text-[27px] font-bold leading-none tracking-tight" :class="card.cor">{{ card.valor }}</p>
            <p v-if="card.nota" class="mt-1 text-[8px] text-[#5B80B8]">{{ card.nota }}</p>
          </article>
        </section>

        <section class="mt-4 grid gap-3 sm:grid-cols-2">
          <article class="min-h-[259px] rounded-[10px] border border-[#142D5C] bg-[#071632] px-5 py-5">
            <h2 class="text-[10px] font-semibold text-[#EAF1FF]">Distribuição por Segmento</h2>
            <div v-if="store.dadosDashboard.segmentos.length" class="relative mt-4 h-[205px]">
              <Doughnut :data="dadosPizza" :options="opcoesPizza" aria-label="Gráfico de rosca da distribuição por segmento" />
            </div>
            <div v-else class="flex h-[205px] items-center justify-center text-center text-[10px] text-[#5B80B8]">Não há uma coluna de segmento nesta planilha.</div>
          </article>

          <article class="min-h-[259px] rounded-[10px] border border-[#142D5C] bg-[#071632] px-5 py-5">
            <h2 class="text-[10px] font-semibold text-[#EAF1FF]">Clientes por Nível (A/B/C)</h2>
            <div v-if="niveisGrafico.length" class="relative mt-4 h-[205px]">
              <Bar :data="dadosBarras" :options="opcoesBarras" aria-label="Gráfico de barras de clientes por nível" />
            </div>
            <div v-else class="flex h-[205px] items-center justify-center text-center text-[10px] text-[#5B80B8]">Não há uma coluna de nível de cliente nesta planilha.</div>
          </article>
        </section>

        <section class="mt-4 grid gap-3 sm:grid-cols-2">
          <article class="rounded-[10px] border border-[#142D5C] bg-[#071632] p-5">
            <div class="flex items-center justify-between gap-3"><div><h2 class="text-[10px] font-semibold text-[#EAF1FF]">Qualidade dos dados</h2><p class="mt-1 text-[9px] text-[#5B80B8]">Resultado das validações da importação</p></div><button type="button" class="text-[9px] font-medium text-[#22D3EE] hover:text-white" @click="router.push('/relatorio')">Ver detalhes →</button></div>
            <div class="mt-4 flex items-end justify-between"><div><p class="text-2xl font-bold text-emerald-300">{{ store.linhasValidas }}</p><p class="text-[8px] text-[#5B80B8]">registros válidos</p></div><div class="text-right"><p class="text-2xl font-bold text-rose-300">{{ store.linhasComErro }}</p><p class="text-[8px] text-[#5B80B8]">com ocorrências</p></div></div>
            <div class="mt-3 h-1.5 overflow-hidden rounded-full bg-[#142D5C]"><div class="h-full rounded-full bg-gradient-to-r from-[#22D3EE] to-[#4D84F5]" :style="{ width: `${store.totalLinhas ? (store.linhasValidas / store.totalLinhas) * 100 : 0}%` }" /></div>
          </article>
          <article class="rounded-[10px] border border-[#142D5C] bg-[#071632] p-5">
            <h2 class="text-[10px] font-semibold text-[#EAF1FF]">Resumo da importação</h2>
            <p class="mt-2 truncate text-[10px] text-[#8AA6D4]" :title="store.arquivo?.name">{{ store.arquivo?.name }}</p>
            <div class="mt-4 flex gap-8"><div><p class="text-lg font-bold text-[#22D3EE]">{{ store.totalLinhas.toLocaleString('pt-BR') }}</p><p class="text-[8px] text-[#5B80B8]">registros</p></div><div><p class="text-lg font-bold text-[#7AA8FF]">{{ store.totalColunas }}</p><p class="text-[8px] text-[#5B80B8]">colunas</p></div><div><p class="text-lg font-bold text-white">{{ store.erros.length }}</p><p class="text-[8px] text-[#5B80B8]">ocorrências</p></div></div>
          </article>
        </section>
      </template>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { Doughnut, Bar } from 'vue-chartjs'
import { Chart as ChartJS, Tooltip, Legend, ArcElement, CategoryScale, LinearScale, BarElement } from 'chart.js'
import { useuploadStore } from '../store/uploadStore'

// Chart.js precisa registrar as peças que o gráfico usa (fatias, barras, eixos, legenda, tooltip).
ChartJS.register(Tooltip, Legend, ArcElement, CategoryScale, LinearScale, BarElement)

const router = useRouter()
const store = useuploadStore()
const cores = ['#22D3EE', '#4D84F5', '#7AA8FF', '#9A7BFF', '#36C994', '#F4B544']

// Passo 1: os dados vêm da planilha importada (store).
// Passo 2: viram dois arrays simples, labels (nomes) e data (valores), que o Chart.js entende.
// Como são computed, os gráficos se atualizam sozinhos quando uma nova planilha é importada.
const dadosPizza = computed(() => ({
  labels: store.dadosDashboard.segmentos.map((item) => item.label),
  datasets: [{
    label: 'Clientes',
    data: store.dadosDashboard.segmentos.map((item) => item.quantidade),
    backgroundColor: store.dadosDashboard.segmentos.map((_, indice) => cores[indice % cores.length]),
    borderColor: '#071632',
    borderWidth: 2
  }]
}))

const niveisGrafico = computed(() => store.dadosDashboard.niveis.slice(0, 5))
const dadosBarras = computed(() => ({
  labels: niveisGrafico.value.map((item) => item.label),
  datasets: [{
    label: 'Clientes',
    data: niveisGrafico.value.map((item) => item.quantidade),
    backgroundColor: '#4D84F5',
    borderRadius: 4,
    maxBarThickness: 40
  }]
}))

// Passo 3: tudo o que não é dado fica em options (legenda, cores do texto, grade).
const corTexto = '#8AA6D4'
const opcoesPizza = {
  responsive: true,
  maintainAspectRatio: false,
  cutout: '62%',
  plugins: {
    legend: { position: 'bottom', labels: { color: corTexto, boxWidth: 8, font: { size: 10 } } }
  }
}
const opcoesBarras = {
  responsive: true,
  maintainAspectRatio: false,
  plugins: { legend: { display: false } },
  scales: {
    x: { ticks: { color: corTexto, font: { size: 10 } }, grid: { display: false } },
    y: { beginAtZero: true, ticks: { color: corTexto, precision: 0, font: { size: 10 } }, grid: { color: '#102650' } }
  }
}
const formatarMoeda = (valor) => {
  if (valor === null) return '—'
  if (Math.abs(valor) >= 1000000) return `R$ ${(valor / 1000000).toLocaleString('pt-BR', { maximumFractionDigits: 1 })} mi`
  if (Math.abs(valor) >= 1000) return `R$ ${(valor / 1000).toLocaleString('pt-BR', { maximumFractionDigits: 1 })}k`
  return valor.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL', maximumFractionDigits: 0 })
}
const cards = computed(() => [
  { titulo: 'Total de clientes', valor: store.dadosDashboard.clientes.toLocaleString('pt-BR'), nota: store.dadosDashboard.camposDisponiveis.clientes ? 'clientes identificados' : 'registros importados', cor: 'text-[#22D3EE]' },
  { titulo: 'Faturamento médio', valor: formatarMoeda(store.dadosDashboard.faturamentoMedio), nota: store.dadosDashboard.camposDisponiveis.faturamento ? 'média dos valores encontrados' : 'coluna de valor não identificada', cor: 'text-[#4D84F5]' },
  { titulo: 'Serviços ativos', valor: store.dadosDashboard.servicosAtivos?.toLocaleString('pt-BR') ?? '—', nota: store.dadosDashboard.camposDisponiveis.servicos ? 'serviços identificados' : 'coluna de serviço não identificada', cor: 'text-[#7AA8FF]' }
])

</script>
