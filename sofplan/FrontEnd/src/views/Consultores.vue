<!-- Cadastro de Consultores: CRUD completo (Create, Read, Update, Delete) com o Back-End Java. -->
<template>
  <div>
    <header class="mb-7">
      <p class="mb-3 text-[10px] font-semibold uppercase tracking-[0.28em] text-[#22D3EE]">Cadastros</p>
      <h1 class="text-3xl font-bold tracking-tight text-white md:text-4xl">Consultores</h1>
      <p class="mt-3 max-w-2xl text-sm leading-6 text-[#6E8DCE]">Cadastre, edite e remova os consultores responsáveis pelos clientes.</p>
    </header>

    <div class="grid gap-4 xl:grid-cols-[360px_minmax(0,1fr)]">
      <!-- FORMULÁRIO: o v-model liga cada input ao objeto form -->
      <section class="h-fit rounded-xl border border-[#1A3972] bg-[#081333]/90 p-6">
        <h2 class="mb-5 text-base font-semibold text-white">{{ editandoId ? 'Editar consultor' : 'Novo consultor' }}</h2>

        <form class="flex flex-col gap-4" @submit.prevent="salvar">
          <div class="flex flex-col gap-2">
            <label for="nome" class="text-xs font-medium text-[#93B8FF]">Nome</label>
            <input id="nome" v-model.trim="form.nome" type="text" required maxlength="120" :class="classeInput" />
          </div>

          <div class="flex flex-col gap-2">
            <label for="matricula" class="text-xs font-medium text-[#93B8FF]">Matrícula</label>
            <input id="matricula" v-model.trim="form.matricula" type="text" required maxlength="30" :class="classeInput" />
          </div>

          <div class="flex flex-col gap-2">
            <label for="email" class="text-xs font-medium text-[#93B8FF]">E-mail</label>
            <input id="email" v-model.trim="form.email" type="email" required autocomplete="off" :class="classeInput" />
          </div>

          <div class="flex flex-col gap-2">
            <label for="senha" class="text-xs font-medium text-[#93B8FF]">
              {{ editandoId ? 'Nova senha' : 'Senha' }} (mínimo 8 caracteres)
            </label>
            <input id="senha" v-model="form.senha" type="password" required minlength="8" maxlength="72" autocomplete="new-password" :class="classeInput" />
            <p v-if="editandoId" class="text-[11px] text-[#5B80B8]">O Back-End exige informar a senha também ao editar.</p>
          </div>

          <p v-if="erro" role="alert" class="rounded-lg border border-red-400/30 bg-red-500/10 px-3 py-2 text-xs text-red-300">{{ erro }}</p>
          <p v-if="mensagem" role="status" class="rounded-lg border border-emerald-400/30 bg-emerald-500/10 px-3 py-2 text-xs text-emerald-300">{{ mensagem }}</p>

          <div class="flex gap-2">
            <button type="submit" :disabled="salvando" class="flex-1 cursor-pointer rounded-md bg-[#2563EB] px-4 py-2.5 text-xs font-semibold text-white transition-colors hover:bg-[#1D4ED8] disabled:cursor-wait disabled:opacity-60">
              {{ salvando ? 'Salvando...' : editandoId ? 'Salvar alterações' : 'Cadastrar' }}
            </button>
            <!-- v-if: o botão Cancelar só aparece durante uma edição -->
            <button v-if="editandoId" type="button" class="cursor-pointer rounded-md border border-[#2250A5] px-4 py-2.5 text-xs font-semibold text-[#93B8FF] hover:border-[#22D3EE] hover:text-[#22D3EE]" @click="limparFormulario">
              Cancelar
            </button>
          </div>
        </form>
      </section>

      <!-- TABELA: o v-for cria uma linha para cada consultor vindo da API -->
      <section class="overflow-hidden rounded-xl border border-[#1A3972] bg-[#081333]/90">
        <div class="flex flex-wrap items-center justify-between gap-3 border-b border-[#172B5A] px-6 py-5">
          <div>
            <h2 class="text-base font-semibold text-white">Consultores cadastrados</h2>
            <p class="mt-1 text-xs text-[#5B80B8]">{{ consultoresFiltrados.length }} de {{ consultores.length }} registros</p>
          </div>
          <label for="busca" class="sr-only">Buscar consultor</label>
          <input id="busca" v-model="busca" type="search" placeholder="Buscar por nome, matrícula ou e-mail" class="h-9 w-full rounded-lg border border-[#2250A5] bg-[#061536] px-3 text-xs text-white outline-none focus:border-[#22D3EE] sm:w-64" />
        </div>

        <p v-if="carregando" class="px-6 py-8 text-center text-sm text-[#6E8DCE]">Carregando consultores...</p>
        <p v-else-if="erroLista" role="alert" class="px-6 py-8 text-center text-sm text-red-300">{{ erroLista }}</p>
        <p v-else-if="consultores.length === 0" class="px-6 py-8 text-center text-sm text-[#6E8DCE]">Nenhum consultor cadastrado ainda.</p>
        <p v-else-if="consultoresFiltrados.length === 0" class="px-6 py-8 text-center text-sm text-[#6E8DCE]">Nenhum consultor encontrado para “{{ busca }}”.</p>

        <div v-else class="overflow-x-auto">
          <table class="min-w-full text-left text-xs">
            <thead class="bg-[#061536] text-[10px] uppercase tracking-wider text-[#6E8DCE]">
              <tr>
                <th class="px-5 py-3 font-medium">Nome</th>
                <th class="px-5 py-3 font-medium">Matrícula</th>
                <th class="px-5 py-3 font-medium">E-mail</th>
                <th class="px-5 py-3 text-right font-medium">Ações</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="consultor in consultoresFiltrados" :key="consultor.id" class="border-t border-[#172B5A] text-[#93B8FF]" :class="{ 'bg-[#0C234B]': consultor.id === editandoId }">
                <td class="px-5 py-3 text-white">{{ consultor.nome }}</td>
                <td class="px-5 py-3">{{ consultor.matricula }}</td>
                <td class="px-5 py-3">{{ consultor.email }}</td>
                <td class="whitespace-nowrap px-5 py-3 text-right">
                  <button type="button" class="cursor-pointer rounded px-2 py-1 font-semibold text-[#22D3EE] hover:bg-[#0C2858]" @click="prepararEdicao(consultor)">Editar</button>
                  <button type="button" class="ml-1 cursor-pointer rounded px-2 py-1 font-semibold text-rose-300 hover:bg-rose-500/10" @click="excluir(consultor)">Excluir</button>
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

