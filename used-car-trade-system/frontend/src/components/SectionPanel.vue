<template>
  <section class="section-panel panel">
    <div class="panel-inner">
      <slot />
    </div>
  </section>
</template>

<style scoped>
.panel {
  padding: 1px;
}

.panel-inner {
  position: relative;
  z-index: 1;
  padding: 28px;
}
</style>
