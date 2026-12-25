import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import LoginView from '@/views/LoginView.vue'
import DashboardView from '@/views/DashboardView.vue'
import UploadView from '@/views/UploadView.vue'
import RegisterView from '@/views/RegisterView.vue'
import CustomersView from '@/views/CustomersView.vue'

const router = createRouter({
    history: createWebHistory(import.meta.env.BASE_URL),
    routes: [
        { path: '/login', component: LoginView },
        { path: '/', component: DashboardView },
        { path: '/upload', component: UploadView },
        { path: '/register', component: RegisterView },
        { path: '/customers', component: CustomersView },
    ],
})

// the pages you can open without logging in
const publicPages = ['/login', '/register']

// every other page needs a logged-in user
router.beforeEach((to) => {
    const auth = useAuthStore()
    if (!publicPages.includes(to.path) && !auth.token) {
        return '/login'
    }
})

export default router