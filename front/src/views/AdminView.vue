<script setup>
import { reactive, ref, watch } from 'vue'
import { api } from '../api'
import { describeError } from '../api/http'
import { toast } from '../toast'

// --- Создание мероприятия ---------------------------------------------------
// Формат тела POST /api/admin/events в ТЗ не зафиксирован. Форма собирает JSON ниже,
// но его можно отредактировать вручную под ваш DTO перед отправкой.
const form = reactive({
  name: '',
  date: '',
  rows: 10,
  seatsPerRow: 20,
  categories: [
    { name: 'VIP', price: 30000, fromRow: 1, toRow: 3 },
    { name: 'STANDARD', price: 15000, fromRow: 4, toRow: 10 },
  ],
})

function buildBody() {
  return {
    name: form.name,
    date: form.date ? new Date(form.date).toISOString() : null,
    rows: Number(form.rows),
    seatsPerRow: Number(form.seatsPerRow),
    categories: form.categories.map((c) => ({
      name: c.name,
      price: Number(c.price),
      fromRow: Number(c.fromRow),
      toRow: Number(c.toRow),
    })),
  }
}

const bodyText = ref('')
const manual = ref(false)
watch(form, () => {
  if (!manual.value) bodyText.value = JSON.stringify(buildBody(), null, 2)
}, { deep: true, immediate: true })

function resetBody() {
  manual.value = false
  bodyText.value = JSON.stringify(buildBody(), null, 2)
}

function addCategory() {
  const last = form.categories.at(-1)
  const from = last ? Number(last.toRow) + 1 : 1
  form.categories.push({ name: '', price: 0, fromRow: from, toRow: Math.max(from, Number(form.rows)) })
}

// Отдельного эндпоинта для списка всех событий (включая DRAFT) в ТЗ нет,
// поэтому созданные отсюда события запоминаются локально в браузере.
const RECENT_KEY = 'tickethold.recentEvents'
const recent = ref(readRecent())
function readRecent() {
  try {
    return JSON.parse(localStorage.getItem(RECENT_KEY)) ?? []
  } catch {
    return []
  }
}
function remember(ev) {
  recent.value = [ev, ...recent.value.filter((e) => String(e.id) !== String(ev.id))].slice(0, 20)
  try {
    localStorage.setItem(RECENT_KEY, JSON.stringify(recent.value))
  } catch {
    /* ignore */
  }
}

const creating = ref(false)
async function create() {
  let body
  try {
    body = JSON.parse(bodyText.value)
  } catch {
    return toast('JSON запроса некорректен', 'error')
  }
  creating.value = true
  try {
    const created = await api.createEvent(body)
    toast(`Мероприятие создано${created?.id ? ` (id ${created.id})` : ''}`, 'success')
    if (created?.id !== undefined) {
      remember({ id: created.id, name: created.name ?? created.title ?? body.name, status: created.status ?? 'DRAFT' })
      statusForm.id = String(created.id)
    }
  } catch (e) {
    toast(describeError(e), 'error')
  } finally {
    creating.value = false
  }
}

// --- Смена статуса ------------------------------------------------------------
const statusForm = reactive({ id: '', status: 'ON_SALE' })
const changing = ref(false)

async function changeStatus(id = statusForm.id, status = statusForm.status) {
  if (!id) return toast('Укажите id мероприятия', 'warn')
  changing.value = true
  try {
    await api.changeEventStatus(id, status)
    toast(`Статус мероприятия ${id} → ${status}`, 'success')
    const ev = recent.value.find((e) => String(e.id) === String(id))
    if (ev) remember({ ...ev, status })
  } catch (e) {
    toast(describeError(e), 'error')
  } finally {
    changing.value = false
  }
}
</script>

<template>
  <section>
    <h1>Админка</h1>

    <div class="admin-layout">
      <div class="card">
        <h2>Новое мероприятие</h2>
        <form class="form" @submit.prevent="create">
          <label>Название <input v-model="form.name" required /></label>
          <label>Дата и время <input v-model="form.date" type="datetime-local" required /></label>
          <div class="row-2">
            <label>Рядов <input v-model.number="form.rows" type="number" min="1" /></label>
            <label>Мест в ряду <input v-model.number="form.seatsPerRow" type="number" min="1" /></label>
          </div>

          <div class="categories">
            <div class="cat-head">
              <b>Категории</b>
              <button type="button" class="btn btn-ghost btn-sm" @click="addCategory">+ категория</button>
            </div>
            <div v-for="(c, i) in form.categories" :key="i" class="cat-row">
              <input v-model="c.name" placeholder="Название" />
              <input v-model.number="c.price" type="number" min="0" placeholder="Цена" />
              <input v-model.number="c.fromRow" type="number" min="1" title="С ряда" />
              <span>–</span>
              <input v-model.number="c.toRow" type="number" min="1" title="По ряд" />
              <button type="button" class="btn btn-ghost btn-sm" @click="form.categories.splice(i, 1)">✕</button>
            </div>
          </div>

          <details :open="manual">
            <summary>JSON запроса {{ manual ? '(отредактирован вручную)' : '' }}</summary>
            <textarea v-model="bodyText" rows="14" class="mono" @input="manual = true" />
            <button v-if="manual" type="button" class="btn btn-ghost btn-sm" @click="resetBody">Пересобрать из формы</button>
          </details>

          <button class="btn btn-primary" :disabled="creating">{{ creating ? 'Создаём…' : 'Создать' }}</button>
        </form>
      </div>

      <div>
        <div class="card">
          <h2>Статус продаж</h2>
          <form class="form" @submit.prevent="changeStatus()">
            <label>ID мероприятия <input v-model="statusForm.id" /></label>
            <label>
              Статус
              <select v-model="statusForm.status">
                <option>DRAFT</option>
                <option>ON_SALE</option>
                <option>CLOSED</option>
              </select>
            </label>
            <button class="btn btn-primary" :disabled="changing">Применить</button>
          </form>
        </div>

        <div class="card" v-if="recent.length">
          <h2>Созданные в этом браузере</h2>
          <ul class="recent">
            <li v-for="e in recent" :key="e.id">
              <RouterLink :to="{ name: 'event-seats', params: { id: e.id }, query: { name: e.name } }">
                #{{ e.id }} {{ e.name }}
              </RouterLink>
              <span :class="['badge', `status-${e.status}`]">{{ e.status }}</span>
              <span class="actions">
                <button v-if="e.status !== 'ON_SALE'" class="btn btn-ghost btn-sm" @click="changeStatus(e.id, 'ON_SALE')">Открыть</button>
                <button v-if="e.status === 'ON_SALE'" class="btn btn-ghost btn-sm" @click="changeStatus(e.id, 'CLOSED')">Закрыть</button>
              </span>
            </li>
          </ul>
        </div>
      </div>
    </div>
  </section>
</template>
