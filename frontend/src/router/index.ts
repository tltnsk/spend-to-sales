import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import LoginView from '@/views/LoginView.vue'
import DashboardView from '@/views/DashboardView.vue'
import UploadView from '@/views/UploadView.vue'

const router = createRouter({
    history: createWebHistory(import.meta.env.BASE_URL),
    routes: [
        { path: '/login', component: LoginView },
        { path: '/', component: DashboardView },
        { path: '/upload', component: UploadView },
    ],
})

// every page except login needs a logged-in user
router.beforeEach((to) => {
    const auth = useAuthStore()
    if (to.path !== '/login' && !auth.token) {
        return '/login'
    }
})

export default router