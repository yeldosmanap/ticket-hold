<script setup>
import { ref } from 'vue'
import { useRoute } from 'vue-router'
import { login } from '../auth'

const route = useRoute()
const loading = ref(false)
const error = ref('')

async function submit() {
  loading.value = true
  error.value = ''
  try {
    await login(route.query.redirect || '/')
  } catch (e) {
    loading.value = false
    error.value = `Keycloak недоступен: ${e.message}. Запущен ли он (docker compose up -d keycloak)?`
  }
}
</script>

<template>
  <section class="card narrow">
    <h1>Вход</h1>
    <p class="muted">Аутентификация через Keycloak (OAuth2 / OpenID Connect, Authorization Code + PKCE).</p>

    <button class="btn btn-primary" :disabled="loading" @click="submit">
      {{ loading ? 'Переходим в Keycloak…' : 'Войти через Keycloak' }}
    </button>
    <p v-if="error" class="error">{{ error }}</p>

    <details class="idem">
      <summary>Тестовые пользователи</summary>
      <ul class="hint">
        <li><code>user</code> / <code>user</code>: USER</li>
        <li><code>user2</code> / <code>user2</code>: USER (для проверки конкурентности и чужих броней)</li>
        <li><code>admin</code> / <code>admin</code>: ADMIN</li>
      </ul>
    </details>
  </section>
</template>
