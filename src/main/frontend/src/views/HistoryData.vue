<template>
  <div class="history-data">
    <el-card class="filter-card">
      <template #header>
        <span>查询条件</span>
      </template>
      <el-form :inline="true" :model="filterForm" class="filter-form">
        <el-form-item label="城市">
          <el-select v-model="filterForm.cityCode" placeholder="请选择城市" clearable @change="handleCityChange">
            <el-option
              v-for="city in cities"
              :key="city.code"
              :label="city.name"
              :value="city.code"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="监测点">
          <el-select v-model="filterForm.stationCode" placeholder="请选择监测点" clearable :disabled="!filterForm.cityCode">
            <el-option
              v-for="station in filteredStations"
              :key="station.code"
              :label="station.name"
              :value="station.code"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="时间范围">
          <el-date-picker
            v-model="filterForm.dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            查询
          </el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-row :gutter="20">
      <el-col :span="24">
        <el-card class="chart-card">
          <template #header>
            <div class="card-header">
              <span>AQI 历史趋势</span>
              <el-select v-model="chartType" size="small" style="width: 120px">
                <el-option label="折线图" value="line" />
                <el-option label="柱状图" value="bar" />
              </el-select>
            </div>
          </template>
          <div class="chart-container">
            <div ref="chartRef" class="history-chart"></div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :span="12">
        <el-card class="chart-card">
          <template #header>
            <span>PM2.5 趋势</span>
          </template>
          <div class="small-chart-container">
            <PollutantTrend :data="tableData" pollutantType="PM2_5" title="" />
          </div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card class="chart-card">
          <template #header>
            <span>PM10 趋势</span>
          </template>
          <div class="small-chart-container">
            <PollutantTrend :data="tableData" pollutantType="PM10" title="" />
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20">
      <el-col :span="12">
        <el-card class="chart-card">
          <template #header>
            <span>NO2 趋势</span>
          </template>
          <div class="small-chart-container">
            <PollutantTrend :data="tableData" pollutantType="NO2" title="" />
          </div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card class="chart-card">
          <template #header>
            <span>O3 趋势</span>
          </template>
          <div class="small-chart-container">
            <PollutantTrend :data="tableData" pollutantType="O3" title="" />
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="data-card">
      <template #header>
        <div class="card-header">
          <span>历史数据明细</span>
          <el-button type="primary" size="small" @click="handleExport">
            <el-icon><Download /></el-icon>
            导出数据
          </el-button>
        </div>
      </template>
      <el-table :data="tableData" style="width: 100%" v-loading="loading" max-height="400">
        <el-table-column prop="recordTime" label="记录时间" min-width="180" />
        <el-table-column prop="stationName" label="监测点" min-width="120" />
        <el-table-column prop="aqi" label="AQI" min-width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="getTagType(getAqiLevel(row.aqi))" size="small">
              {{ row.aqi }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="airQualityLevel" label="等级" min-width="100" align="center">
          <template #default="{ row }">
            <span :style="{ color: getAqiLevel(row.aqi).color, fontWeight: 'bold' }">
              {{ getAqiLevel(row.aqi).level }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="pm2_5" label="PM2.5" min-width="80" align="center" />
        <el-table-column prop="pm10" label="PM10" min-width="80" align="center" />
        <el-table-column prop="so2" label="SO2" min-width="80" align="center" />
        <el-table-column prop="no2" label="NO2" min-width="80" align="center" />
        <el-table-column prop="co" label="CO" min-width="80" align="center" />
        <el-table-column prop="o3" label="O3" min-width="80" align="center" />
      </el-table>
      
      <div class="pagination-container">
        <el-pagination
          v-model:current-page="pagination.currentPage"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="pagination.total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch, onUnmounted, nextTick } from 'vue'
import { Search, Download } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import dayjs from 'dayjs'
import PollutantTrend from '@/components/PollutantTrend.vue'
import { MOCK_CITIES, MOCK_STATIONS, getAqiLevel } from '@/utils/constants'
import { generateMockHistoryData } from '@/utils/mockData'

const loading = ref(false)
const chartRef = ref(null)
const chartType = ref('line')
let chart = null

const filterForm = reactive({
  cityCode: 'BJ',
  stationCode: 'BJ-001',
  dateRange: [
    dayjs().subtract(7, 'day').format('YYYY-MM-DD'),
    dayjs().format('YYYY-MM-DD')
  ]
})

const pagination = reactive({
  currentPage: 1,
  pageSize: 20,
  total: 0
})

const allData = ref([])

const cities = computed(() => MOCK_CITIES)

const filteredStations = computed(() => {
  if (!filterForm.cityCode) return []
  return MOCK_STATIONS.filter(s => s.cityCode === filterForm.cityCode)
})

const tableData = computed(() => {
  const start = (pagination.currentPage - 1) * pagination.pageSize
  const end = start + pagination.pageSize
  return allData.value.slice(start, end)
})

const getTagType = (level) => {
  const typeMap = {
    '优': 'success',
    '良': 'warning',
    '轻度污染': 'danger',
    '中度污染': 'danger',
    '重度污染': 'info',
    '严重污染': 'info'
  }
  return typeMap[level] || 'info'
}

const initChart = () => {
  if (!chartRef.value) return
  
  chart = echarts.init(chartRef.value)
  updateChart()
}

const updateChart = () => {
  if (!chart) return
  
  const xData = allData.value.map(item => item.recordTime)
  const aqiData = allData.value.map(item => item.aqi)
  
  const series = {
    name: 'AQI',
    type: chartType.value,
    smooth: true,
    data: aqiData,
    markLine: {
      data: [
        { type: 'average', name: '平均值' },
        { yAxis: 50, label: { show: true, formatter: '优' }, lineStyle: { color: '#00E400' } },
        { yAxis: 100, label: { show: true, formatter: '良' }, lineStyle: { color: '#FFFF00' } },
        { yAxis: 150, label: { show: true, formatter: '轻度污染' }, lineStyle: { color: '#FF7E00' } },
        { yAxis: 200, label: { show: true, formatter: '中度污染' }, lineStyle: { color: '#FF0000' } },
        { yAxis: 300, label: { show: true, formatter: '重度污染' }, lineStyle: { color: '#99004C' } }
      ]
    },
    areaStyle: chartType.value === 'line' ? {
      color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
        { offset: 0, color: 'rgba(64, 158, 255, 0.8)' },
        { offset: 1, color: 'rgba(64, 158, 255, 0.1)' }
      ])
    } : undefined
  }
  
  const option = {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'cross'
      }
    },
    legend: {
      data: ['AQI'],
      top: 10
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      top: 60,
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: chartType.value === 'bar',
      data: xData,
      axisLabel: {
        rotate: 45,
        fontSize: 10
      }
    },
    yAxis: {
      type: 'value',
      name: 'AQI',
      min: 0,
      max: 500,
      splitLine: {
        lineStyle: {
          type: 'dashed'
        }
      }
    },
    visualMap: {
      show: false,
      pieces: [
        { gt: 0, lte: 50, color: '#00E400' },
        { gt: 50, lte: 100, color: '#FFFF00' },
        { gt: 100, lte: 150, color: '#FF7E00' },
        { gt: 150, lte: 200, color: '#FF0000' },
        { gt: 200, lte: 300, color: '#99004C' },
        { gt: 300, lte: 500, color: '#7E0023' }
      ]
    },
    series: [series]
  }
  
  chart.setOption(option)
}

