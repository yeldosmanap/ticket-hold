<script setup>
import { computed, onMounted, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api'
import { describeError } from '../api/http'
import { unavailableSeatIds } from '../api/normalize'
import { isLoggedIn, isUser } from '../auth'
import { formatDate, formatMoney, newIdempotencyKey } from '../format'
import { toast } from '../toast'
import SeatMap from '../components/SeatMap.vue'

const MAX_SEATS = 6
const REFRESH_MS = 3000

const props = defineProps({ id: { type: String, required: true } })
const route = useRoute()
const router = useRouter()

const seats = ref([])
const event = ref(null)
const loading = ref(true)
const error = ref('')
const lastUpdated = ref(null)
const now = ref(Date.now())
const autoRefresh = ref(true)

const selected = ref([]) // id мест
const conflicts = ref([])
const reserving = ref(false)
const lastResult = ref(null) // { status, reservation } | { status, error }

// Idempotency-Key: новый ключ на каждый новый набор мест. «Зафиксировать» нужно,
// чтобы вручную проверить сценарии «повтор → тот же ответ» и «тот же ключ, другое тело → 422».
const idemKey = ref(newIdempotencyKey())
const keyLocked = ref(false)
watch(selected, () => {
  if (!keyLocked.value) idemKey.value = newIdempotencyKey()
}, { deep: true })

const eventName = computed(() => event.value?.name ?? route.query.name ?? `Мероприятие #${props.id}`)
const selectedSeats = computed(() => selected.value.map((id) => seats.value.find((s) => String(s.id) === String(id))).filter(Boolean))
const total = computed(() => selectedSeats.value.reduce((sum, s) => sum + (Number(s.price) || 0), 0))
const ageSec = computed(() => (lastUpdated.value ? Math.max(0, Math.round((now.value - lastUpdated.value) / 1000)) : null))

async function load({ silent = false } = {}) {
  if (!silent) loading.value = true
  try {
    const res = await api.getSeats(props.id)
    seats.value = res.seats
    if (res.event) event.value = res.event
    lastUpdated.value = Date.now()
    error.value = ''
    // Места, которые пока мы смотрели, ушли другим, убираем из выбора
    const available = new Set(res.seats.filter((s) => s.status === 'AVAILABLE').map((s) => String(s.id)))
    const lost = selected.value.filter((id) => !available.has(String(id)))
    if (lost.length) {
      selected.value = selected.value.filter((id) => available.has(String(id)))
      toast(`Места уже заняты другими: ${lost.length}`, 'warn')
    }
  } catch (e) {
    error.value = describeError(e)
  } finally {
    loading.value = false
  }
}

function toggle(seat) {
  conflicts.value = []
  const id = seat.id
  if (selected.value.some((x) => String(x) === String(id))) {
    selected.value = selected.value.filter((x) => String(x) !== String(id))
  } else if (selected.value.length >= MAX_SEATS) {
    toast(`Не больше ${MAX_SEATS} мест в одной брони`, 'warn')
  } else {
    selected.value = [...selected.value, id]
  }
}

async function reserve() {
  if (!isLoggedIn.value) return router.push({ name: 'login', query: { redirect: route.fullPath } })
  reserving.value = true
  conflicts.value = []
  try {
    const res = await api.reserve(props.id, selected.value, idemKey.value)
    lastResult.value = res
    toast(res.status === 201 ? 'Места удержаны на 10 минут' : `Ответ ${res.status}: бронь получена`, 'success')
    if (!keyLocked.value) selected.value = []
  } catch (e) {
    lastResult.value = { status: e.status, error: describeError(e), problem: e.problem }
    if (e.status === 409) {
      conflicts.value = unavailableSeatIds(e.problem)
      selected.value = selected.value.filter((id) => !conflicts.value.map(String).includes(String(id)))
    }
    if (e.status === 429) {
      const retry = e.headers?.get('Retry-After')
      toast(`Лимит попыток резервирования исчерпан${retry ? `, повторите через ${retry} с` : ''}`, 'error')
    } else {
      toast(describeError(e), 'error')
    }
  } finally {
    reserving.value = false
    load({ silent: true })
  }
}

let refreshTimer, clockTimer
onMounted(() => {
  load()
  refreshTimer = setInterval(() => autoRefresh.value && !document.hidden && load({ silent: true }), REFRESH_MS)
  clockTimer = setInterval(() => (now.value = Date.now()), 1000)
})
onBeforeUnmount(() => {
  clearInterval(refreshTimer)
  clearInterval(clockTimer)
})
</script>

<template>
  <section>
    <div class="page-head">
      <div>
        <RouterLink to="/" class="muted">← Все мероприятия</RouterLink>
        <h1>{{ eventName }}</h1>
        <div v-if="event?.date" class="muted">{{ formatDate(event.date) }}</div>
      </div>
      <div class="refresh">
        <label class="inline"><input v-model="autoRefresh" type="checkbox" /> автообновление ({{ REFRESH_MS / 1000 }} с)</label>
        <span class="muted" v-if="ageSec !== null">обновлено {{ ageSec }} с назад</span>
        <button class="btn btn-ghost" @click="load()">Обновить</button>
      </div>
    </div>

    <p v-if="error" class="error">{{ error }}</p>
    <p v-else-if="loading" class="muted">Загрузка карты мест…</p>

    <div v-else class="seats-layout">
      <div class="card">
        <SeatMap :seats="seats" :selected="selected" :conflicts="conflicts" :disabled="reserving" @toggle="toggle" />
      </div>

      <aside class="card sidebar">
        <h2>Выбрано {{ selected.length }} / {{ MAX_SEATS }}</h2>
        <ul class="seat-list">
          <li v-for="s in selectedSeats" :key="s.id">
            Ряд {{ s.row }}, место {{ s.number }}
            <span class="muted">{{ s.category }}</span>
            <b>{{ formatMoney(s.price) }}</b>
          </li>
        </ul>
        <div class="total">Итого: <b>{{ formatMoney(total) }}</b></div>

        <button v-if="isLoggedIn && !isUser" class="btn btn-primary" disabled>Бронировать может только USER</button>
        <button v-else class="btn btn-primary" :disabled="!selected.length || reserving" @click="reserve">
          {{ !isLoggedIn ? 'Войти, чтобы забронировать' : reserving ? 'Резервируем…' : 'Удержать места' }}
        </button>

        <details class="idem">
          <summary>Idempotency-Key</summary>
          <code class="key">{{ idemKey }}</code>
          <label class="inline"><input v-model="keyLocked" type="checkbox" /> не менять ключ при смене мест</label>
          <button class="btn btn-ghost btn-sm" @click="idemKey = newIdempotencyKey()">Новый ключ</button>
          <p class="hint">
            С зафиксированным ключом повторная отправка того же набора мест должна вернуть ту же бронь,
            а другой набор мест — 422.
          </p>
        </details>

        <div v-if="lastResult" class="last-result">
          <div class="muted">Последний ответ: <b>{{ lastResult.status || 'сеть' }}</b></div>
          <template v-if="lastResult.reservation">
            <div>Бронь <code>{{ lastResult.reservation.id }}</code> · {{ lastResult.reservation.status }}</div>
            <RouterLink :to="{ name: 'my-reservations' }">Перейти к моим броням →</RouterLink>
          </template>
          <div v-else class="error">{{ lastResult.error }}</div>
        </div>
      </aside>
    </div>
  </section>
</template>
