<script setup>
import { computed } from 'vue'
import { formatMoney } from '../format'

const props = defineProps({
  seats: { type: Array, required: true },
  selected: { type: Array, default: () => [] }, // id выбранных мест
  conflicts: { type: Array, default: () => [] }, // id мест из ответа 409
  disabled: { type: Boolean, default: false },
})
const emit = defineEmits(['toggle'])

const rows = computed(() => {
  const byRow = new Map()
  for (const s of props.seats) {
    const key = s.row ?? '?'
    if (!byRow.has(key)) byRow.set(key, [])
    byRow.get(key).push(s)
  }
  const cmp = (a, b) => (Number(a) - Number(b)) || String(a).localeCompare(String(b))
  return [...byRow.entries()]
    .sort(([a], [b]) => cmp(a, b))
    .map(([row, seats]) => ({ row, seats: seats.sort((a, b) => cmp(a.number, b.number)) }))
})

const categories = computed(() => {
  const m = new Map()
  for (const s of props.seats) if (s.category && !m.has(s.category)) m.set(s.category, s.price)
  return [...m.entries()]
})

const selectedSet = computed(() => new Set(props.selected.map(String)))
const conflictSet = computed(() => new Set(props.conflicts.map(String)))

function seatClass(s) {
  return [
    'seat',
    `seat-${String(s.status).toLowerCase()}`,
    { 'seat-selected': selectedSet.value.has(String(s.id)), 'seat-conflict': conflictSet.value.has(String(s.id)) },
  ]
}

function title(s) {
  return `Ряд ${s.row}, место ${s.number}` + (s.category ? ` · ${s.category}` : '') + ` · ${formatMoney(s.price)} · ${s.status}`
}
</script>

<template>
  <div class="seatmap">
    <div class="stage">СЦЕНА</div>
    <div class="seat-rows">
      <div v-for="r in rows" :key="r.row" class="seat-row">
        <span class="row-label">{{ r.row }}</span>
        <button
          v-for="s in r.seats"
          :key="s.id"
          :class="seatClass(s)"
          :title="title(s)"
          :disabled="disabled || (s.status !== 'AVAILABLE' && !selectedSet.has(String(s.id)))"
          @click="emit('toggle', s)"
        >
          {{ s.number }}
        </button>
        <span class="row-label">{{ r.row }}</span>
      </div>
    </div>

    <div class="legend">
      <span><i class="seat seat-available" /> свободно</span>
      <span><i class="seat seat-selected" /> выбрано</span>
      <span><i class="seat seat-held" /> удержано</span>
      <span><i class="seat seat-sold" /> продано</span>
      <span><i class="seat seat-conflict" /> конфликт (409)</span>
    </div>
    <div v-if="categories.length" class="legend">
      <span v-for="[name, price] in categories" :key="name" class="badge">{{ name }}: {{ formatMoney(price) }}</span>
    </div>
  </div>
</template>
