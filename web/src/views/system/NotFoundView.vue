<script setup lang="ts">
import { HomeFilled } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'

import PageContainer from '@/components/PageContainer.vue'

const router = useRouter()
</script>

<template>
  <PageContainer title="页面不存在">
    <ElEmpty description="当前地址没有对应页面">
      <ElButton type="primary" @click="router.push('/dashboard')">
        <ElIcon>
          <HomeFilled />
        </ElIcon>
        返回市场总览
      </ElButton>
    </ElEmpty>
  </PageContainer>
</template>
