import { createRouter, createWebHistory } from 'vue-router'

import AppLayout from '@/layouts/AppLayout.vue'

const DEFAULT_ROUTE_TITLE = '市场总览'
const APP_TITLE_SUFFIX = 'Boss Radar'

const CollectionTasksView = () => import('@/views/collection/CollectionTasksView.vue')
const DashboardView = () => import('@/views/dashboard/DashboardView.vue')
const JobDetailView = () => import('@/views/jobs/JobDetailView.vue')
const JobsView = () => import('@/views/jobs/JobsView.vue')
const LearningPlanView = () => import('@/views/learning/LearningPlanView.vue')
const LearningRecommendationsView = () => import('@/views/learning/LearningRecommendationsView.vue')
const PersonalSkillsView = () => import('@/views/profile/PersonalSkillsView.vue')
const SearchConditionsView = () => import('@/views/settings/SearchConditionsView.vue')
const SystemSettingsView = () => import('@/views/settings/SystemSettingsView.vue')
const SkillRankingView = () => import('@/views/skills/SkillRankingView.vue')
const SkillTrendsView = () => import('@/views/skills/SkillTrendsView.vue')
const NotFoundView = () => import('@/views/system/NotFoundView.vue')

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      component: AppLayout,
      redirect: '/dashboard',
      children: [
        {
          path: 'dashboard',
          component: DashboardView,
          meta: { title: '市场总览' }
        },
        {
          path: 'skills/ranking',
          component: SkillRankingView,
          meta: { title: '技能排行榜' }
        },
        {
          path: 'skills/trends',
          component: SkillTrendsView,
          meta: { title: '技能趋势' }
        },
        {
          path: 'jobs',
          component: JobsView,
          meta: { title: '岗位列表' }
        },
        {
          path: 'jobs/:id',
          component: JobDetailView,
          meta: { title: '岗位详情', activeMenu: '/jobs' }
        },
        {
          path: 'profile/skills',
          component: PersonalSkillsView,
          meta: { title: '个人技能画像' }
        },
        {
          path: 'learning/recommendations',
          component: LearningRecommendationsView,
          meta: { title: '学习优先级' }
        },
        {
          path: 'learning/plan',
          component: LearningPlanView,
          meta: { title: '3个月学习路线' }
        },
        {
          path: 'collection/tasks',
          component: CollectionTasksView,
          meta: { title: '采集任务' }
        },
        {
          path: 'settings/search-conditions',
          component: SearchConditionsView,
          meta: { title: '搜索条件' }
        },
        {
          path: 'settings/system',
          component: SystemSettingsView,
          meta: { title: '系统设置' }
        },
        {
          path: ':pathMatch(.*)*',
          component: NotFoundView,
          meta: { title: '页面不存在' }
        }
      ]
    }
  ]
})

router.afterEach((to) => {
  const routeTitle = typeof to.meta.title === 'string' ? to.meta.title : DEFAULT_ROUTE_TITLE
  document.title = `${routeTitle} - ${APP_TITLE_SUFFIX}`
})

export default router
