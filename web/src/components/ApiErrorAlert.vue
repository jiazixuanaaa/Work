<script setup lang="ts">
import type { ApiFailure } from '@/api/client'

defineProps<{
  error: ApiFailure | null
}>()
</script>

<template>
  <ElAlert
    v-if="error"
    :title="`请求失败：${error.message}（${error.code}）`"
    type="error"
    show-icon
    :closable="false"
  />
</template>
