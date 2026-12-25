import { ref } from 'vue'
import { defineStore } from 'pinia'

// remembers who is logged in
export const useAuthStore = defineStore('auth', () => {
    // it's kept in localStorage so refreshing the page doesn't log the use out
    const token = ref(localStorage.getItem('token'))

    async function login(email: string, password: string) {
        const response = await fetch('/api/v1/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ email, password }),
        })
        if (response.status === 401) {
            throw new Error('Wrong email or password.')
        }
        if (!response.ok) {
            throw new Error('Login failed (error ' + response.status + ').')
        }
        const data = await response.json()
        token.value = data.accessToken
        localStorage.setItem('token', data.accessToken)
    }

    // creates the account and logs in right away
    async function register(businessName: string, fullName: string, email: string, password: string) {
        const response = await fetch('/api/v1/auth/register', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ businessName, fullName, email, password }),
        })
        if (response.status === 409) {
            throw new Error('This email already has an account.')
        }
        if (!response.ok) {
            throw new Error('Could not create the account (error ' + response.status + ').')
        }
        await login(email, password)
    }

    function logout() {
        token.value = null
        localStorage.removeItem('token')
    }

    return { token, login, register, logout }
})