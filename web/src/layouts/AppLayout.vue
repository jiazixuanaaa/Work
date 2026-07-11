<script setup lang="ts">
import {
  Calendar,
  DataAnalysis,
  Histogram,
  List,
  Reading,
  Search,
  Setting,
  TrendCharts,
  User
} from '@element-plus/icons-vue'
import { computed } from 'vue'
import { useRoute } from 'vue-router'

import { getApiBaseLabel } from '@/api/client'

const route = useRoute()

const pageTitle = computed(() =>
  typeof route.meta.title === 'string' ? route.meta.title : '市场总览'
)
const activeMenu = computed(() =>
  typeof route.meta.activeMenu === 'string' ? route.meta.activeMenu : route.path
)
const apiBaseLabel = getApiBaseLabel()

const menuItems = [
  { index: '/dashboard', title: '市场总览', icon: DataAnalysis },
  { index: '/skills/ranking', title: '技能排行榜', icon: Histogram },
  { index: '/skills/trends', title: '技能趋势', icon: TrendCharts },
  { index: '/jobs', title: '岗位列表', icon: List },
  { index: '/profile/skills', title: '个人技能画像', icon: User },
  { index: '/learning/recommendations', title: '学习优先级', icon: DataAnalysis },
  { index: '/learning/plan', title: '3个月学习路线', icon: Reading },
  { index: '/collection/tasks', title: '采集任务', icon: Calendar },
  { index: '/settings/search-conditions', title: '搜索条件', icon: Search },
  { index: '/settings/system', title: '系统设置', icon: Setting }
]
</script>

<template>
  <ElContainer class="app-shell">
    <ElAside width="220px" class="app-sidebar">
      <div class="brand">
        <span class="brand-mark">B</span>
        <span class="brand-text">Boss Radar</span>
      </div>
      <ElMenu :default-active="activeMenu" router class="app-menu">
        <ElMenuItem v-for="item in menuItems" :key="item.index" :index="item.index">
          <ElIcon>
            <component :is="item.icon" />
          </ElIcon>
          <span>{{ item.title }}</span>
        </ElMenuItem>
      </ElMenu>
    </ElAside>

    <ElContainer>
      <ElHeader height="56px" class="app-header">
        <div class="header-title">{{ pageTitle }}</div>
        <ElTag type="info" effect="plain" class="api-target" :title="apiBaseLabel">
          API：{{ apiBaseLabel }}
        </ElTag>
      </ElHeader>
      <ElMain class="app-main">
        <RouterView />
      </ElMain>
    </ElContainer>
  </ElContainer>
</template>

<style scoped>
.app-shell {
  min-height: 100vh;
  min-width: 0;
  background: #f5f7fa;
}

.app-sidebar {
  border-right: 1px solid #dcdfe6;
  background: #ffffff;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 56px;
  padding: 0 18px;
  border-bottom: 1px solid #e5e7eb;
}

.brand-mark {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  border-radius: 6px;
  color: #ffffff;
  background: #2563eb;
  font-weight: 700;
}

.brand-text {
  color: #111827;
  font-size: 16px;
  font-weight: 700;
}

.app-menu {
  border-right: 0;
}

.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid #dcdfe6;
  background: #ffffff;
}

.header-title {
  color: #111827;
  font-size: 16px;
  font-weight: 600;
}

.api-target {
  max-width: min(520px, 100%);
}

.api-target :deep(.el-tag__content) {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.app-main {
  padding: 20px;
  background: #f5f7fa;
}

@media (max-width: 900px) {
  .app-shell {
    display: block;
  }

  .app-sidebar {
    width: 100% !important;
    border-right: 0;
    border-bottom: 1px solid #dcdfe6;
  }

  .brand {
    height: 52px;
  }

  .app-menu {
    display: flex;
    overflow-x: auto;
    white-space: nowrap;
  }

  .app-menu :deep(.el-menu-item) {
    flex: 0 0 auto;
  }

  .app-header {
    height: auto !important;
    min-height: 52px;
    align-items: flex-start;
    flex-direction: column;
    gap: 8px;
    padding: 10px 14px;
  }

  .app-main {
    padding: 12px;
  }
}
</style>
