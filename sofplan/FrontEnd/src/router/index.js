import { createRouter, createWebHistory } from 'vue-router'
import Home from '../views/Landing.vue'
import Login from '../views/Login.vue'
import Upload from '../views/upload.vue'
import Relatorio from '../views/Relatorio.vue'
import Dashboard from '../views/Dashboard.vue'
import Configuracoes from '../views/Configuracoes.vue'
const routes = [
 {
   path: '/',
   name: 'Home',
  component: Home
 },
 {
   path: '/login',
   name: 'Login',
   component: Login
 },
 {
   path: '/upload',
   name: 'Upload',
   component: Upload,
   meta: { requiresAuth: true }
 },
 {
   path: '/relatorio',
   name: 'Relatorio',
   component: Relatorio,
   meta: { requiresAuth: true }
 },
 {
   path: '/dashboard',
   name: 'Dashboard',
   component: Dashboard,
   meta: { requiresAuth: true }
 },
 {
   path: '/configuracoes',
   name: 'Configuracoes',
   component: Configuracoes,
   meta: { requiresAuth: true }
 }
]
const router = createRouter({
 history: createWebHistory(),
 routes
})

router.beforeEach((to) => {
  if (to.meta.requiresAuth && !localStorage.getItem('softplan_token')) {
    return { name: 'Login', replace: true }
  }
})

export default router