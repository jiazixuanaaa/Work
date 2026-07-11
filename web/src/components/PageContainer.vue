<script setup lang="ts">
defineProps<{
  title: string
}>()
</script>

<template>
  <section class="page-container">
    <header class="page-header">
      <h1>{{ title }}</h1>
      <div class="page-actions">
        <slot name="actions" />
      </div>
    </header>
    <slot />
  </section>
</template>

<style scoped>
.page-container {
  min-height: calc(100vh - 96px);
  padding: 20px;
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  background: #ffffff;
}

.page-header {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 18px;
}

.page-header h1 {
  margin: 0;
  color: #111827;
  font-size: 22px;
  font-weight: 700;
}

.page-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  justify-content: flex-end;
}

@media (max-width: 900px) {
  .page-container {
    min-height: auto;
    padding: 14px;
  }

  .page-header {
    align-items: flex-start;
  }

  .page-header h1 {
    font-size: 18px;
  }

  .page-actions {
    width: 100%;
    justify-content: flex-start;
  }
}
</style>
