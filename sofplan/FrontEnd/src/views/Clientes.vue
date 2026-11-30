<!-- Cadastro de Clientes: CRUD completo de /api/clientes (entregável do Back-End no plano do PI). -->
<template>
  <div>
    <header class="mb-7">
      <p class="mb-3 text-[10px] font-semibold uppercase tracking-[0.28em] text-[#22D3EE]">Cadastros</p>
      <h1 class="text-3xl font-bold tracking-tight text-white md:text-4xl">Clientes</h1>
      <p class="mt-3 max-w-2xl text-sm leading-6 text-[#6E8DCE]">Clientes da carteira CTI gravados no banco. A importação de planilha também cria e atualiza estes registros.</p>
    </header>

    <div class="grid gap-4 xl:grid-cols-[360px_minmax(0,1fr)]">
      <!-- FORMULÁRIO -->
      <section class="h-fit rounded-xl border border-[#1A3972] bg-[#081333]/90 p-6">
        <h2 class="mb-5 text-base font-semibold text-white">{{ editandoId ? 'Editar cliente' : 'Novo cliente' }}</h2>

        <form class="flex flex-col gap-4" @submit.prevent="salvar">
          <div class="flex flex-col gap-2">
            <label for="cliente-codigo" class="text-xs font-medium text-[#93B8FF]">Código CTI</label>
            <input id="cliente-codigo" v-model.trim="form.codigo" type="text" required maxlength="50" placeholder="CTI001" :class="classeInput" />
          </div>

          <div class="flex flex-col gap-2">
            <label for="cliente-nome" class="text-xs font-medium text-[#93B8FF]">Nome da empresa</label>
            <input id="cliente-nome" v-model.trim="form.nome" type="text" required maxlength="150" :class="classeInput" />
          </div>

          <div class="flex flex-col gap-2">
            <label for="cliente-segmento" class="text-xs font-medium text-[#93B8FF]">Segmento</label>
            <input id="cliente-segmento" v-model.trim="form.segmento" type="text" required maxlength="100" list="segmentos" :class="classeInput" />
            <datalist id="segmentos">
              <option value="Indústria" /><option value="Comércio" /><option value="Serviços" /><option value="Público" />
            </datalist>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div class="flex flex-col gap-2">
              <label for="cliente-nivel" class="text-xs font-medium text-[#93B8FF]">Nível</label>
              <select id="cliente-nivel" v-model="form.nivel" required :class="classeInput">
                <option value="A">A</option><option value="B">B</option><option value="C">C</option>
              </select>
            </div>
            <div class="flex flex-col gap-2">
              <label for="cliente-faturamento" class="text-xs font-medium text-[#93B8FF]">Faturamento anual (R$)</label>
              <input id="cliente-faturamento" v-model.number="form.faturamentoAnual" type="number" min="0" step="0.01" :class="classeInput" />
            </div>
          </div>

          <div class="flex flex-col gap-2">
            <label for="cliente-consultor" class="text-xs font-medium text-[#93B8FF]">Consultor responsável</label>
            <select id="cliente-consultor" v-model="form.consultorId" :class="classeInput">
              <option :value="null">Sem consultor</option>
              <option v-for="consultor in consultores" :key="consultor.id" :value="consultor.id">{{ consultor.nome }}</option>
            </select>
          </div>

          <p v-if="erro" role="alert" class="rounded-lg border border-red-400/30 bg-red-500/10 px-3 py-2 text-xs text-red-300">{{ erro }}</p>
          <p v-if="mensagem" role="status" class="rounded-lg border border-emerald-400/30 bg-emerald-500/10 px-3 py-2 text-xs text-emerald-300">{{ mensagem }}</p>

          <div class="flex gap-2">
            <button type="submit" :disabled="salvando" class="flex-1 cursor-pointer rounded-md bg-[#2563EB] px-4 py-2.5 text-xs font-semibold text-white transition-colors hover:bg-[#1D4ED8] disabled:cursor-wait disabled:opacity-60">
              {{ salvando ? 'Salvando...' : editandoId ? 'Salvar alterações' : 'Cadastrar' }}
            </button>
            <button v-if="editandoId" type="button" class="cursor-pointer rounded-md border border-[#2250A5] px-4 py-2.5 text-xs font-semibold text-[#93B8FF] hover:border-[#22D3EE] hover:text-[#22D3EE]" @click="limparFormulario">
              Cancelar
            </button>
          </div>
        </form>
      </section>

      <!-- TABELA -->
      <section class="overflow-hidden rounded-xl border border-[#1A3972] bg-[#081333]/90">
        <div class="flex flex-wrap items-center justify-between gap-3 border-b border-[#172B5A] px-6 py-5">
          <div>
            <h2 class="text-base font-semibold text-white">Clientes cadastrados</h2>
            <p class="mt-1 text-xs text-[#5B80B8]">{{ clientesFiltrados.length }} de {{ clientes.length }} registros</p>
          </div>
          <label for="busca-cliente" class="sr-only">Buscar cliente</label>
          <input id="busca-cliente" v-model="busca" type="search" placeholder="Buscar por código, nome, segmento ou nível" class="h-9 w-full rounded-lg border border-[#2250A5] bg-[#061536] px-3 text-xs text-white outline-none focus:border-[#22D3EE] sm:w-64" />
        </div>

        <p v-if="carregando" class="px-6 py-8 text-center text-sm text-[#6E8DCE]">Carregando clientes...</p>
        <p v-else-if="erroLista" role="alert" class="px-6 py-8 text-center text-sm text-red-300">{{ erroLista }}</p>
        <p v-else-if="clientes.length === 0" class="px-6 py-8 text-center text-sm text-[#6E8DCE]">Nenhum cliente cadastrado. Cadastre ao lado ou importe uma planilha.</p>
        <p v-else-if="clientesFiltrados.length === 0" class="px-6 py-8 text-center text-sm text-[#6E8DCE]">Nenhum cliente encontrado para “{{ busca }}”.</p>

        <div v-else class="max-h-[640px] overflow-auto">
          <table class="min-w-full text-left text-xs">
            <thead class="sticky top-0 bg-[#061536] text-[10px] uppercase tracking-wider text-[#6E8DCE]">
              <tr>
                <th class="px-5 py-3 font-medium">Código</th>
                <th class="px-5 py-3 font-medium">Nome</th>
                <th class="px-5 py-3 font-medium">Segmento</th>
                <th class="px-5 py-3 font-medium">Nível</th>
                <th class="px-5 py-3 font-medium">Faturamento</th>
                <th class="px-5 py-3 font-medium">Consultor</th>
                <th class="px-5 py-3 text-right font-medium">Ações</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="cliente in clientesFiltrados" :key="cliente.id" class="border-t border-[#172B5A] text-[#93B8FF]" :class="{ 'bg-[#0C234B]': cliente.id === editandoId }">
                <td class="whitespace-nowrap px-5 py-3 text-[#22D3EE]">{{ cliente.codigo }}</td>
                <td class="px-5 py-3 text-white">{{ cliente.nome }}</td>
                <td class="px-5 py-3">{{ cliente.segmento || '—' }}</td>
                <td class="px-5 py-3">{{ cliente.nivel || '—' }}</td>
                <td class="whitespace-nowrap px-5 py-3" :title="cliente.faixaFaturamento">{{ formatarMoeda(cliente.faturamentoAnual) }}</td>
                <td class="px-5 py-3">{{ cliente.consultorNome || '—' }}</td>
                <td class="whitespace-nowrap px-5 py-3 text-right">
                  <button type="button" class="cursor-pointer rounded px-2 py-1 font-semibold text-[#22D3EE] hover:bg-[#0C2858]" @click="prepararEdicao(cliente)">Editar</button>
                  <button type="button" class="ml-1 cursor-pointer rounded px-2 py-1 font-semibold text-rose-300 hover:bg-rose-500/10" @click="excluir(cliente)">Excluir</button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { api } from '../composables/useApi'

