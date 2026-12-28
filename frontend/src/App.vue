<script setup lang="ts">
import { RouterLink, RouterView, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { ref, watchEffect } from 'vue'
import { IconLayoutDashboard, IconLogout, IconMoon, IconSun, IconUpload, IconUsers } from '@tabler/icons-vue'
import AppLogo from '@/components/AppLogo.vue'

const auth = useAuthStore()
const router = useRouter()

function logout() {
  auth.logout()
  router.push('/login')
}

// dark or light colors, the browser remembers the choice
const theme = ref(localStorage.getItem('theme') ?? 'dark')

// runs at the start and every time the theme changes
watchEffect(() => {
  document.documentElement.setAttribute('data-bs-theme', theme.value)
  localStorage.setItem('theme', theme.value)
})

function switchTheme() {
  theme.value = theme.value === 'dark' ? 'light' : 'dark'
}
</script>

<template>
  <div class="page">
    <!-- the bar at the top, only for logged-in users -->
    <header v-if="auth.token" class="navbar navbar-expand">
      <div class="container-xl">
        <AppLogo :height="30" class="navbar-brand" />
        <!-- on a phone we show only the icons, so everything fits -->
        <nav class="navbar-nav me-auto">
          <RouterLink to="/" class="nav-link px-2" active-class="text-primary" title="Dashboard">
            <IconLayoutDashboard class="icon me-md-1" />
            <span class="d-none d-md-inline">Dashboard</span>
          </RouterLink>
          <RouterLink to="/customers" class="nav-link px-2" active-class="text-primary" title="Customers">
            <IconUsers class="icon me-md-1" />
            <span class="d-none d-md-inline">Customers</span>
          </RouterLink>
          <RouterLink to="/upload" class="nav-link px-2" active-class="text-primary" title="Upload">
            <IconUpload class="icon me-md-1" />
            <span class="d-none d-md-inline">Upload</span>
          </RouterLink>
        </nav>
        <button class="btn btn-icon me-2" title="Change the colors" @click="switchTheme">
          <IconSun v-if="theme === 'dark'" class="icon" />
          <IconMoon v-else class="icon" />
        </button>
        <button class="btn btn-icon" title="Log out" @click="logout">
          <IconLogout class="icon" />
        </button>
      </div>
    </header>
    <!-- shows the page that matches the URL -->
    <RouterView />
  </div>
</template>
<style>
.table thead th {
  text-transform: none;
  letter-spacing: normal;
  font-size: 0.875rem;
  font-weight: 600;
  color: inherit;
}
</style>