const loadData = () => {
  loading.value = true
  
  setTimeout(() => {
    if (filterForm.stationCode) {
      const days = filterForm.dateRange ? 
        dayjs(filterForm.dateRange[1]).diff(dayjs(filterForm.dateRange[0]), 'day') + 1 : 7
      allData.value = generateMockHistoryData(filterForm.stationCode, Math.max(1, days))
    } else if (filterForm.cityCode) {
      const cityStations = MOCK_STATIONS.filter(s => s.cityCode === filterForm.cityCode)
      if (cityStations.length > 0) {
        allData.value = generateMockHistoryData(cityStations[0].code, 7)
      } else {
        allData.value = []
      }
    } else {
      allData.value = generateMockHistoryData(MOCK_STATIONS[0].code, 7)
    }
    
    pagination.total = allData.value.length
    pagination.currentPage = 1
    
    loading.value = false
    
    nextTick(() => {
      if (!chart) {
        initChart()
      } else {
        updateChart()
      }
    })
  }, 500)
}

const handleCityChange = () => {
  filterForm.stationCode = ''
}

const handleSearch = () => {
  if (!filterForm.cityCode) {
    ElMessage.warning('请选择城市')
    return
  }
  loadData()
  ElMessage.success('查询成功')
}

const handleReset = () => {
  filterForm.cityCode = 'BJ'
  filterForm.stationCode = 'BJ-001'
  filterForm.dateRange = [
    dayjs().subtract(7, 'day').format('YYYY-MM-DD'),
    dayjs().format('YYYY-MM-DD')
  ]
  loadData()
}

const handleExport = () => {
  ElMessage.success('导出功能开发中...')
}

const handleSizeChange = () => {
  // 处理分页大小变化
}

const handleCurrentChange = () => {
  // 处理页码变化
}

const handleResize = () => {
  chart?.resize()
}

watch(chartType, () => {
  updateChart()
})

onMounted(() => {
  loadData()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chart?.dispose()
})
</script>

<style scoped>
.history-data {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.filter-card {
  margin-bottom: 0;
}

.filter-form {
  margin-bottom: 0;
}

.chart-card {
  margin-bottom: 0;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.chart-container {
  height: 400px;
}

.history-chart {
  width: 100%;
  height: 100%;
}

.small-chart-container {
  height: 250px;
}

.data-card {
  margin-bottom: 0;
}

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
