// Conexão do Front-End com o Back-End Java (Spring).
// Faz o mesmo papel do "useSupabase.js" das aulas: é o "cabo de rede" do projeto.
// Todas as telas chamam a API por aqui, então a URL e o token ficam em um só lugar.

const TOKEN_KEY = 'softplan_token'

// Em desenvolvimento fica vazio e o proxy do vite.config.js envia /api para a porta 8080.
// Em produção (Vercel) configure VITE_API_URL com o endereço do Back-End.
const baseUrl = (import.meta.env.VITE_API_URL || '').replace(/\/$/, '')

export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function salvarToken(token) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function removerToken() {
  localStorage.removeItem(TOKEN_KEY)
}

// O JWT guarda a data de expiração (exp) dentro dele. Se já passou, a sessão acabou.
export function estaLogado() {
  const token = getToken()
  if (!token) return false

  try {
    const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')))
    if (payload.exp && payload.exp * 1000 < Date.now()) {
      removerToken()
      return false
    }
    return true
  } catch {
    removerToken()
    return false
  }
}

// Função única para conversar com a API.
// Retorna { data, error }, no mesmo formato do Supabase visto em aula.
// sairSe401: false para rotas em que 401 significa "senha errada", não "sessão vencida".
export async function api(caminho, { method = 'GET', body, sairSe401 = true } = {}) {
  const token = getToken()

  try {
    const response = await fetch(`${baseUrl}${caminho}`, {
      method,
      headers: {
        ...(body !== undefined ? { 'Content-Type': 'application/json' } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {})
      },
      body: body !== undefined ? JSON.stringify(body) : undefined
    })

    const data = response.status === 204 ? null : await response.json().catch(() => null)

    if (!response.ok) {
      // 401 = token inválido ou vencido: limpa a sessão e volta para o login.
      if (response.status === 401 && token && sairSe401) {
        removerToken()
        window.location.assign('/login')
      }
      return { data: null, error: { status: response.status, message: mensagemDeErro(response.status, data) } }
    }

    return { data, error: null }
  } catch {
    return {
      data: null,
      error: { status: 0, message: 'Não foi possível acessar a API. Confirme que o Back-End está iniciado na porta 8080.' }
    }
  }
}

function mensagemDeErro(status, data) {
  if (data?.message && data.message !== 'No message available') return data.message
  if (data?.mensagem) return data.mensagem
  if (status === 400) return 'Dados inválidos. Confira os campos e tente novamente.'
  if (status === 401) return 'Usuário ou senha inválidos.'
  if (status === 403) return 'Você não tem permissão para esta ação.'
  if (status === 404) return 'Registro não encontrado.'
  if (status === 409) return 'Já existe um registro com esses dados.'
  if (status === 502) return 'O Back-End não está respondendo. Inicie o servidor na porta 8080.'
  return `Erro inesperado (HTTP ${status}).`
}
