<script setup>
import { computed, onBeforeUnmount, ref } from 'vue'

const props = defineProps({ until: { type: [String, Number, Date], required: true } })
const emit = defineEmits(['expired'])

const now = ref(Date.now())
let fired = false
const timer = setInterval(() => {
  now.value = Date.now()
  if (left.value <= 0 && !fired) {
    fired = true
    emit('expired')
  }
}, 1000)
onBeforeUnmount(() => clearInterval(timer))

const left = computed(() => Math.floor((new Date(props.until).getTime() - now.value) / 1000))
const text = computed(() => {
  if (Number.isNaN(left.value)) return '—'
  if (left.value <= 0) return 'истекло'
  const m = Math.floor(left.value / 60)
  const s = String(left.value % 60).padStart(2, '0')
  return `${m}:${s}`
})
</script>

<template>
  <span :class="['countdown', { urgent: left < 60 }]">⏱ {{ text }}</span>
</template>
