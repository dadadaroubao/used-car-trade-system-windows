<script setup>
const props = defineProps({
  label: String,
  value: [String, Number],
  note: String,
})

const isTextValue = typeof props.value === 'string'
</script>

<template>
  <div class="metric-card fade-in">
    <span class="eyebrow">{{ label }}</span>
    <strong :class="{ 'metric-value-text': isTextValue }">{{ value }}</strong>
    <p class="muted">{{ note }}</p>
  </div>
</template>
