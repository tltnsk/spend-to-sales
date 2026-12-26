import router from '@/router'
import { useAuthStore } from '@/stores/auth'

export function apiGet(path: string) {
    return send(path, { method: 'GET' })
}

// form = the file and its fields
export function apiPost(path: string, form?: FormData) {
    return send(path, { method: 'POST', body: form })
}

export function apiPostJson(path: string, data: object) {
    return send(path, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(data),
    })
}

export function apiPut(path: string, data: object) {
    return send(path, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(data),
    })
}

// every request goes through here, it adds the token and handles errors
async function send(path: string, options: RequestInit) {
    const auth = useAuthStore()
    const headers = new Headers(options.headers)
    headers.set('Authorization', 'Bearer ' + auth.token)
    const response = await fetch('/api/v1' + path, { ...options, headers })

    // the token expired (after 8 hours): back to the login page
    if (response.status === 401) {
        auth.logout()
        router.push({ path: '/login', query: { expired: 'true' } })
        throw new Error('Your session expired.')
    }
    if (!response.ok) {
        // show the backend's own message, if it sent one
        const problem = await response.json().catch(() => null)
        throw new Error(problem?.message || 'Something went wrong (error ' + response.status + ').')
    }
    return response.json()
}