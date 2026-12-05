import { createRouter, createWebHistory } from 'vue-router'
import { auth, authReady } from './auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'events', component: () => import('./views/EventsView.vue') },
    { path: '/events/:id', name: 'event-seats', component: () => import('./views/EventSeatsView.vue'), props: true },
    {
      path: '/reservations',
      name: 'my-reservations',
      component: () => import('./views/MyReservationsView.vue'),
      meta: { requiresAuth: true },
    },
    {
      path: '/admin',
      name: 'admin',
      component: () => import('./views/AdminView.vue'),
      meta: { requiresAuth: true },
    },
    { path: '/login', name: 'login', component: () => import('./views/LoginView.vue') },
    // Сюда Keycloak возвращает пользователя с ?code=...&state=... после входа
    { path: '/callback', name: 'callback', component: () => import('./views/CallbackView.vue') },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
})

router.beforeEach(async (to) => {
  await authReady // дождаться восстановления сессии из sessionStorage
  if (to.meta.requiresAuth && !auth.session) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
})

export default router
