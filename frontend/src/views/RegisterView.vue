<script setup lang="ts">
import { ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import AppLogo from '@/components/AppLogo.vue'

const auth = useAuthStore()
const router = useRouter()

const businessName = ref('')
const fullName = ref('')
const email = ref('')
const password = ref('')
const repeatPassword = ref('')
const error = ref('')
const busy = ref(false)

async function submit() {
  error.value = ''
  if (password.value !== repeatPassword.value) {
    error.value = 'The passwords are different.'
    return
  }
  busy.value = true
  try {
    await auth.register(businessName.value, fullName.value, email.value, password.value)
    router.push('/')
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <main class="container container-tight py-6">
    <AppLogo :height="60" class="d-block text-center mb-4" />

    <div class="card">
      <div class="card-body">
        <h2 class="text-center mb-4">Create an account</h2>
        <p v-if="error" class="alert alert-danger">{{ error }}</p>

        <form @submit.prevent="submit">
          <label class="form-label" for="businessName">Business name</label>
          <input id="businessName" v-model="businessName" class="form-control mb-3" maxlength="200" required />

          <label class="form-label" for="fullName">Your name (optional)</label>
          <input id="fullName" v-model="fullName" class="form-control mb-3" maxlength="200" />

          <label class="form-label" for="email">Email</label>
          <input id="email" v-model="email" type="email" class="form-control mb-3" required />

          <label class="form-label" for="password">Password (at least 8 characters)</label>
          <input
              id="password"
              v-model="password"
              type="password"
              class="form-control mb-3"
              minlength="8"
              maxlength="72"
              required
          />

          <label class="form-label" for="repeatPassword">Repeat the password</label>
          <input id="repeatPassword" v-model="repeatPassword" type="password" class="form-control mb-4" required />

          <button type="submit" class="btn btn-primary w-100" :disabled="busy">Create account</button>
        </form>
      </div>
    </div>

    <p class="text-center text-secondary mt-3">
      Already have an account? <RouterLink to="/login">Log in</RouterLink>
    </p>
  </main>
</template>