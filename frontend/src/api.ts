import router from '@/router'
import { useAuthStore } from '@/stores/auth'

export async function apiGet(path: string) {
    const auth = useAuthStore()
    const response = await fetch('/api/v1' + path, {
        headers: { Authorization: 'Bearer ' + auth.token },
    })
    // the token expired (after 15 minutes): back to the login page
    if (response.status === 401) {
        auth.logout()
        router.push({ path: '/login', query: { expired: 'true' } })
        throw new Error('Your session expired.')
    }
    if (!response.ok) {
        throw new Error('Something went wrong (error ' + response.status + ').')
    }
    return response.json()
}