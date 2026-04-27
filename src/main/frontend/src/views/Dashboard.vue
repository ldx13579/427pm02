<template>
  <div class="dashboard">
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

    <el-row :gutter="20" class="stats-row">
      <el-col :span="6" v-for="stat in statsData" :key="stat.label">
        <el-card class="stat-card" :body-style="{ padding: '20px' }">
          <div class="stat-content">
            <div class="stat-label">{{ stat.label }}</div>
            <div class="stat-value" :style="{ color: stat.color }">{{ stat.value }}</div>
            <div class="stat-desc" v-if="stat.desc">{{ stat.desc }}</div>
          </div>
          <el-icon class="stat-icon" :style="{ color: stat.color }">
            <component :is="stat.icon" />
          </el-icon>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="main-chart-row">
      <el-col :span="8">
        <el-card class="chart-card">
          <template #header>
            <div class="card-header">
              <span>AQI 实时数据</span>
              <el-tag :type="getTagType(currentLevel)" size="small">{{ currentLevel }}</el-tag>
            </div>
          </template>
          <div class="gauge-container">
            <AqiGauge :aqi="currentAqi" title="空气质量指数" />
          </div>
          <div class="health-advice">
            <div class="advice-title">健康建议</div>
            <div class="advice-content">{{ healthAdvice }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="16">
        <el-card class="chart-card">
          <template #header>
            <div class="card-header">
              <span>空气质量分布热力图</span>
              <el-radio-group v-model="heatmapScope" size="small" @change="handleHeatmapScopeChange">
                <el-radio-button value="all">全国</el-radio-button>
                <el-radio-button value="city" :disabled="!filterForm.cityCode">当前城市</el-radio-button>
              </el-radio-group>
            </div>
          </template>
          <div class="heatmap-container">
            <AqiHeatmap :data="heatmapData" title="" />
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="chart-card">
      <template #header>
        <div class="card-header">
          <span>污染物浓度趋势</span>
          <el-select v-model="selectedPollutant" size="small" style="width: 120px" @change="handlePollutantChange">
            <el-option label="AQI" value="AQI" />
            <el-option label="PM2.5" value="PM2_5" />
            <el-option label="PM10" value="PM10" />
            <el-option label="SO2" value="SO2" />
            <el-option label="NO2" value="NO2" />
            <el-option label="CO" value="CO" />
            <el-option label="O3" value="O3" />
          </el-select>
        </div>
      </template>
      <div class="trend-container">
        <PollutantTrend 
          :data="trendData" 
          :pollutantType="selectedPollutant"
          :title="`${getPollutantName(selectedPollutant)} 浓度趋势`"
        />
      </div>
    </el-card>

    <el-card class="data-card">
      <template #header>
        <div class="card-header">
          <span>各监测点详细数据</span>
          <span class="data-time">更新时间：{{ latestUpdateTime }}</span>
        </div>
      </template>
      <el-table :data="tableData" style="width: 100%" v-loading="loading">
        <el-table-column prop="stationName" label="监测点" min-width="120" />
        <el-table-column prop="cityName" label="城市" min-width="100" />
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
        <el-table-column label="操作" min-width="120" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="handleDrillDown(row)">
              查看详情
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="detailDialogVisible" title="监测点详情" width="800px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="监测点名称">{{ detailData.stationName }}</el-descriptions-item>
        <el-descriptions-item label="所属城市">{{ detailData.cityName }}</el-descriptions-item>
        <el-descriptions-item label="AQI">
          <el-tag :type="getTagType(getAqiLevel(detailData.aqi))" size="large">
            {{ detailData.aqi }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="空气质量等级">
          <span :style="{ color: getAqiLevel(detailData.aqi).color, fontWeight: 'bold', fontSize: '16px' }">
            {{ getAqiLevel(detailData.aqi).level }}
          </span>
        </el-descriptions-item>
        <el-descriptions-item label="首要污染物">{{ detailData.primaryPollutant || '无' }}</el-descriptions-item>
        <el-descriptions-item label="更新时间">{{ detailData.recordTime }}</el-descriptions-item>
      </el-descriptions>
      
      <el-divider content-position="left">污染物浓度详情</el-divider>
      
      <el-row :gutter="20">
        <el-col :span="8" v-for="pollutant in pollutantDetailList" :key="pollutant.code">
          <el-card shadow="never" :body-style="{ padding: '15px' }">
            <div class="pollutant-detail">
              <div class="pollutant-name">{{ pollutant.name }}</div>
              <div class="pollutant-value">{{ detailData[pollutant.field] }}</div>
              <div class="pollutant-unit">{{ pollutant.unit }}</div>
            </div>
          </el-card>
        </el-col>
      </el-row>
      
      <el-divider content-position="left">近24小时趋势</el-divider>
      
      <div class="detail-trend">
        <PollutantTrend 
          :data="detailTrendData" 
          pollutantType="AQI"
          title="AQI 趋势"
        />
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'
import AqiGauge from '@/components/AqiGauge.vue'
import PollutantTrend from '@/components/PollutantTrend.vue'
import AqiHeatmap from '@/components/AqiHeatmap.vue'
import { MOCK_CITIES, MOCK_STATIONS, getAqiLevel, POLLUTANT_TYPES } from '@/utils/constants'
import { generateAllStationsLatestData, generateMockHistoryData } from '@/utils/mockData'

const loading = ref(false)
const detailDialogVisible = ref(false)
const heatmapScope = ref('all')
const selectedPollutant = ref('AQI')

const filterForm = reactive({
  cityCode: '',
  stationCode: '',
  dateRange: [
    dayjs().subtract(7, 'day').format('YYYY-MM-DD'),
    dayjs().format('YYYY-MM-DD')
  ]
})

const allStationsData = ref([])
const trendData = ref([])
const detailTrendData = ref([])
const detailData = ref({})

const cities = computed(() => MOCK_CITIES)

const filteredStations = computed(() => {
  if (!filterForm.cityCode) return []
  return MOCK_STATIONS.filter(s => s.cityCode === filterForm.cityCode)
})

const heatmapData = computed(() => {
  if (heatmapScope.value === 'all') {
    return allStationsData.value
  } else if (filterForm.cityCode) {
    return allStationsData.value.filter(s => s.cityCode === filterForm.cityCode)
  }
  return allStationsData.value
})

const tableData = computed(() => {
  let data = allStationsData.value
  if (filterForm.cityCode) {
    data = data.filter(s => s.cityCode === filterForm.cityCode)
  }
  if (filterForm.stationCode) {
    data = data.filter(s => s.stationCode === filterForm.stationCode)
  }
  return data
})

const currentAqi = computed(() => {
  if (tableData.value.length === 0) return 0
  const avgAqi = tableData.value.reduce((sum, item) => sum + (item.aqi || 0), 0) / tableData.value.length
  return Math.round(avgAqi)
})

const currentLevel = computed(() => getAqiLevel(currentAqi.value).level)

const healthAdvice = computed(() => getAqiLevel(currentAqi.value).advice)

const latestUpdateTime = computed(() => {
  if (allStationsData.value.length === 0) return '-'
  return allStationsData.value[0].recordTime
})

const statsData = computed(() => {
  const data = tableData.value
  if (data.length === 0) {
    return [
      { label: '监测站点', value: '0', desc: '个', icon: 'Location', color: '#409EFF' },
      { label: '平均 AQI', value: '-', icon: 'DataLine', color: '#67C23A' },
      { label: '空气质量', value: '-', icon: 'CircleCheck', color: '#E6A23C' },
      { label: '首要污染物', value: '-', icon: 'Warning', color: '#F56C6C' }
    ]
  }
  
  const avgAqi = Math.round(data.reduce((sum, item) => sum + (item.aqi || 0), 0) / data.length)
  const level = getAqiLevel(avgAqi)
  
  const primaryPollutants = data.filter(d => d.primaryPollutant).map(d => d.primaryPollutant)
  const pollutantCount = {}
  primaryPollutants.forEach(p => {
    pollutantCount[p] = (pollutantCount[p] || 0) + 1
  })
  let topPollutant = '-'
  let maxCount = 0
  for (const [p, count] of Object.entries(pollutantCount)) {
    if (count > maxCount) {
      maxCount = count
      topPollutant = p
    }
  }
  
  const pollutantNames = {
    PM2_5: 'PM2.5',
    PM10: 'PM10',
    SO2: 'SO2',
    NO2: 'NO2',
    CO: 'CO',
    O3: 'O3'
  }
  
  return [
    { label: '监测站点', value: data.length.toString(), desc: '个', icon: 'Location', color: '#409EFF' },
    { label: '平均 AQI', value: avgAqi.toString(), icon: 'DataLine', color: level.color },
    { label: '空气质量', value: level.level, icon: 'CircleCheck', color: level.color },
    { label: '首要污染物', value: pollutantNames[topPollutant] || '无', icon: 'Warning', color: '#F56C6C' }
  ]
})

const pollutantDetailList = computed(() => [
  { code: 'PM2_5', name: 'PM2.5', field: 'pm2_5', unit: 'μg/m³' },
  { code: 'PM10', name: 'PM10', field: 'pm10', unit: 'μg/m³' },
  { code: 'SO2', name: 'SO2', field: 'so2', unit: 'μg/m³' },
  { code: 'NO2', name: 'NO2', field: 'no2', unit: 'μg/m³' },
  { code: 'CO', name: 'CO', field: 'co', unit: 'mg/m³' },
  { code: 'O3', name: 'O3', field: 'o3', unit: 'μg/m³' }
])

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

const getPollutantName = (type) => {
  const names = {
    AQI: 'AQI',
    PM2_5: 'PM2.5',
    PM10: 'PM10',
    SO2: 'SO2',
    NO2: 'NO2',
    CO: 'CO',
    O3: 'O3'
  }
  return names[type] || type
}

const loadData = () => {
  loading.value = true
  setTimeout(() => {
    allStationsData.value = generateAllStationsLatestData()
    
    if (tableData.value.length > 0) {
      const stationCode = tableData.value[0].stationCode
      trendData.value = generateMockHistoryData(stationCode, 7)
    }
    
    loading.value = false
  }, 500)
}

const handleCityChange = () => {
  filterForm.stationCode = ''
}

const handleSearch = () => {
  loadData()
  ElMessage.success('查询成功')
}

const handleReset = () => {
  filterForm.cityCode = ''
  filterForm.stationCode = ''
  filterForm.dateRange = [
    dayjs().subtract(7, 'day').format('YYYY-MM-DD'),
    dayjs().format('YYYY-MM-DD')
  ]
  loadData()
}

const handleHeatmapScopeChange = () => {
  if (heatmapScope.value === 'city' && !filterForm.cityCode) {
    ElMessage.warning('请先选择城市')
    heatmapScope.value = 'all'
  }
}

const handlePollutantChange = () => {
  if (tableData.value.length > 0) {
    const stationCode = tableData.value[0].stationCode
    trendData.value = generateMockHistoryData(stationCode, 7)
  }
}

const handleDrillDown = (row) => {
  detailData.value = row
  detailTrendData.value = generateMockHistoryData(row.stationCode, 1)
  detailDialogVisible.value = true
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.dashboard {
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

.stats-row {
  margin-bottom: 0;
}

.stat-card {
  height: 100%;
}

.stat-content {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.stat-label {
  font-size: 14px;
  color: #666;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
}

.stat-desc {
  font-size: 12px;
  color: #999;
}

.stat-icon {
  position: absolute;
  right: 20px;
  top: 50%;
  transform: translateY(-50%);
  font-size: 48px;
  opacity: 0.3;
}

.main-chart-row {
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

.gauge-container {
  height: 280px;
}

.health-advice {
  margin-top: 10px;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 4px;
}

.advice-title {
  font-weight: bold;
  margin-bottom: 8px;
  color: #333;
}

.advice-content {
  font-size: 13px;
  color: #666;
  line-height: 1.6;
}

.heatmap-container {
  height: 380px;
}

.trend-container {
  height: 350px;
}

.data-card {
  margin-bottom: 0;
}

.data-time {
  font-size: 12px;
  color: #999;
}

.detail-trend {
  height: 300px;
}

.pollutant-detail {
  text-align: center;
}

.pollutant-name {
  font-size: 12px;
  color: #666;
  margin-bottom: 5px;
}

.pollutant-value {
  font-size: 20px;
  font-weight: bold;
  color: #409EFF;
}

.pollutant-unit {
  font-size: 12px;
  color: #999;
}
</style>
