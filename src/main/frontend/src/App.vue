<template>
  <el-container class="app-container">
    <el-aside width="200px" class="app-aside">
      <div class="aside-header">
        <el-icon size="24" color="#409EFF"><Monitor /></el-icon>
        <span class="aside-title">空气质量分析</span>
      </div>
      <el-menu
        :default-active="$route.path"
        class="aside-menu"
        background-color="#304156"
        text-color="#bfcbd9"
        active-text-color="#409EFF"
        router
      >
        <el-menu-item index="/">
          <el-icon><DataLine /></el-icon>
          <span>驾驶舱</span>
        </el-menu-item>
        <el-menu-item index="/history">
          <el-icon><Document /></el-icon>
          <span>历史数据</span>
        </el-menu-item>
        <el-menu-item index="/stations">
          <el-icon><Location /></el-icon>
          <span>监测点管理</span>
        </el-menu-item>
        <el-menu-item index="/calculator">
          <el-icon><Calculator /></el-icon>
          <span>AQI计算器</span>
        </el-menu-item>
        <el-menu-item index="/pollution-analysis">
          <el-icon><Search /></el-icon>
          <span>污染来源分析</span>
        </el-menu-item>
        <el-menu-item index="/health-intervention">
          <el-icon><FirstAidKit /></el-icon>
          <span>健康干预建议</span>
        </el-menu-item>
        <el-menu-item index="/personalized-travel">
          <el-icon><User /></el-icon>
          <span>个性化出行</span>
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="app-header">
        <div class="header-left">
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-if="$route.meta?.title && $route.name !== 'Dashboard'">
              {{ $route.meta.title }}
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <span class="current-time">{{ currentTime }}</span>
        </div>
      </el-header>
      <el-main class="app-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { 
  Monitor, 
  DataLine, 
  Document, 
  Location, 
  Calculator, 
  Search, 
  FirstAidKit, 
  User 
} from '@element-plus/icons-vue'
import dayjs from 'dayjs'

const currentTime = ref('')
let timeInterval = null

const updateTime = () => {
  currentTime.value = dayjs().format('YYYY-MM-DD HH:mm:ss')
}

onMounted(() => {
  updateTime()
  timeInterval = setInterval(updateTime, 1000)
})

onUnmounted(() => {
  if (timeInterval) {
    clearInterval(timeInterval)
  }
})
</script>

<style>
.app-container {
  height: 100%;
  background: #f0f2f5;
}

.app-aside {
  background-color: #304156;
  height: 100vh;
  position: sticky;
  top: 0;
  left: 0;
}

.aside-header {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  background-color: #263445;
  border-bottom: 1px solid #1f2d3d;
}

.aside-title {
  font-size: 16px;
  font-weight: 600;
  color: #fff;
  white-space: nowrap;
}

.aside-menu {
  border-right: none;
  height: calc(100vh - 60px);
  overflow-y: auto;
}

.aside-menu .el-menu-item {
  height: 50px;
  line-height: 50px;
}

.aside-menu .el-menu-item:hover {
  background-color: rgba(64, 158, 255, 0.2);
}

.aside-menu .el-menu-item.is-active {
  background-color: rgba(64, 158, 255, 0.3);
}

.app-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  background: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  padding: 0 24px;
  height: 60px;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.header-right {
  display: flex;
  align-items: center;
}

.current-time {
  font-size: 14px;
  color: #606266;
  font-family: 'Consolas', monospace;
}

.app-main {
  padding: 20px;
  height: calc(100vh - 60px);
  overflow: auto;
}
</style>
