<!-- Arquivo principal: escolhe o layout de acordo com a rota. -->
<!-- Páginas privadas (meta.requiresAuth) ganham o AppLayout com Sidebar; as públicas aparecem sozinhas. -->
<template>
  <AppLayout v-if="route.meta.requiresAuth">
    <RouterView />
  </AppLayout>
  <RouterView v-else />
</template>

<script setup>
import { useRoute } from 'vue-router'
import AppLayout from './layouts/AppLayout.vue'

const route = useRoute()
</script>
