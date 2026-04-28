<template>
  <div class="personalized-travel">
    <el-row :gutter="20">
      <el-col :span="10">
        <el-card class="profile-card">
          <template #header>
            <div class="card-header">
              <span>用户健康档案</span>
              <el-button type="primary" size="small" @click="handleSaveProfile" :loading="saving">
                <el-icon><Check /></el-icon>
                保存档案
              </el-button>
            </div>
          </template>
          <el-form :model="profileForm" :rules="profileRules" ref="profileFormRef" label-width="100px">
            <el-form-item label="用户ID" prop="userId">
              <el-input v-model="profileForm.userId" placeholder="请输入用户ID" @blur="loadUserProfile" />
            </el-form-item>
            <el-form-item label="区域">
              <el-select v-model="profileForm.regionCode" placeholder="请选择区域" filterable>
                <el-option
                  v-for="region in regions"
                  :key="region.code"
                  :label="region.name"
                  :value="region.code"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="性别">
              <el-radio-group v-model="profileForm.gender">
                <el-radio value="MALE">男</el-radio>
                <el-radio value="FEMALE">女</el-radio>
                <el-radio value="UNKNOWN">未知</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="年龄">
              <el-input-number v-model="profileForm.age" :min="0" :max="120" />
            </el-form-item>
            
            <el-divider content-position="left">健康状况</el-divider>
            
            <el-form-item label="呼吸道疾病">
              <el-switch v-model="profileForm.hasRespiratoryDisease" />
            </el-form-item>
            <el-form-item label="疾病类型" v-if="profileForm.hasRespiratoryDisease">
              <el-checkbox-group v-model="profileForm.respiratoryDiseaseTypes">
                <el-checkbox value="ASTHMA">哮喘</el-checkbox>
                <el-checkbox value="COPD">慢性阻塞性肺病</el-checkbox>
                <el-checkbox value="BRONCHITIS">支气管炎</el-checkbox>
                <el-checkbox value="EMPHYSEMA">肺气肿</el-checkbox>
                <el-checkbox value="OTHER">其他</el-checkbox>
              </el-checkbox-group>
            </el-form-item>
            
            <el-form-item label="过敏史">
              <el-switch v-model="profileForm.hasAllergy" />
            </el-form-item>
            <el-form-item label="过敏原" v-if="profileForm.hasAllergy">
              <el-checkbox-group v-model="profileForm.allergyTypes">
                <el-checkbox value="POLLEN">花粉</el-checkbox>
                <el-checkbox value="DUST">尘螨</el-checkbox>
                <el-checkbox value="MOLD">霉菌</el-checkbox>
                <el-checkbox value="PET">宠物毛发</el-checkbox>
                <el-checkbox value="FOOD">食物</el-checkbox>
                <el-checkbox value="DRUG">药物</el-checkbox>
              </el-checkbox-group>
            </el-form-item>
            
            <el-form-item label="吸烟状态">
              <el-select v-model="profileForm.smokingStatus" placeholder="请选择">
                <el-option label="不吸烟" value="NON_SMOKER" />
                <el-option label="吸烟者" value="SMOKER" />
                <el-option label="已戒烟" value="FORMER_SMOKER" />
                <el-option label="被动吸烟" value="SECONDARY_SMOKER" />
              </el-select>
            </el-form-item>
            
            <el-divider content-position="left">生活习惯</el-divider>
            
            <el-form-item label="运动频率">
              <el-select v-model="profileForm.exerciseFrequency" placeholder="请选择">
                <el-option label="每天" value="DAILY" />
                <el-option label="每周多次" value="WEEKLY_MULTIPLE" />
                <el-option label="每周一次" value="WEEKLY_ONCE" />
                <el-option label="偶尔" value="OCCASIONAL" />
                <el-option label="几乎不" value="RARELY" />
              </el-select>
            </el-form-item>
            
            <el-form-item label="通勤方式">
              <el-select v-model="profileForm.commuteMode" placeholder="请选择">
                <el-option label="步行" value="WALKING" />
                <el-option label="骑行" value="BICYCLE" />
                <el-option label="公交" value="PUBLIC_TRANSIT" />
                <el-option label="地铁" value="SUBWAY" />
                <el-option label="驾车" value="DRIVING" />
                <el-option label="网约车" value="RIDE_SHARE" />
                <el-option label="居家办公" value="WORK_FROM_HOME" />
              </el-select>
            </el-form-item>
            
            <el-form-item label="上班时间">
              <el-time-select
                v-model="profileForm.commuteStartTime"
                placeholder="选择开始时间"
                start="06:00"
                step="00:30"
                end="12:00"
              />
            </el-form-item>
            <el-form-item label="下班时间">
              <el-time-select
                v-model="profileForm.commuteEndTime"
                placeholder="选择结束时间"
                start="16:00"
                step="00:30"
                end="22:00"
              />
            </el-form-item>
            
            <el-form-item label="口罩敏感度">
              <el-select v-model="profileForm.maskSensitivity" placeholder="请选择">
                <el-option label="无影响" value="NONE" />
                <el-option label="轻微不适" value="MILD" />
                <el-option label="中等不适" value="MODERATE" />
                <el-option label="严重不适" value="SEVERE" />
              </el-select>
            </el-form-item>
          </el-form>
        </el-card>
      </el-col>
      
      <el-col :span="14">
        <el-card class="action-card">
          <template #header>
            <div class="card-header">
              <span>个性化出行建议</span>
              <el-button type="primary" @click="generateAdvice" :loading="generating">
                <el-icon><MagicStick /></el-icon>
                生成出行建议
              </el-button>
            </div>
          </template>
          
          <el-alert 
            v-if="!profileForm.userId" 
            title="请先填写用户ID并保存健康档案" 
            type="info" 
            show-icon
            :closable="false"
          />
          
          <div v-else-if="!latestAdvice" class="empty-state">
            <el-empty description="点击上方按钮生成出行建议" />
          </div>
          
          <div v-else>
            <el-row :gutter="20">
              <el-col :span="8">
                <el-card shadow="never">
                  <template #header>
                    <span>风险等级</span>
                  </template>
                  <div class="risk-display">
                    <el-tag :type="getRiskTagType(latestAdvice.riskLevel)" size="large">
                      {{ getRiskLevelText(latestAdvice.riskLevel) }}
                    </el-tag>
                  </div>
                </el-card>
              </el-col>
              <el-col :span="8">
                <el-card shadow="never">
                  <template #header>
                    <span>当前AQI</span>
                  </template>
                  <div class="aqi-display">
                    <span class="aqi-value" :style="{ color: getAqiColor(latestAdvice.currentAqi) }">
                      {{ latestAdvice.currentAqi || '-' }}
                    </span>
                  </div>
                </el-card>
              </el-col>
              <el-col :span="8">
                <el-card shadow="never">
                  <template #header>
                    <span>口罩推荐</span>
                  </template>
                  <div class="mask-display">
                    <el-tag v-if="latestAdvice.maskRecommendation" type="warning" size="large">
                      {{ getMaskTypeText(latestAdvice.recommendedMaskType) }}
                    </el-tag>
                    <span v-else class="no-mask">无需佩戴</span>
                  </div>
                </el-card>
              </el-col>
            </el-row>

            <el-divider content-position="left">风险描述</el-divider>
            <el-card shadow="never">
              <p class="risk-description">{{ latestAdvice.riskDescription || '暂无描述' }}</p>
            </el-card>

            <el-divider content-position="left">最佳戴口罩时段</el-divider>
            <el-card shadow="never">
              <p class="time-windows">{{ latestAdvice.bestMaskTimeWindows || '当前空气质量良好，无需特殊时段防护' }}</p>
            </el-card>

            <el-divider content-position="left" v-if="latestAdvice.avoidSegments">规避路段/时段</el-divider>
            <el-card shadow="never" v-if="latestAdvice.avoidSegments">
              <el-timeline>
                <el-timeline-item
                  v-for="(segment, index) in parseAvoidSegments()"
                  :key="index"
                  type="warning"
                >
                  <template #dot>
                    <el-icon><Warning /></el-icon>
                  </template>
                  <h4>{{ segment.name }}</h4>
                  <p class="light-color">{{ segment.info }}</p>
                </el-timeline-item>
              </el-timeline>
            </el-card>

            <el-divider content-position="left">出行建议</el-divider>
            <el-card shadow="never">
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-descriptions :column="1" border>
                    <el-descriptions-item label="出行方式建议">
                      {{ latestAdvice.travelAdvice || '暂无建议' }}
                    </el-descriptions-item>
                  </el-descriptions>
                </el-col>
                <el-col :span="12">
                  <el-descriptions :column="1" border>
                    <el-descriptions-item label="运动建议">
                      {{ latestAdvice.exerciseAdvice || '暂无建议' }}
                    </el-descriptions-item>
                  </el-descriptions>
                </el-col>
              </el-row>
            </el-card>

            <el-divider content-position="left">健康因子</el-divider>
            <el-row :gutter="20">
              <el-col :span="12">
                <el-statistic title="健康风险因子" :value="latestAdvice.healthFactor?.toFixed(2) || 1">
                  <template #suffix>倍</template>
                </el-statistic>
              </el-col>
              <el-col :span="12">
                <el-card shadow="never">
                  <template #header>
                    <span>健康描述</span>
                  </template>
                  <p class="health-description">{{ latestAdvice.healthDescription || '普通健康人群' }}</p>
                </el-card>
              </el-col>
            </el-row>

            <el-alert 
              v-if="latestAdvice.alertTriggered" 
              title="今日空气质量需要注意防护" 
              type="warning" 
              show-icon
              style="margin-top: 20px"
            />
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="history-card" style="margin-top: 20px">
      <template #header>
        <div class="card-header">
          <span>历史出行建议记录</span>
          <div>
            <el-date-picker
              v-model="historyFilter.dateRange"
              type="daterange"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              value-format="YYYY-MM-DD"
              size="small"
              style="width: 240px; margin-right: 10px"
            />
            <el-button type="primary" size="small" @click="loadHistory" :disabled="!profileForm.userId">
              <el-icon><Search /></el-icon>
              查询
            </el-button>
          </div>
        </div>
      </template>
      <el-table 
        :data="historyData" 
        style="width: 100%" 
        v-loading="historyLoading" 
        max-height="400"
        :empty-text="profileForm.userId ? '暂无历史记录' : '请先输入用户ID'"
      >
        <el-table-column prop="adviceDate" label="日期" min-width="120">
          <template #default="{ row }">
            {{ formatDate(row.adviceDate) }}
          </template>
        </el-table-column>
        <el-table-column prop="currentAqi" label="AQI" min-width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="getAqiTagType(row.currentAqi)" size="small">
              {{ row.currentAqi || '-' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="riskLevel" label="风险等级" min-width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="getRiskTagType(row.riskLevel)" size="small">
              {{ getRiskLevelText(row.riskLevel) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="maskRecommendation" label="口罩推荐" min-width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.maskRecommendation ? 'warning' : 'info'" size="small">
              {{ row.maskRecommendation ? getMaskTypeText(row.recommendedMaskType) : '无需佩戴' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="alertTriggered" label="是否预警" min-width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.alertTriggered ? 'danger' : 'success'" size="small">
              {{ row.alertTriggered ? '是' : '否' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="100" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="viewAdviceDetail(row)">
              查看详情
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
import { ref, reactive, computed, nextTick } from 'vue'
import { Check, MagicStick, Warning, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import dayjs from 'dayjs'
import { MOCK_REGIONS } from '@/utils/constants'
import { personalizedTravelApi } from '@/api'

const saving = ref(false)
const generating = ref(false)
const historyLoading = ref(false)
const profileFormRef = ref(null)
const latestAdvice = ref(null)

const profileForm = reactive({
  userId: '',
  regionCode: '',
  gender: 'UNKNOWN',
  age: null,
  hasRespiratoryDisease: false,
  respiratoryDiseaseTypes: [],
  hasAllergy: false,
  allergyTypes: [],
  smokingStatus: '',
  exerciseFrequency: '',
  maskSensitivity: 'NONE',
  commuteMode: '',
  commuteStartTime: '',
  commuteEndTime: ''
})

const profileRules = {
  userId: [
    { required: true, message: '请输入用户ID', trigger: 'blur' }
  ]
}

const historyFilter = reactive({
  dateRange: []
})

const pagination = reactive({
  currentPage: 1,
  pageSize: 20,
  total: 0
})

const historyData = ref([])

const regions = computed(() => MOCK_REGIONS)

const formatDate = (date) => {
  if (!date) return '-'
  return dayjs(date).format('YYYY-MM-DD')
}

const getRiskTagType = (level) => {
  if (!level) return 'info'
  switch (level) {
    case 'VERY_HIGH': return 'danger'
    case 'HIGH': return 'warning'
    case 'MEDIUM': return 'primary'
    case 'LOW': return 'success'
    default: return 'info'
  }
}

const getRiskLevelText = (level) => {
  if (!level) return '-'
  const map = {
    'LOW': '低风险',
    'MEDIUM': '中风险',
    'HIGH': '高风险',
    'VERY_HIGH': '极高风险'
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

const getAqiTagType = (aqi) => {
  if (aqi == null) return 'info'
  if (aqi <= 50) return 'success'
  if (aqi <= 100) return 'warning'
  if (aqi <= 150) return 'danger'
  return 'danger'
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

const parseAvoidSegments = () => {
  if (!latestAdvice.value?.avoidSegments) return []
  return latestAdvice.value.avoidSegments.split('; ').map(item => {
    const [name, info] = item.split('（')
    return {
      name: name.trim(),
      info: info ? info.replace('）', '') : ''
    }
  })
}

const loadUserProfile = async () => {
  if (!profileForm.userId) return
  
  try {
    const result = await personalizedTravelApi.getProfile(profileForm.userId)
    
    if (result) {
      profileForm.regionCode = result.regionCode || ''
      profileForm.gender = result.gender || 'UNKNOWN'
      profileForm.age = result.age
      profileForm.hasRespiratoryDisease = result.hasRespiratoryDisease || false
      profileForm.respiratoryDiseaseTypes = result.respiratoryDiseaseTypes || []
      profileForm.hasAllergy = result.hasAllergy || false
      profileForm.allergyTypes = result.allergyTypes || []
      profileForm.smokingStatus = result.smokingStatus || ''
      profileForm.exerciseFrequency = result.exerciseFrequency || ''
      profileForm.maskSensitivity = result.maskSensitivity || 'NONE'
      profileForm.commuteMode = result.commuteMode || ''
      profileForm.commuteStartTime = result.commuteStartTime || ''
      profileForm.commuteEndTime = result.commuteEndTime || ''
      
      ElMessage.success('已加载用户档案')
      
      loadLatestAdvice()
    }
  } catch (error) {
    console.log('No existing profile found')
  }
}

const handleSaveProfile = async () => {
  if (!profileForm.userId) {
    ElMessage.warning('请输入用户ID')
    return
  }
  
  if (!profileForm.regionCode) {
    ElMessage.warning('请选择区域')
    return
  }
  
  saving.value = true
  
  try {
    await personalizedTravelApi.saveProfile({ ...profileForm })
    ElMessage.success('健康档案保存成功')
  } catch (error) {
    ElMessage.error(error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

const generateAdvice = async () => {
  if (!profileForm.userId) {
    ElMessage.warning('请先输入用户ID并保存健康档案')
    return
  }
  
  generating.value = true
  
  try {
    const result = await personalizedTravelApi.generateAdvice(profileForm.userId)
    latestAdvice.value = result
    ElMessage.success('出行建议已生成')
    loadHistory()
  } catch (error) {
    ElMessage.error(error.message || '生成失败')
  } finally {
    generating.value = false
  }
}

const loadLatestAdvice = async () => {
  if (!profileForm.userId) return
  
  try {
    const result = await personalizedTravelApi.getLatestAdvice(profileForm.userId)
    latestAdvice.value = result
  } catch (error) {
    console.log('No latest advice found')
  }
}

const loadHistory = async () => {
  if (!profileForm.userId) return
  
  historyLoading.value = true
  
  try {
    const params = {
      userId: profileForm.userId,
      page: pagination.currentPage,
      size: pagination.pageSize
    }
    
    if (historyFilter.dateRange?.length === 2) {
      params.startDate = historyFilter.dateRange[0]
      params.endDate = historyFilter.dateRange[1]
    }
    
    const result = await personalizedTravelApi.getAdviceHistory(params)
    
    historyData.value = result.content || result.records || []
    pagination.total = result.totalElements || result.total || 0
  } catch (error) {
    console.log('Load history error:', error.message)
  } finally {
    historyLoading.value = false
  }
}

const viewAdviceDetail = (row) => {
  latestAdvice.value = row
}
</script>

<style scoped>
.personalized-travel {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.profile-card,
.action-card,
.history-card {
  margin-bottom: 0;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.empty-state {
  padding: 40px 0;
}

.risk-display,
.aqi-display,
.mask-display {
  text-align: center;
  padding: 15px 0;
}

.aqi-value {
  font-size: 32px;
  font-weight: bold;
}

.no-mask {
  color: #67C23A;
  font-weight: bold;
}

.risk-description,
.time-windows {
  margin: 0;
  color: #606266;
  line-height: 1.8;
  white-space: pre-wrap;
}

.health-description {
  margin: 0;
  color: #606266;
}

.light-color {
  color: #909399;
  font-size: 12px;
}

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
