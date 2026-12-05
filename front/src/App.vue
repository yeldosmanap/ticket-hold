<script setup>
import { auth, isLoggedIn, isAdmin, isUser, logoutEverywhere } from './auth'
import { toasts, dismiss } from './toast'

function onLogout() {
  logoutEverywhere() // выход и из Keycloak (SSO), затем возврат на главную
}
</script>

<template>
  <header class="topbar">
    <div class="container topbar-inner">
      <RouterLink to="/" class="brand">🎟️ TicketHold</RouterLink>
      <nav class="nav">
        <RouterLink :to="{ name: 'events' }">События</RouterLink>
        <RouterLink v-if="isUser" :to="{ name: 'my-reservations' }">Мои брони</RouterLink>
        <RouterLink v-if="isAdmin" :to="{ name: 'admin' }">Админка</RouterLink>
      </nav>
      <div class="user">
        <template v-if="isLoggedIn">
          <span class="muted">{{ auth.session.username }}</span>
          <span v-if="auth.session.role" class="badge">{{ auth.session.role }}</span>
          <button class="btn btn-ghost" @click="onLogout">Выйти</button>
        </template>
        <RouterLink v-else :to="{ name: 'login' }" class="btn btn-primary">Войти</RouterLink>
      </div>
    </div>
  </header>

  <main class="container main">
    <RouterView />
  </main>

  <div class="toasts">
    <div v-for="t in toasts" :key="t.id" :class="['toast', `toast-${t.type}`]" @click="dismiss(t.id)">
      {{ t.message }}
    </div>
  </div>
</template>
