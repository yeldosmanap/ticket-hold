<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { completeLogin } from '../auth'

const router = useRouter()
const error = ref('')

onMounted(async () => {
  try {
    const target = await completeLogin()
    router.replace(target)
  } catch (e) {
    error.value = e.message
  }
})
</script>

<template>
  <section class="card narrow">
    <template v-if="error">
      <h1>Не удалось войти</h1>
      <p class="error">{{ error }}</p>
      <RouterLink :to="{ name: 'login' }" class="btn btn-primary">Попробовать снова</RouterLink>
    </template>
    <p v-else class="muted">Завершаем вход…</p>
  </section>
</template>
