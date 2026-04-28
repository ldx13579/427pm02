<template>
  <div class="health-intervention">
    <el-row :gutter="20">
      <el-col :span="12">
        <el-card class="action-card">
          <template #header>
            <span>AQI与就诊量相关性分析</span>
          </template>
          <el-form :inline="true" :model="correlationForm" class="correlation-form">
            <el-form-item label="区域">
              <el-select v-model="correlationForm.regionCode" placeholder="请选择区域">
                <el-option
                  v-for="region in regions"
                  :key="region.code"
                  :label="region.name"
                  :value="region.code"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="时间范围">
              <el-date-picker
                v-model="correlationForm.dateRange"
                type="daterange"
                range-separator="至"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                value-format="YYYY-MM-DD"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="analyzeCorrelation" :loading="analyzing">
                <el-icon><Search /></el-icon>
                开始分析
              </el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card class="action-card">
          <template #header>
            <span>生成健康干预建议</span>
          </template>
          <el-form :inline="true" :model="interventionForm" class="intervention-form">
            <el-form-item label="区域">
              <el-select v-model="interventionForm.regionCode" placeholder="请选择区域">
                <el-option
                  v-for="region in regions"
                  :key="region.code"
                  :label="region.name"
                  :value="region.code"
                />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="generateIntervention" :loading="generating">
                <el-icon><MagicStick /></el-icon>
                生成建议
              </el-button>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" v-if="correlationResult">
      <el-col :span="24">
        <el-card class="result-card">
          <template #header>
            <span>相关性分析结果</span>
          </template>
          <el-row :gutter="20">
            <el-col :span="8">
              <el-statistic title="最佳滞后时间" :value="correlationResult.bestLagDays">
                <template #suffix>天</template>
              </el-statistic>
            </el-col>
            <el-col :span="8">
              <el-statistic title="相关系数">
                <template #default>
                  <span :style="{ color: correlationResult.strongCorrelation ? '#67C23A' : '#E6A23C' }">
                    {{ correlationResult.bestCorrelationCoefficient?.toFixed(4) || 0 }}
                  </span>
                </template>
              </el-statistic>
            </el-col>
            <el-col :span="8">
              <el-statistic title="相关性强度">
                <template #default>
                  <el-tag :type="correlationResult.strongCorrelation ? 'success' : 'warning'" size="large">
                    {{ correlationResult.strongCorrelation ? '显著相关' : '相关性较弱' }}
                  </el-tag>
                </template>
              </el-statistic>
            </el-col>
          </el-row>
          <el-alert
            :title="correlationResult.message"
            :type="correlationResult.strongCorrelation ? 'success' : 'warning'"
            show-icon
            style="margin-top: 20px"
          />
          <el-card v-if="correlationResult.lagCorrelations && Object.keys(correlationResult.lagCorrelations).length > 0" 
            style="margin-top: 20px" shadow="never">
            <template #header>
              <span>各滞后天数相关性</span>
            </template>
            <el-table :data="lagCorrelationTable" style="width: 100%">
              <el-table-column prop="lagDays" label="滞后天数" align="center" />
              <el-table-column prop="correlation" label="相关系数" align="center">
                <template #default="{ row }">
                  <el-progress 
                    :percentage="(row.correlation * 100).toFixed(1)" 
                    :color="row.correlation >= 0.5 ? '#67C23A' : '#E6A23C'"
                    :stroke-width="16"
                  />
                </template>
              </el-table-column>
            </el-table>
          </el-card>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" v-if="latestIntervention">
      <el-col :span="24">
        <el-card class="result-card">
          <template #header>
            <div class="card-header">
              <span>最新健康干预建议</span>
              <el-tag :type="getInterventionTagType(latestIntervention.interventionLevel)" size="large">
                {{ getInterventionLevelText(latestIntervention.interventionLevel) }}
              </el-tag>
            </div>
          </template>
          
          <el-row :gutter="20">
            <el-col :span="6">
              <el-card shadow="never">
                <template #header>
                  <span>预测AQI</span>
                </template>
                <div class="aqi-display">
                  <span class="aqi-value" :style="{ color: getAqiColor(latestIntervention.forecastAqiMax) }">
                    {{ latestIntervention.forecastAqiMin }} - {{ latestIntervention.forecastAqiMax }}
                  </span>
                  <p class="aqi-level">{{ getAqiLevelText(latestIntervention.forecastAirQualityLevel) }}</p>
                </div>
              </el-card>
            </el-col>
            <el-col :span="6">
              <el-card shadow="never">
                <template #header>
                  <span>首要污染物</span>
                </template>
                <div class="pollutant-display">
                  <el-tag type="warning" size="large">
                    {{ latestIntervention.forecastPrimaryPollutant || '无' }}
                  </el-tag>
                </div>
              </el-card>
            </el-col>
            <el-col :span="6">
              <el-card shadow="never">
                <template #header>
                  <span>口罩推荐</span>
                </template>
                <div class="mask-display">
                  <el-tag v-if="latestIntervention.maskRecommendation" :type="getMaskTagType(latestIntervention.maskTypeRecommended)" size="large">
                    {{ getMaskTypeText(latestIntervention.maskTypeRecommended) }}
                  </el-tag>
                  <span v-else class="no-mask">无需佩戴</span>
                </div>
              </el-card>
            </el-col>
            <el-col :span="6">
              <el-card shadow="never">
                <template #header>
                  <span>医院准备</span>
                </template>
                <div class="hospital-display">
                  <el-tag :type="latestIntervention.hospitalPreparationNeeded ? 'danger' : 'success'" size="large">
                    {{ latestIntervention.hospitalPreparationNeeded ? '需要准备' : '无需准备' }}
                  </el-tag>
                </div>
              </el-card>
            </el-col>
          </el-row>

          <el-divider content-position="left">具体建议</el-divider>
          
          <el-row :gutter="20">
            <el-col :span="12">
              <el-card shadow="never">
                <template #header>
                  <span><el-icon><User /></el-icon> 普通人群</span>
                </template>
                <p class="advice-text">{{ latestIntervention.generalAdvice || '暂无建议' }}</p>
              </el-card>
            </el-col>
            <el-col :span="12">
              <el-card shadow="never">
                <template #header>
                  <span><el-icon><Warning /></el-icon> 敏感人群</span>
                </template>
                <p class="advice-text">{{ latestIntervention.sensitiveGroupAdvice || '暂无建议' }}</p>
              </el-card>
            </el-col>
          </el-row>

          <el-row :gutter="20" style="margin-top: 20px">
            <el-col :span="8">
              <el-card shadow="never">
                <template #header>
                  <span><el-icon><Calendar /></el-icon> 儿童</span>
                </template>
                <p class="advice-text">{{ latestIntervention.childrenAdvice || '暂无建议' }}</p>
              </el-card>
            </el-col>
            <el-col :span="8">
              <el-card shadow="never">
                <template #header>
                  <span><el-icon><Clock /></el-icon> 老年人</span>
                </template>
                <p class="advice-text">{{ latestIntervention.elderlyAdvice || '暂无建议' }}</p>
              </el-card>
            </el-col>
            <el-col :span="8">
              <el-card shadow="never">
                <template #header>
                  <span><el-icon><UserFilled /></el-icon> 慢性病患者</span>
                </template>
                <p class="advice-text">{{ latestIntervention.chronicDiseaseAdvice || '暂无建议' }}</p>
              </el-card>
            </el-col>
          </el-row>

          <el-divider content-position="left">其他建议</el-divider>
          
          <el-row :gutter="20">
            <el-col :span="8">
              <el-card shadow="never">
                <template #header>
                  <span>孕妇</span>
                </template>
                <p class="advice-text">{{ latestIntervention.pregnantWomenAdvice || '暂无建议' }}</p>
              </el-card>
            </el-col>
            <el-col :span="8">
              <el-card shadow="never">
                <template #header>
                  <span>户外活动限制</span>
                </template>
                <el-tag :type="latestIntervention.outdoorActivityRestriction ? 'danger' : 'success'">
                  {{ latestIntervention.outdoorActivityRestriction ? '建议限制' : '无限制' }}
                </el-tag>
              </el-card>
            </el-col>
            <el-col :span="8">
              <el-card shadow="never">
                <template #header>
                  <span>学校活动</span>
                </template>
                <el-tag :type="latestIntervention.schoolActivityAdjustment ? 'warning' : 'success'">
                  {{ latestIntervention.schoolActivityAdjustment ? '建议调整' : '正常进行' }}
                </el-tag>
              </el-card>
            </el-col>
          </el-row>

          <div v-if="latestIntervention.hospitalPreparationNeeded && latestIntervention.hospitalPreparationAdvice" style="margin-top: 20px">
            <el-alert title="医院准备建议" type="warning" show-icon>
              <template #default>
                {{ latestIntervention.hospitalPreparationAdvice }}
              </template>
            </el-alert>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="history-card">
      <template #header>
        <div class="card-header">
          <span>历史干预建议记录</span>
          <div>
            <el-select v-model="historyFilter.regionCode" placeholder="选择区域" clearable size="small" style="width: 120px; margin-right: 10px">
              <el-option
                v-for="region in regions"
                :key="region.code"
                :label="region.name"
                :value="region.code"
              />
            </el-select>
            <el-button type="primary" size="small" @click="loadHistory">
              <el-icon><Search /></el-icon>
              查询
            </el-button>
          </div>
        </div>
      </template>
      <el-table :data="historyData" style="width: 100%" v-loading="historyLoading" max-height="400">
        <el-table-column prop="regionCode" label="区域编码" min-width="80" align="center" />
        <el-table-column prop="interventionLevel" label="干预等级" min-width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getInterventionTagType(row.interventionLevel)" size="small">
              {{ getInterventionLevelText(row.interventionLevel) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="forecastAqiMin" label="预测AQI" min-width="120" align="center">
          <template #default="{ row }">
            {{ row.forecastAqiMin }} - {{ row.forecastAqiMax }}
          </template>
        </el-table-column>
        <el-table-column prop="maskRecommendation" label="口罩推荐" min-width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.maskRecommendation ? 'warning' : 'info'" size="small">
              {{ row.maskRecommendation ? getMaskTypeText(row.maskTypeRecommended) : '无需佩戴' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="notificationSent" label="通知状态" min-width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.notificationSent ? 'success' : 'info'" size="small">
              {{ row.notificationSent ? '已发送' : '未发送' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="interventionDate" label="干预日期" min-width="120">
          <template #default="{ row }">
            {{ formatDate(row.interventionDate) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="120" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="viewInterventionDetail(row)">
              查看详情
            </el-button>
            <el-button 
              v-if="!row.notificationSent" 
              type="warning" 
              link 
              @click="markAsNotified(row.id)"
            >
              标记已发送
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pagination-container">
        <el-pagination
          v-model:current-page="pagination.currentPage"
          v-model:page-size="pagination.pageSize"
          :page-sizes="[10, 20, 50]"
          :total="pagination.total"
          layout="total, sizes, prev, pager, next"
          @size-change="loadHistory"
          @current-change="loadHistory"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { Search, MagicStick, User, Warning, Clock, UserFilled, Calendar } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'
import { MOCK_REGIONS } from '@/utils/constants'
import { healthInterventionApi } from '@/api'

const analyzing = ref(false)
const generating = ref(false)
const historyLoading = ref(false)
const correlationResult = ref(null)
const latestIntervention = ref(null)

const correlationForm = reactive({
  regionCode: '',
  dateRange: [
    dayjs().subtract(3, 'month').format('YYYY-MM-DD'),
    dayjs().format('YYYY-MM-DD')
  ]
})

const interventionForm = reactive({
  regionCode: ''
})

const historyFilter = reactive({
  regionCode: ''
})

const pagination = reactive({
  currentPage: 1,
  pageSize: 20,
  total: 0
})

const historyData = ref([])

const regions = computed(() => MOCK_REGIONS)

const lagCorrelationTable = computed(() => {
  if (!correlationResult.value?.lagCorrelations) return []
  return Object.entries(correlationResult.value.lagCorrelations).map(([lagDays, correlation]) => ({
    lagDays: parseInt(lagDays),
    correlation: correlation
  })).sort((a, b) => a.lagDays - b.lagDays)
})

const formatDate = (date) => {
  if (!date) return '-'
  return dayjs(date).format('YYYY-MM-DD')
}

const getInterventionTagType = (level) => {
  if (!level) return 'info'
  switch (level) {
    case 'LEVEL_5': return 'danger'
    case 'LEVEL_4': return 'warning'
    case 'LEVEL_3': return 'warning'
    case 'LEVEL_2': return 'primary'
    default: return 'success'
  }
}

const getInterventionLevelText = (level) => {
  if (!level) return '-'
  const map = {
    'LEVEL_5': '五级干预',
    'LEVEL_4': '四级干预',
    'LEVEL_3': '三级干预',
    'LEVEL_2': '二级干预',
    'LEVEL_1': '一级干预'
  }
  return map[level] || level
}

const getAqiColor = (aqi) => {
  if (aqi == null) return '#909399'
  if (aqi <= 50) return '#00E400'
  if (aqi <= 100) return '#FFFF00'
  if (aqi <= 150) return '#FF7E00'
  if (aqi <= 200) return '#FF0000'
  return '#99004C'
}

const getAqiLevelText = (level) => {
  if (!level) return '-'
  const map = {
    'EXCELLENT': '优',
    'GOOD': '良',
    'LIGHT_POLLUTION': '轻度污染',
    'MODERATE_POLLUTION': '中度污染',
    'HEAVY_POLLUTION': '重度污染',
    'SEVERE_POLLUTION': '严重污染'
  }
  return map[level] || level
}

const getMaskTagType = (type) => {
  if (!type) return 'info'
  switch (type) {
    case 'FFP2':
    case 'N95':
    case 'KN95': return 'danger'
    case 'SURGICAL': return 'warning'
    default: return 'primary'
  }
}

const getMaskTypeText = (type) => {
  if (!type) return '普通口罩'
  const map = {
    'N95': 'N95口罩',
    'KN95': 'KN95口罩',
    'FFP2': 'FFP2口罩',
    'SURGICAL': '医用外科口罩',
    'COTTON': '普通棉口罩'
  }
  return map[type] || type
}

const analyzeCorrelation = async () => {
  if (!correlationForm.regionCode) {
    ElMessage.warning('请选择区域')
    return
  }
  
  analyzing.value = true
  
  try {
    const result = await healthInterventionApi.analyzeCorrelation(
      correlationForm.regionCode,
      correlationForm.dateRange?.[0],
      correlationForm.dateRange?.[1]
    )
    
    correlationResult.value = result
    ElMessage.success('分析完成')
  } catch (error) {
    ElMessage.error(error.message || '分析失败')
  } finally {
    analyzing.value = false
  }
}

const generateIntervention = async () => {
  if (!interventionForm.regionCode) {
    ElMessage.warning('请选择区域')
    return
  }
  
  generating.value = true
  
  try {
    const result = await healthInterventionApi.generate(interventionForm.regionCode)
    latestIntervention.value = result
    ElMessage.success('健康干预建议已生成')
    loadHistory()
  } catch (error) {
    ElMessage.error(error.message || '生成失败')
  } finally {
    generating.value = false
  }
}

const loadHistory = async () => {
  historyLoading.value = true
  
  try {
    const params = {
      page: pagination.currentPage,
      size: pagination.pageSize
    }
    
    if (historyFilter.regionCode) {
      params.regionCode = historyFilter.regionCode
    }
    
    const result = await healthInterventionApi.getHistory(params)
    
    historyData.value = result.content || result.records || []
    pagination.total = result.totalElements || result.total || 0
  } catch (error) {
    ElMessage.error(error.message || '加载历史失败')
  } finally {
    historyLoading.value = false
  }
}

const viewInterventionDetail = (row) => {
  latestIntervention.value = row
}

const markAsNotified = async (id) => {
  try {
    await ElMessageBox.confirm('确定要标记为已发送吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    await healthInterventionApi.markAsNotified(id)
    ElMessage.success('已标记为已发送')
    loadHistory()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '操作失败')
    }
  }
}

const loadLatest = async () => {
  if (interventionForm.regionCode) {
    try {
      const result = await healthInterventionApi.getLatest(interventionForm.regionCode)
      latestIntervention.value = result
    } catch (error) {
      console.log('No latest intervention found')
    }
  }
}

onMounted(() => {
  loadHistory()
})
</script>

<style scoped>
.health-intervention {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.action-card,
.result-card,
.history-card {
  margin-bottom: 0;
}

.correlation-form,
.intervention-form {
  margin-bottom: 0;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.aqi-display {
  text-align: center;
  padding: 10px 0;
}

.aqi-value {
  font-size: 28px;
  font-weight: bold;
}

.aqi-level {
  margin: 5px 0 0 0;
  color: #909399;
  font-size: 14px;
}

.pollutant-display,
.mask-display,
.hospital-display {
  text-align: center;
  padding: 20px 0;
}

.no-mask {
  color: #67C23A;
  font-weight: bold;
}

.advice-text {
  margin: 0;
  color: #606266;
  line-height: 1.6;
}

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
