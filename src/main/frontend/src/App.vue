<template>
  <el-container class="app-container">
    <el-header class="app-header">
      <div class="header-left">
        <el-icon size="28" color="#409EFF"><Monitor /></el-icon>
        <span class="title">空气质量分析系统</span>
      </div>
      <div class="header-right">
        <el-breadcrumb separator="/">
          <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
          <el-breadcrumb-item v-if="$route.name && $route.name !== 'Dashboard'">
            {{ $route.name }}
          </el-breadcrumb-item>
        </el-breadcrumb>
      </div>
    </el-header>
    <el-main class="app-main">
      <router-view />
    </el-main>
  </el-container>
</template>

<script setup>
import { Monitor } from '@element-plus/icons-vue'
</script>

<style>
.app-container {
  height: 100%;
  background: #f0f2f5;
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

.title {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
}

.app-main {
  padding: 20px;
  height: calc(100vh - 60px);
  overflow: auto;
}
</style>