const classeInput = 'h-11 rounded-lg border border-[#2250A5] bg-[#061536] px-3 text-sm text-white outline-none focus:border-[#22D3EE]'
const formularioVazio = () => ({ codigo: '', nome: '', segmento: '', nivel: 'A', faturamentoAnual: null, consultorId: null })

const clientes = ref([])
const consultores = ref([])
const busca = ref('')
const carregando = ref(true)
const erroLista = ref('')

const form = reactive(formularioVazio())
const editandoId = ref(null)
const salvando = ref(false)
const erro = ref('')
const mensagem = ref('')

const clientesFiltrados = computed(() => {
  const termo = busca.value.trim().toLowerCase()
  if (!termo) return clientes.value
  return clientes.value.filter((c) =>
    [c.codigo, c.nome, c.segmento, c.nivel, c.consultorNome].some((campo) => String(campo ?? '').toLowerCase().includes(termo))
  )
})

const formatarMoeda = (valor) =>
  valor === null || valor === undefined ? '—' : Number(valor).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL', maximumFractionDigits: 0 })

// READ: clientes e consultores (para o select) ao mesmo tempo.
async function carregar() {
  carregando.value = true
  erroLista.value = ''
  const [respostaClientes, respostaConsultores] = await Promise.all([api('/api/clientes'), api('/api/consultores')])
  if (respostaClientes.error) {
    erroLista.value = respostaClientes.error.message
  } else {
    clientes.value = respostaClientes.data
  }
  if (!respostaConsultores.error) {
    consultores.value = [...respostaConsultores.data].sort((a, b) => a.nome.localeCompare(b.nome, 'pt-BR'))
  }
  carregando.value = false
}

// CREATE ou UPDATE, conforme editandoId.
async function salvar() {
  erro.value = ''
  mensagem.value = ''
  salvando.value = true

  const corpo = { ...form, faturamentoAnual: form.faturamentoAnual === '' ? null : form.faturamentoAnual }
  const { error } = editandoId.value
    ? await api(`/api/clientes/${editandoId.value}`, { method: 'PUT', body: corpo })
    : await api('/api/clientes', { method: 'POST', body: corpo })

  salvando.value = false
  if (error) {
    erro.value = error.message
    return
  }

  const acao = editandoId.value ? 'atualizado' : 'cadastrado'
  limparFormulario()
  mensagem.value = `Cliente ${acao} com sucesso.`
  await carregar()
}

function prepararEdicao(cliente) {
  erro.value = ''
  mensagem.value = ''
  editandoId.value = cliente.id
  Object.assign(form, {
    codigo: cliente.codigo,
    nome: cliente.nome,
    segmento: cliente.segmento || '',
    nivel: cliente.nivel || 'A',
    faturamentoAnual: cliente.faturamentoAnual,
    consultorId: cliente.consultorId
  })
}

// DELETE com confirmação.
async function excluir(cliente) {
  if (!confirm(`Excluir o cliente ${cliente.codigo} - ${cliente.nome}?`)) return

  erro.value = ''
  mensagem.value = ''
  const { error } = await api(`/api/clientes/${cliente.id}`, { method: 'DELETE' })
  if (error) {
    erro.value = error.message
    return
  }
  if (editandoId.value === cliente.id) limparFormulario()
  mensagem.value = 'Cliente excluído.'
  await carregar()
}

function limparFormulario() {
  editandoId.value = null
  Object.assign(form, formularioVazio())
}

onMounted(carregar)
</script>