// Estado da lista: o array que veio do Back-End. Se mudar, a tabela atualiza sozinha.
const consultores = ref([])
const busca = ref('')
const carregando = ref(true)
const erroLista = ref('')

// Estado do formulário: o que o usuário digita (ligado aos inputs pelo v-model).
const form = reactive({ nome: '', matricula: '', email: '', senha: '' })
// Se editandoId estiver vazio, é um cadastro novo. Se tiver um id, é uma edição.
const editandoId = ref(null)
const salvando = ref(false)
const erro = ref('')
const mensagem = ref('')

const consultoresFiltrados = computed(() => {
  const termo = busca.value.trim().toLowerCase()
  if (!termo) return consultores.value
  return consultores.value.filter((c) =>
    [c.nome, c.matricula, c.email].some((campo) => String(campo ?? '').toLowerCase().includes(termo))
  )
})

// READ: busca todos os consultores.
async function carregar() {
  carregando.value = true
  erroLista.value = ''
  const { data, error } = await api('/api/consultores')
  if (error) {
    erroLista.value = error.message
  } else {
    consultores.value = [...data].sort((a, b) => a.nome.localeCompare(b.nome, 'pt-BR'))
  }
  carregando.value = false
}

// CREATE ou UPDATE: decide pelo editandoId.
async function salvar() {
  erro.value = ''
  mensagem.value = ''
  salvando.value = true

  const { error } = editandoId.value
    ? await api(`/api/consultores/${editandoId.value}`, { method: 'PUT', body: { ...form } })
    : await api('/api/consultores', { method: 'POST', body: { ...form } })

  salvando.value = false

  if (error) {
    erro.value = error.message
    return
  }

  const acao = editandoId.value ? 'atualizado' : 'cadastrado'
  limparFormulario()
  mensagem.value = `Consultor ${acao} com sucesso.`
  await carregar()
}

// Preenche o formulário com os dados da linha clicada.
function prepararEdicao(consultor) {
  erro.value = ''
  mensagem.value = ''
  editandoId.value = consultor.id
  Object.assign(form, { nome: consultor.nome, matricula: consultor.matricula, email: consultor.email, senha: '' })
}

// DELETE: remove o consultor depois de confirmar.
async function excluir(consultor) {
  if (!confirm(`Excluir o consultor ${consultor.nome}?`)) return

  erro.value = ''
  mensagem.value = ''
  const { error } = await api(`/api/consultores/${consultor.id}`, { method: 'DELETE' })
  if (error) {
    erro.value = error.message
    return
  }

  if (editandoId.value === consultor.id) limparFormulario()
  mensagem.value = 'Consultor excluído.'
  await carregar()
}

function limparFormulario() {
  editandoId.value = null
  Object.assign(form, { nome: '', matricula: '', email: '', senha: '' })
}

// Quando a página abre, carrega a lista.
onMounted(carregar)
</script>
