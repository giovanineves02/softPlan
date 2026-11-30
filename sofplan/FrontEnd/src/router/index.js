import { createRouter, createWebHistory } from 'vue-router'
import Home from '../views/Landing.vue'
import Login from '../views/Login.vue'
import { estaLogado } from '../composables/useApi'

// Rotas públicas: qualquer pessoa acessa.
// Rotas privadas: meta.requiresAuth = true -> só abre com login.
// As páginas privadas usam import() (lazy loading): só são baixadas quando o usuário abre.
const routes = [
  { path: '/', name: 'Home', component: Home },
  { path: '/login', name: 'Login', component: Login },
  {
    path: '/dashboard',
    name: 'Dashboard',
    component: () => import('../views/Dashboard.vue'),
    meta: { requiresAuth: true, titulo: 'Dashboard' }
  },
  {
    path: '/upload',
    name: 'Upload',
    component: () => import('../views/upload.vue'),
    meta: { requiresAuth: true, titulo: 'Importar planilha' }
  },
  {
    path: '/relatorio',
    name: 'Relatorio',
    component: () => import('../views/Relatorio.vue'),
    meta: { requiresAuth: true, titulo: 'Relatório' }
  },
  {
    path: '/clientes',
    name: 'Clientes',
    component: () => import('../views/Clientes.vue'),
    meta: { requiresAuth: true, titulo: 'Clientes' }
  },
  {
    path: '/consultores',
    name: 'Consultores',
    component: () => import('../views/Consultores.vue'),
    meta: { requiresAuth: true, titulo: 'Consultores' }
  },
  {
    path: '/configuracoes',
    name: 'Configuracoes',
    component: () => import('../views/Configuracoes.vue'),
    meta: { requiresAuth: true, titulo: 'Configurações' }
  },
  // Qualquer endereço que não existe cai aqui (página 404).
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('../views/NotFound.vue'),
    meta: { titulo: 'Página não encontrada' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to) {
    if (to.hash) return { el: to.hash, behavior: 'smooth' }
    return { top: 0 }
  }
})

// Router Guard: o "segurança" que verifica o login antes de abrir cada página.
router.beforeEach((to) => {
  const logado = estaLogado()

  if (to.meta.requiresAuth && !logado) {
    return { name: 'Login', query: { redirect: to.fullPath }, replace: true }
  }

  // Quem já está logado não precisa ver a tela de login de novo.
  if (to.name === 'Login' && logado) {
    return { name: 'Dashboard', replace: true }
  }
})

router.afterEach((to) => {
  document.title = to.meta.titulo ? `${to.meta.titulo} · SOFTPLAN` : 'SOFTPLAN'
})

export default router
