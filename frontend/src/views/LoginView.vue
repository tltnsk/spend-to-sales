<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import AppLogo from '@/components/AppLogo.vue'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

const email = ref('')
const password = ref('')
const error = ref('')

async function submit() {
  error.value = ''
  try {
    await auth.login(email.value, password.value)
    router.push('/')
  } catch (e) {
    error.value = (e as Error).message
  }
}
</script>
<template>
  <main class="container container-tight py-6">
    <AppLogo :height="60" class="d-block text-center mb-4" />

    <div class="card">
      <div class="card-body">
        <h2 class="text-center mb-4">Log in to your account</h2>
        <p v-if="route.query.expired" class="alert alert-info">
          Your session expired. Please log in again.
        </p>
        <p v-if="error" class="alert alert-danger">{{ error }}</p>

        <form @submit.prevent="submit">
          <label class="form-label" for="email">Email</label>
          <input id="email" v-model="email" type="email" class="form-control mb-3" required />

          <label class="form-label" for="password">Password</label>
          <input id="password" v-model="password" type="password" class="form-control mb-4" required />

          <button type="submit" class="btn btn-primary w-100">Log in</button>
        </form>
      </div>
    </div>
    <p class="text-center text-secondary mt-3">
      No account yet? <RouterLink to="/register">Create one</RouterLink>
    </p>
  </main>
</template>