<script setup>
import { reactive, ref, onMounted } from 'vue'
import { api } from '../api'
import { describeError } from '../api/http'
import { formatDate } from '../format'

const filters = reactive({ from: '', to: '' })
const page = ref(0)
const size = 12
const result = ref({ items: [], page: 0, totalPages: 1, totalElements: 0 })
const loading = ref(false)
const error = ref('')

async function load(p = 0) {
  loading.value = true
  error.value = ''
  try {
    result.value = await api.listEvents({ from: filters.from, to: filters.to, page: p, size })
    page.value = result.value.page ?? p
  } catch (e) {
    error.value = describeError(e)
  } finally {
    loading.value = false
  }
}

function reset() {
  filters.from = ''
  filters.to = ''
  load(0)
}

onMounted(() => load(0))
</script>

<template>
  <section>
    <div class="page-head">
      <h1>Мероприятия в продаже</h1>
      <form class="filters" @submit.prevent="load(0)">
        <label>С <input v-model="filters.from" type="date" /></label>
        <label>По <input v-model="filters.to" type="date" /></label>
        <button class="btn btn-primary">Найти</button>
        <button type="button" class="btn btn-ghost" @click="reset">Сбросить</button>
      </form>
    </div>

    <p v-if="error" class="error">{{ error }}</p>
    <p v-else-if="loading" class="muted">Загрузка…</p>
    <p v-else-if="!result.items.length" class="muted">Нет мероприятий в продаже за выбранный период.</p>

    <div class="grid">
      <RouterLink
        v-for="e in result.items"
        :key="e.id"
        :to="{ name: 'event-seats', params: { id: e.id }, query: { name: e.name } }"
        class="card event-card"
      >
        <div class="event-date">{{ formatDate(e.date) }}</div>
        <div class="event-name">{{ e.name }}</div>
        <span :class="['badge', `status-${e.status}`]">{{ e.status }}</span>
      </RouterLink>
    </div>

    <div v-if="result.totalPages > 1" class="pager">
      <button class="btn btn-ghost" :disabled="page <= 0 || loading" @click="load(page - 1)">← Назад</button>
      <span class="muted">Стр. {{ page + 1 }} из {{ result.totalPages }} · всего {{ result.totalElements }}</span>
      <button class="btn btn-ghost" :disabled="page + 1 >= result.totalPages || loading" @click="load(page + 1)">
        Вперёд →
      </button>
    </div>
  </section>
</template>
