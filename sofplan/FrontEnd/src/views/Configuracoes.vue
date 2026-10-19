<script setup>
import { ref } from 'vue'
import logo from '../assets/logo.png'

const email = ref('')
const senhaAnterior = ref('')
const novaSenha = ref('')
const confirmarSenha = ref('')
const erro = ref('')
const sucesso = ref('')
const carregando = ref(false)

async function alterarSenha() {
  erro.value = ''
  sucesso.value = ''

  if (novaSenha.value !== confirmarSenha.value) {
    erro.value = 'A nova senha e a confirmação não coincidem.'
    return
  }

  carregando.value = true
  try {
    const apiUrl = import.meta.env.VITE_API_URL ?? ''
    const response = await fetch(`${apiUrl}/api/auth/password/change`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        email: email.value,
        senhaAnterior: senhaAnterior.value,
        novaSenha: novaSenha.value,
      }),
    })

    if (!response.ok) {
      erro.value = response.status === 401
        ? 'E-mail ou senha anterior inválidos.'
        : response.status === 502
          ? 'O Back-End não está respondendo. Inicie o servidor na porta 8080.'
          : 'Não foi possível alterar a senha. Verifique os dados e tente novamente.'
      return
    }

    senhaAnterior.value = ''
    novaSenha.value = ''
    confirmarSenha.value = ''
    sucesso.value = 'Senha alterada com sucesso.'
  } catch {
    erro.value = 'Não foi possível acessar a API. Confirme que o Back-End está iniciado na porta 8080.'
  } finally {
    carregando.value = false
  }
}
</script>

<template>
  <div class="min-h-screen bg-[#030D24] text-white [background-image:radial-gradient(circle_at_18%_0%,rgba(37,99,235,0.18),transparent_34%),radial-gradient(circle_at_90%_30%,rgba(34,211,238,0.07),transparent_28%)]">
    <main class="mx-auto max-w-[1152px] px-5 pb-12 pt-9 lg:px-8 lg:pt-11">
      <div class="mb-8">
        <p class="mb-2 text-[10px] font-semibold uppercase tracking-[0.25em] text-[#22D3EE]">Conta</p>
        <h1 class="text-3xl font-bold tracking-tight text-[#EAF1FF]">Configurações</h1>
        <p class="mt-2 text-sm text-[#6E8DCE]">Altere a senha da sua conta SOFTPLAN.</p>
      </div>

      <form
        @submit.prevent="alterarSenha"
        class="max-w-2xl rounded-xl border border-[#1A3972] bg-[#081333]/90 p-6 shadow-[0_18px_50px_rgba(0,0,0,0.12)] sm:p-8"
      >
        <div class="mb-6 flex items-center gap-3">
          <img :src="logo" alt="Logo SOFTPLAN" class="h-10 w-10 rounded-lg object-cover" />
          <h2 class="text-lg font-semibold text-white">Alterar senha</h2>
        </div>

        <div class="flex flex-col gap-4">
          <label class="flex flex-col gap-2 text-xs font-medium text-[#93B8FF]">
            E-mail cadastrado
            <input
              v-model="email"
              type="email"
              autocomplete="username"
              required
              class="h-11 rounded-lg border border-[#2250A5] bg-[#061536] px-3 text-sm text-white outline-none focus:border-[#22D3EE]"
            />
          </label>
          <label class="flex flex-col gap-2 text-xs font-medium text-[#93B8FF]">
            Senha anterior
            <input
              v-model="senhaAnterior"
              type="password"
              autocomplete="current-password"
              required
              maxlength="72"
              class="h-11 rounded-lg border border-[#2250A5] bg-[#061536] px-3 text-sm text-white outline-none focus:border-[#22D3EE]"
            />
          </label>
          <label class="flex flex-col gap-2 text-xs font-medium text-[#93B8FF]">
            Nova senha (mínimo 8 caracteres)
            <input
              v-model="novaSenha"
              type="password"
              autocomplete="new-password"
              minlength="8"
              maxlength="72"
              required
              class="h-11 rounded-lg border border-[#2250A5] bg-[#061536] px-3 text-sm text-white outline-none focus:border-[#22D3EE]"
            />
          </label>
          <label class="flex flex-col gap-2 text-xs font-medium text-[#93B8FF]">
            Confirmar nova senha
            <input
              v-model="confirmarSenha"
              type="password"
              autocomplete="new-password"
              minlength="8"
              maxlength="72"
              required
              class="h-11 rounded-lg border border-[#2250A5] bg-[#061536] px-3 text-sm text-white outline-none focus:border-[#22D3EE]"
            />
          </label>
        </div>

        <p v-if="erro" role="alert" class="mt-4 text-sm text-rose-300">{{ erro }}</p>
        <p v-if="sucesso" role="status" class="mt-4 text-sm text-emerald-300">{{ sucesso }}</p>

        <button
          type="submit"
          :disabled="carregando"
          class="mt-6 rounded-lg bg-[#2563EB] px-5 py-3 text-sm font-semibold text-white transition hover:bg-[#22D3EE] hover:text-[#030D24] disabled:cursor-wait disabled:opacity-60"
        >
          {{ carregando ? 'Salvando...' : 'Salvar nova senha' }}
        </button>
      </form>
    </main>
  </div>
</template>
