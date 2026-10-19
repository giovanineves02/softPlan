<template>
  <div v-if="mostrarMenu" class="min-h-screen bg-[#030D24] md:flex">
    <Sidebar />
    <main class="min-h-screen min-w-0 flex-1">
      <RouterView />
    </main>
  </div>
  <RouterView v-else />
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import Sidebar from './components/Sidebar.vue'

const route = useRoute()
const mostrarMenu = computed(() => !['Home', 'Login'].includes(route.name))
</script>
