import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    name: 'Dashboard',
    component: () => import('@/views/Dashboard.vue'),
    meta: { title: '驾驶舱' }
  },
  {
    path: '/history',
    name: 'HistoryData',
    component: () => import('@/views/HistoryData.vue'),
    meta: { title: '历史数据' }
  },
  {
    path: '/stations',
    name: 'Stations',
    component: () => import('@/views/Stations.vue'),
    meta: { title: '监测点管理' }
  },
  {
    path: '/calculator',
    name: 'AqiCalculator',
    component: () => import('@/views/AqiCalculator.vue'),
    meta: { title: 'AQI 计算器' }
  },
  {
    path: '/pollution-analysis',
    name: 'PollutionSourceAnalysis',
    component: () => import('@/views/PollutionSourceAnalysis.vue'),
    meta: { title: '污染来源分析' }
  },
  {
    path: '/health-intervention',
    name: 'HealthIntervention',
    component: () => import('@/views/HealthIntervention.vue'),
    meta: { title: '健康干预建议' }
  },
  {
    path: '/personalized-travel',
    name: 'PersonalizedTravel',
    component: () => import('@/views/PersonalizedTravel.vue'),
    meta: { title: '个性化出行建议' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  document.title = to.meta.title ? `${to.meta.title} - 空气质量分析系统` : '空气质量分析系统'
  next()
})

export default router
