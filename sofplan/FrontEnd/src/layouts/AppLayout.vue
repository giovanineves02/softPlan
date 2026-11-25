<!-- Esqueleto da área logada: menu lateral fixo + espaço onde as páginas aparecem. -->
<template>
  <div class="min-h-screen bg-[#030D24] md:flex">
    <Sidebar />
    <main class="min-h-screen min-w-0 flex-1 bg-[#030D24] text-white [background-image:radial-gradient(circle_at_18%_0%,rgba(37,99,235,0.18),transparent_34%),radial-gradient(circle_at_90%_30%,rgba(34,211,238,0.07),transparent_28%)]">
      <div class="mx-auto max-w-[1152px] px-5 pb-12 pt-9 lg:px-8 lg:pt-11">
        <slot />
      </div>
    </main>
  </div>
</template>

<script setup>
import Sidebar from '../components/Sidebar.vue'
</script>
