<template>
  <div class="pollution-analysis">
    <el-card class="action-card">
      <template #header>
        <span>污染来源分析</span>
      </template>
      <el-form :inline="true" :model="actionForm" class="action-form">
        <el-form-item label="监测点">
          <el-select v-model="actionForm.stationCode" placeholder="请选择监测点" filterable>
            <el-option
              v-for="station in stations"
              :key="station.code"
              :label="station.name"
              :value="station.code"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="分析时间">
          <el-date-picker
            v-model="actionForm.analysisTime"
            type="datetime"
            placeholder="选择分析时间"
            :default-time="['00:00:00']"
            value-format="YYYY-MM-DDTHH:mm:ss"
          />
        </el-form-item>
        <el-form-item label="反推时长">
          <el-select v-model="actionForm.backwardHours" placeholder="选择小时数">
            <el-option label="12小时" :value="12" />
            <el-option label="24小时" :value="24" />
            <el-option label="48小时" :value="48" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleAnalyze" :loading="analyzing">
            <el-icon><Search /></el-icon>
            开始分析
          </el-button>
          <el-button @click="loadHistory">
            <el-icon><Refresh /></el-icon>
            刷新历史
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-row :gutter="20" v-if="analysisResult">
      <el-col :span="12">
        <el-card class="result-card">
          <template #header>
            <span>分析结果概览</span>
          </template>
          <el-descriptions :column="2" border>
            <el-descriptions-item label="监测点">
              {{ analysisResult.stationName }}
            </el-descriptions-item>
            <el-descriptions-item label="触发AQI">
              <el-tag :type="getTagType(analysisResult.triggerAqi)" size="large">
                {{ analysisResult.triggerAqi }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="首要污染物">
              {{ analysisResult.triggerPollutant || '无' }}
            </el-descriptions-item>
            <el-descriptions-item label="分析时间">
              {{ formatDateTime(analysisResult.analysisTime) }}
            </el-descriptions-item>
            <el-descriptions-item label="执法建议">
              <el-tag :type="analysisResult.lawEnforcementSuggested ? 'danger' : 'info'">
                {{ analysisResult.lawEnforcementSuggested ? '建议执法' : '无需执法' }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="执法优先级">
              <el-tag v-if="analysisResult.lawEnforcementPriority" 
                :type="getPriorityTagType(analysisResult.lawEnforcementPriority)">
                {{ getPriorityText(analysisResult.lawEnforcementPriority) }}
              </el-tag>
              <span v-else>-</span>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card class="result-card">
          <template #header>
            <span>主要嫌疑源</span>
          </template>
          <div v-if="analysisResult.primarySource" class="primary-source">
            <div class="source-header">
              <el-tag :type="getSourceTagType(analysisResult.primarySource.sourceType)" size="large">
                {{ getSourceTypeText(analysisResult.primarySource.sourceType) }}
              </el-tag>
              <el-progress 
                :percentage="(analysisResult.primarySource.confidence * 100) | toFixed(1)" 
                :color="getConfidenceColor(analysisResult.primarySource.confidence)"
              />
            </div>
            <div class="source-details">
              <p><strong>名称：</strong>{{ analysisResult.primarySource.sourceName }}</p>
              <p><strong>距离：</strong>{{ analysisResult.primarySource.distanceKm }} 公里</p>
              <p v-if="analysisResult.primarySource.additionalInfo">
                <strong>补充信息：</strong>{{ analysisResult.primarySource.additionalInfo }}
              </p>
            </div>
          </div>
          <el-empty v-else description="未发现明确嫌疑源" />
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" v-if="analysisResult">
      <el-col :span="12">
        <el-card class="result-card">
          <template #header>
            <span>疑似企业</span>
            <el-tag type="info" v-if="analysisResult.suspectedEnterpriseCount">
              {{ analysisResult.suspectedEnterpriseCount }} 家
            </el-tag>
          </template>
          <div v-if="analysisResult.suspectedEnterprises" class="suspected-list">
            <el-timeline>
              <el-timeline-item
                v-for="(enterprise, index) in parseSuspectedEnterprises()"
                :key="index"
                :type="index === 0 ? 'primary' : ''"
              >
                <template #dot>
                  <el-icon v-if="index === 0"><Star /></el-icon>
                </template>
                <h4>{{ enterprise.name }}</h4>
                <p class="light-color">{{ enterprise.info }}</p>
              </el-timeline-item>
            </el-timeline>
          </div>
          <el-empty v-else description="无疑似企业" :image-size="80" />
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card class="result-card">
          <template #header>
            <span>疑似交通路段</span>
          </template>
          <div v-if="analysisResult.suspectedTrafficSegments" class="suspected-list">
            <el-timeline>
              <el-timeline-item
                v-for="(segment, index) in parseSuspectedTraffic()"
                :key="index"
                :type="index === 0 ? 'warning' : ''"
              >
                <template #dot>
                  <el-icon v-if="index === 0"><Warning /></el-icon>
                </template>
                <h4>{{ segment.name }}</h4>
                <p class="light-color">{{ segment.info }}</p>
              </el-timeline-item>
            </el-timeline>
          </div>
          <el-empty v-else description="无疑似交通路段" :image-size="80" />
        </el-card>
      </el-col>
    </el-row>

    <el-card class="result-card" v-if="analysisResult?.analysisReport">
      <template #header>
        <span>分析报告</span>
      </template>
      <div class="analysis-report">
        <pre>{{ analysisResult.analysisReport }}</pre>
      </div>
    </el-card>

    <el-card class="history-card">
      <template #header>
        <div class="card-header">
          <span>分析历史记录</span>
          <div>
            <el-select v-model="filterForm.regionCode" placeholder="选择区域" clearable size="small" style="width: 120px; margin-right: 10px">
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
        <el-table-column prop="stationName" label="监测点" min-width="120" />
        <el-table-column prop="regionName" label="区域" min-width="80" />
        <el-table-column prop="triggerAqi" label="触发AQI" min-width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="getTagType(row.triggerAqi)" size="small">
              {{ row.triggerAqi }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sourceType" label="嫌疑源类型" min-width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.sourceType" :type="getSourceTagType(row.sourceType)" size="small">
              {{ getSourceTypeText(row.sourceType) }}
            </el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column prop="lawEnforcementSuggested" label="执法建议" min-width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.lawEnforcementSuggested ? 'danger' : 'info'" size="small">
              {{ row.lawEnforcementSuggested ? '是' : '否' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="verificationStatus" label="核查状态" min-width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getVerificationTagType(row.verificationStatus)" size="small">
              {{ getVerificationText(row.verificationStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="analysisTime" label="分析时间" min-width="160">
          <template #default="{ row }">
            {{ formatDateTime(row.analysisTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="viewDetail(row.id)">
              查看详情
            </el-button>
            <el-dropdown @command="(command) => handleVerification(row.id, command)">
              <el-button type="primary" link>
                核查状态
                <el-icon><ArrowDown /></el-icon>
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="VERIFIED">已核实</el-dropdown-item>
                  <el-dropdown-item command="VERIFIED_WITH_ISSUES">核实有问题</el-dropdown-item>
                  <el-dropdown-item command="PENDING">待核查</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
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
import { Search, Refresh, Star, Warning, ArrowDown } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'
import { MOCK_STATIONS, MOCK_REGIONS, getAqiLevel } from '@/utils/constants'
import { pollutionAnalysisApi } from '@/api'

const analyzing = ref(false)
const historyLoading = ref(false)
const analysisResult = ref(null)

const actionForm = reactive({
  stationCode: '',
  analysisTime: null,
  backwardHours: 24
})

const filterForm = reactive({
  regionCode: ''
})

const pagination = reactive({
  currentPage: 1,
  pageSize: 20,
  total: 0
})

const historyData = ref([])

const stations = computed(() => MOCK_STATIONS)
const regions = computed(() => MOCK_REGIONS)

const formatDateTime = (time) => {
  if (!time) return '-'
  return dayjs(time).format('YYYY-MM-DD HH:mm:ss')
}

const getTagType = (aqi) => {
  if (aqi == null) return 'info'
  if (aqi <= 50) return 'success'
  if (aqi <= 100) return 'warning'
  if (aqi <= 150) return 'danger'
  return 'danger'
}

const getPriorityTagType = (priority) => {
  if (!priority) return 'info'
  switch (priority) {
    case 'CRITICAL': return 'danger'
    case 'HIGH': return 'warning'
    case 'MEDIUM': return 'primary'
    default: return 'info'
  }
}

const getPriorityText = (priority) => {
  if (!priority) return '-'
  const map = {
    'CRITICAL': '关键',
    'HIGH': '高',
    'MEDIUM': '中',
    'LOW': '低'
  }
  return map[priority] || priority
}

const getSourceTagType = (type) => {
  if (!type) return 'info'
  switch (type) {
    case 'INDUSTRIAL': return 'danger'
    case 'TRAFFIC': return 'warning'
    case 'GEOGRAPHICAL': return 'primary'
    default: return 'info'
  }
}

const getSourceTypeText = (type) => {
  if (!type) return '-'
  const map = {
    'INDUSTRIAL': '工业污染',
    'TRAFFIC': '交通污染',
    'GEOGRAPHICAL': '地理扩散',
    'UNKNOWN': '未知'
  }
  return map[type] || type
}

const getConfidenceColor = (confidence) => {
  if (confidence >= 0.8) return '#F56C6C'
  if (confidence >= 0.6) return '#E6A23C'
  if (confidence >= 0.4) return '#409EFF'
  return '#909399'
}

const getVerificationTagType = (status) => {
  if (!status) return 'info'
  switch (status) {
    case 'VERIFIED': return 'success'
    case 'VERIFIED_WITH_ISSUES': return 'warning'
    case 'PENDING': return 'info'
    default: return 'info'
  }
}

const getVerificationText = (status) => {
  if (!status) return '-'
  const map = {
    'VERIFIED': '已核实',
    'VERIFIED_WITH_ISSUES': '核实有问题',
    'PENDING': '待核查'
  }
  return map[status] || status
}

const parseSuspectedEnterprises = () => {
  if (!analysisResult.value?.suspectedEnterprises) return []
  return analysisResult.value.suspectedEnterprises.split('; ').map(item => {
    const [name, info] = item.split(' (')
    return {
      name: name,
      info: info ? info.replace(')', '') : ''
    }
  })
}

const parseSuspectedTraffic = () => {
  if (!analysisResult.value?.suspectedTrafficSegments) return []
  return analysisResult.value.suspectedTrafficSegments.split('; ').map(item => {
    const [name, info] = item.split(' (')
    return {
      name: name,
      info: info ? info.replace(')', '') : ''
    }
  })
}

const handleAnalyze = async () => {
  if (!actionForm.stationCode) {
    ElMessage.warning('请选择监测点')
    return
  }
  
  analyzing.value = true
  
  try {
    const result = await pollutionAnalysisApi.analyze(
      actionForm.stationCode,
      actionForm.analysisTime
    )
    
    analysisResult.value = result
    ElMessage.success('分析完成')
    
    loadHistory()
  } catch (error) {
    ElMessage.error(error.message || '分析失败')
  } finally {
    analyzing.value = false
  }
}

const loadHistory = async () => {
  historyLoading.value = true
  
  try {
    const params = {
      page: pagination.currentPage,
      size: pagination.pageSize
    }
    
    if (filterForm.regionCode) {
      params.regionCode = filterForm.regionCode
    }
    
    const result = await pollutionAnalysisApi.getHistory(params)
    
    historyData.value = result.content || result.records || []
    pagination.total = result.totalElements || result.total || 0
  } catch (error) {
    ElMessage.error(error.message || '加载历史失败')
  } finally {
    historyLoading.value = false
  }
}

const viewDetail = async (id) => {
  try {
    const result = await pollutionAnalysisApi.getById(id)
    analysisResult.value = result
  } catch (error) {
    ElMessage.error(error.message || '获取详情失败')
  }
}

const handleVerification = async (id, status) => {
  try {
    await ElMessageBox.confirm('确定要更新核查状态吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
    
    await pollutionAnalysisApi.updateVerification(id, status, '', '')
    ElMessage.success('状态已更新')
    loadHistory()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '更新失败')
    }
  }
}

onMounted(() => {
  loadHistory()
})
</script>

<style scoped>
.pollution-analysis {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.action-card,
.history-card,
.result-card {
  margin-bottom: 0;
}

.action-form {
  margin-bottom: 0;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.primary-source {
  padding: 10px;
}

.source-header {
  display: flex;
  align-items: center;
  gap: 15px;
  margin-bottom: 15px;
}

.source-header .el-progress {
  flex: 1;
}

.source-details p {
  margin: 8px 0;
}

.suspected-list {
  max-height: 300px;
  overflow-y: auto;
}

.light-color {
  color: #909399;
  font-size: 12px;
}

.analysis-report pre {
  white-space: pre-wrap;
  word-wrap: break-word;
  font-family: 'Consolas', 'Monaco', monospace;
  font-size: 13px;
  line-height: 1.8;
  background-color: #f5f7fa;
  padding: 15px;
  border-radius: 4px;
  margin: 0;
}

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
