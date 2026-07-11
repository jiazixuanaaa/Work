<script setup lang="ts">
import type { LearningItemStatus, TaskStatus } from '@/api/generated'
import { learningItemStatusMeta, taskStatusMeta } from '@/utils/constants'

const props = defineProps<{
  status: TaskStatus | LearningItemStatus
  kind?: 'task' | 'learning'
}>()

function getMeta() {
  if (props.kind === 'learning') {
    return learningItemStatusMeta[props.status as LearningItemStatus]
  }

  return taskStatusMeta[props.status as TaskStatus]
}
</script>

<template>
  <ElTag :type="getMeta()?.type || 'info'" effect="light">
    {{ getMeta()?.label || status }}
  </ElTag>
</template>
