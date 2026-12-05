<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../api'
import { describeError } from '../api/http'
import { formatDate, formatMoney } from '../format'
import { toast } from '../toast'
import Countdown from '../components/Countdown.vue'

const items = ref([])
const loading = ref(true)
const error = ref('')
const busy = ref(null) // id брони, по которой идёт запрос

async function load() {
  try {
    const list = await api.myReservations()
    items.value = list.sort((a, b) => String(b.createdAt ?? b.id).localeCompare(String(a.createdAt ?? a.id)))
    error.value = ''
  } catch (e) {
    error.value = describeError(e)
  } finally {
    loading.value = false
  }
}

async function act(r, action) {
  busy.value = r.id
  try {
    if (action === 'confirm') {
      await api.confirm(r.id)
      toast('Покупка подтверждена', 'success')
    } else {
      await api.cancel(r.id)
      toast('Бронь отменена', 'success')
    }
  } catch (e) {
    toast(e.status === 410 ? 'Бронь уже истекла (410 Gone)' : describeError(e), 'error')
  } finally {
    busy.value = null
    load()
  }
}

function seatsText(r) {
  if (!r.seats.length) return '—'
  return r.seats
    .map((s) => (s.row !== undefined ? `${s.row}-${s.number}` : `#${s.id}`))
    .join(', ')
}

onMounted(load)
</script>

<template>
  <section>
    <div class="page-head">
      <h1>Мои брони</h1>
      <button class="btn btn-ghost" @click="load">Обновить</button>
    </div>

    <p v-if="error" class="error">{{ error }}</p>
    <p v-else-if="loading" class="muted">Загрузка…</p>
    <p v-else-if="!items.length" class="muted">Броней пока нет.</p>

    <div v-else class="table-wrap">
      <table class="table">
        <thead>
          <tr>
            <th>Бронь</th>
            <th>Мероприятие</th>
            <th>Места (ряд-место)</th>
            <th>Сумма</th>
            <th>Статус</th>
            <th></th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="r in items" :key="r.id">
            <td><code>{{ String(r.id).slice(0, 8) }}</code><div class="muted small">{{ formatDate(r.createdAt) }}</div></td>
            <td>
              <RouterLink v-if="r.eventId" :to="{ name: 'event-seats', params: { id: r.eventId } }">
                {{ r.eventName ?? `#${r.eventId}` }}
              </RouterLink>
            </td>
            <td>{{ seatsText(r) }}</td>
            <td>{{ formatMoney(r.total) }}</td>
            <td>
              <span :class="['badge', `status-${r.status}`]">{{ r.status }}</span>
              <div v-if="r.status === 'ACTIVE' && r.expiresAt"><Countdown :until="r.expiresAt" /></div>
            </td>
            <td class="actions">
              <template v-if="r.status === 'ACTIVE'">
                <button class="btn btn-primary btn-sm" :disabled="busy === r.id" @click="act(r, 'confirm')">Оплатить</button>
                <button class="btn btn-ghost btn-sm" :disabled="busy === r.id" @click="act(r, 'cancel')">Отменить</button>
              </template>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <p class="hint">
      Кнопка «Оплатить» остаётся активной и после истечения таймера: так можно проверить, что бэкенд отвечает 410 Gone.
    </p>
  </section>
</template>
