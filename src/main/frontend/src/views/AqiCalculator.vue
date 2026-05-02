<template>
  <div class="aqi-calculator">
    <el-row :gutter="20">
      <el-col :span="10">
        <el-card>
          <template #header>
            <span>污染物浓度输入</span>
          </template>
          
          <el-form :model="concentrationForm" label-width="100px">
            <el-form-item label="PM2.5">
              <el-input-number 
                v-model="concentrationForm.pm2_5" 
                :min="0" 
                :max="500" 
                :precision="2"
                :controls="false"
                style="width: 100%"
                placeholder="请输入浓度值"
              />
              <span class="unit">μg/m³</span>
            </el-form-item>
            
            <el-form-item label="PM10">
              <el-input-number 
                v-model="concentrationForm.pm10" 
                :min="0" 
                :max="500" 
                :precision="2"
                :controls="false"
                style="width: 100%"
                placeholder="请输入浓度值"
              />
              <span class="unit">μg/m³</span>
            </el-form-item>
            
            <el-form-item label="SO2">
              <el-input-number 
                v-model="concentrationForm.so2" 
                :min="0" 
                :max="2100" 
                :precision="2"
                :controls="false"
                style="width: 100%"
                placeholder="请输入浓度值"
              />
              <span class="unit">μg/m³</span>
            </el-form-item>
            
            <el-form-item label="NO2">
              <el-input-number 
                v-model="concentrationForm.no2" 
                :min="0" 
                :max="750" 
                :precision="2"
                :controls="false"
                style="width: 100%"
                placeholder="请输入浓度值"
              />
              <span class="unit">μg/m³</span>
            </el-form-item>
            
            <el-form-item label="CO">
              <el-input-number 
                v-model="concentrationForm.co" 
                :min="0" 
                :max="40" 
                :precision="2"
                :controls="false"
                style="width: 100%"
                placeholder="请输入浓度值"
              />
              <span class="unit">mg/m³</span>
            </el-form-item>
            
            <el-form-item label="O3">
              <el-input-number 
                v-model="concentrationForm.o3" 
                :min="0" 
                :max="1000" 
                :precision="2"
                :controls="false"
                style="width: 100%"
                placeholder="请输入浓度值"
              />
              <span class="unit">μg/m³</span>
            </el-form-item>
            
            <el-form-item>
              <el-button type="primary" @click="handleCalculate" :loading="calculating">
                <el-icon><Calculator /></el-icon>
                计算 AQI
              </el-button>
              <el-button @click="handleReset">
                <el-icon><Refresh /></el-icon>
                重置
              </el-button>
            </el-form-item>
          </el-form>
          
          <el-divider content-position="left">快速示例</el-divider>
          
          <el-row :gutter="10">
            <el-col :span="12">
              <el-button type="success" plain @click="fillExample('excellent')" style="width: 100%">
                优（AQI: 30）
              </el-button>
            </el-col>
            <el-col :span="12">
              <el-button type="warning" plain @click="fillExample('good')" style="width: 100%">
                良（AQI: 75）
              </el-button>
            </el-col>
          </el-row>
          
          <el-row :gutter="10" style="margin-top: 10px">
            <el-col :span="12">
              <el-button type="danger" plain @click="fillExample('light')" style="width: 100%">
                轻度污染（AQI: 120）
              </el-button>
            </el-col>
            <el-col :span="12">
              <el-button type="danger" plain @click="fillExample('moderate')" style="width: 100%">
                中度污染（AQI: 180）
              </el-button>
            </el-col>
          </el-row>
          
          <el-row :gutter="10" style="margin-top: 10px">
            <el-col :span="12">
              <el-button type="info" plain @click="fillExample('heavy')" style="width: 100%">
                重度污染（AQI: 250）
              </el-button>
            </el-col>
            <el-col :span="12">
              <el-button type="info" plain @click="fillExample('severe')" style="width: 100%">
                严重污染（AQI: 350）
              </el-button>
            </el-col>
          </el-row>
        </el-card>
      </el-col>
      
      <el-col :span="14">
        <el-card v-if="calculationResult">
          <template #header>
            <div class="result-header">
              <span>计算结果</span>
              <el-tag :type="getTagType(calculationResult.airQualityLevel?.levelName)" size="large">
                {{ calculationResult.airQualityLevel?.levelName || '-' }}
              </el-tag>
            </div>
          </template>
          
          <el-row :gutter="20">
            <el-col :span="10">
              <div class="gauge-wrapper">
                <AqiGauge :aqi="calculationResult.aqi || 0" title="空气质量指数" />
              </div>
            </el-col>
            <el-col :span="14">
              <el-descriptions :column="1" border>
                <el-descriptions-item label="AQI">
                  <span class="result-aqi" :style="{ color: calculationResult.levelColor }">
                    {{ calculationResult.aqi || '-' }}
                  </span>
                </el-descriptions-item>
                <el-descriptions-item label="空气质量等级">
                  <el-tag :type="getTagType(calculationResult.airQualityLevel?.levelName)" size="large">
                    {{ calculationResult.airQualityLevel?.levelName || '-' }}
                  </el-tag>
                </el-descriptions-item>
                <el-descriptions-item label="首要污染物">
                  <span v-if="calculationResult.primaryPollutant" class="primary-pollutant">
                    {{ getPollutantName(calculationResult.primaryPollutant) }}
                  </span>
                  <span v-else class="no-primary">无（AQI ≤ 50）</span>
                </el-descriptions-item>
              </el-descriptions>
            </el-col>
          </el-row>
          
          <el-divider content-position="left">健康建议</el-divider>
          
          <el-alert :type="getAlertType(calculationResult.airQualityLevel?.levelName)" show-icon>
            <template #title>
              <span>{{ calculationResult.airQualityLevel?.levelName || '-' }}</span>
            </template>
            {{ calculationResult.healthAdvice || '请输入污染物浓度值进行计算' }}
          </el-alert>
          
          <el-divider content-position="left">各污染物分指数（IAQI）</el-divider>
          
          <el-table :data="iaqiTableData" style="width: 100%">
            <el-table-column prop="name" label="污染物" width="100" align="center" />
            <el-table-column prop="concentration" label="浓度值" width="150" align="center">
              <template #default="{ row }">
                {{ row.concentration }} {{ row.unit }}
              </template>
            </el-table-column>
            <el-table-column prop="iaqi" label="分指数（IAQI）" width="120" align="center">
              <template #default="{ row }">
                <el-tag :type="getTagTypeByIaqi(row.iaqi)" size="small">
                  {{ row.iaqi !== null ? row.iaqi : '-' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="isPrimary" label="是否首要污染物" width="150" align="center">
              <template #default="{ row }">
                <el-tag v-if="row.isPrimary" type="danger" size="small">
                  是
                </el-tag>
                <span v-else class="no-primary">否</span>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
        
        <el-card v-else class="empty-card">
          <el-empty description="请输入污染物浓度值并点击计算按钮">
            <el-button type="primary" @click="fillExample('excellent')">
              试试示例数据
            </el-button>
          </el-empty>
        </el-card>
      </el-col>
    </el-row>
    
    <el-card style="margin-top: 20px">
      <template #header>
        <span>AQI 计算说明</span>
      </template>
      
      <el-row :gutter="20">
        <el-col :span="12">
          <h4>AQI 分级标准</h4>
          <el-table :data="aqiLevels" style="width: 100%" size="small">
            <el-table-column prop="level" label="等级" width="100" align="center">
              <template #default="{ row }">
                <span :style="{ color: row.color, fontWeight: 'bold' }">{{ row.level }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="aqiRange" label="AQI 范围" width="120" align="center" />
            <el-table-column prop="color" label="标识颜色" width="100" align="center">
              <template #default="{ row }">
                <span class="color-block" :style="{ backgroundColor: row.color }"></span>
              </template>
            </el-table-column>
          </el-table>
        </el-col>
        <el-col :span="12">
          <h4>计算方法说明</h4>
          <el-descriptions :column="1" border size="small">
            <el-descriptions-item label="IAQI 计算公式">
              <code>IAQI = (IAQI_Hi - IAQI_Lo) / (BP_Hi - BP_Lo) × (C - BP_Lo) + IAQI_Lo</code>
              <div style="margin-top: 8px; font-size: 12px; color: #666;">
                其中：C = 污染物浓度，BP = 浓度限值，IAQI = 空气质量分指数
              </div>
            </el-descriptions-item>
            <el-descriptions-item label="AQI 确定原则">
              <div>AQI = max(IAQI<sub>PM2.5</sub>, IAQI<sub>PM10</sub>, IAQI<sub>SO2</sub>, IAQI<sub>NO2</sub>, IAQI<sub>CO</sub>, IAQI<sub>O3</sub>)</div>
              <div style="margin-top: 8px; font-size: 12px; color: #666;">
                取各污染物分指数中的最大值作为 AQI
              </div>
            </el-descriptions-item>
            <el-descriptions-item label="首要污染物确定">
              <div>当 AQI > 50 时，IAQI 最大的污染物为首要污染物</div>
              <div style="margin-top: 8px; font-size: 12px; color: #666;">
                若 AQI ≤ 50，则无首要污染物
              </div>
            </el-descriptions-item>
          </el-descriptions>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, reactive } from 'vue'
import { Calculator, Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import AqiGauge from '@/components/AqiGauge.vue'
import { AIR_QUALITY_LEVELS, getAqiLevel } from '@/utils/constants'
import { aqiApi } from '@/api'

const calculating = ref(false)
const calculationResult = ref(null)

const concentrationForm = reactive({
  pm2_5: null,
  pm10: null,
  so2: null,
  no2: null,
  co: null,
  o3: null
})

const aqiLevels = computed(() => AIR_QUALITY_LEVELS.map(level => ({
  level: level.level,
  aqiRange: `${level.minAqi} - ${level.maxAqi}`,
  color: level.color
})))

const iaqiTableData = computed(() => {
  if (!calculationResult.value) return []
  
  const { iaqiMap = {}, concentrationMap = {}, primaryPollutant } = calculationResult.value
  const pollutantList = [
    { code: 'PM2_5', name: 'PM2.5', field: 'PM2_5', unit: 'μg/m³' },
    { code: 'PM10', name: 'PM10', field: 'PM10', unit: 'μg/m³' },
    { code: 'SO2', name: 'SO2', field: 'SO2', unit: 'μg/m³' },
    { code: 'NO2', name: 'NO2', field: 'NO2', unit: 'μg/m³' },
    { code: 'CO', name: 'CO', field: 'CO', unit: 'mg/m³' },
    { code: 'O3', name: 'O3', field: 'O3', unit: 'μg/m³' }
  ]
  
  return pollutantList.map(p => ({
    ...p,
    concentration: concentrationMap[p.field],
    iaqi: iaqiMap[p.field],
    isPrimary: primaryPollutant === p.field
  }))
})

const getPollutantName = (code) => {
  const names = {
    PM2_5: 'PM2.5',
    PM10: 'PM10',
    SO2: 'SO2',
    NO2: 'NO2',
    CO: 'CO',
    O3: 'O3'
  }
  return names[code] || code
}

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

const getTagTypeByIaqi = (iaqi) => {
  if (iaqi === null) return 'info'
  const level = getAqiLevel(iaqi)
  return getTagType(level.level)
}

const getAlertType = (level) => {
  const typeMap = {
    '优': 'success',
    '良': 'warning',
    '轻度污染': 'warning',
    '中度污染': 'error',
    '重度污染': 'error',
    '严重污染': 'error'
  }
  return typeMap[level] || 'info'
}

const handleCalculate = async () => {
  const hasValue = Object.values(concentrationForm).some(v => v !== null && v !== undefined)
  
  if (!hasValue) {
    ElMessage.warning('请至少输入一个污染物浓度值')
    return
  }
  
  calculating.value = true
  
  try {
    const result = await aqiApi.calculate({
      pm2_5: concentrationForm.pm2_5,
      pm10: concentrationForm.pm10,
      so2: concentrationForm.so2,
      no2: concentrationForm.no2,
      co: concentrationForm.co,
      o3: concentrationForm.o3
    })
    calculationResult.value = result
    ElMessage.success('计算成功')
  } catch (error) {
    ElMessage.error(error.message || '计算失败')
  } finally {
    calculating.value = false
  }
}

const handleReset = () => {
  concentrationForm.pm2_5 = null
  concentrationForm.pm10 = null
  concentrationForm.so2 = null
  concentrationForm.no2 = null
  concentrationForm.co = null
  concentrationForm.o3 = null
  calculationResult.value = null
}

const fillExample = (type) => {
  const examples = {
    excellent: { pm2_5: 20, pm10: 30, so2: 10, no2: 20, co: 1.5, o3: 50 },
    good: { pm2_5: 55, pm10: 80, so2: 60, no2: 55, co: 5, o3: 180 },
    light: { pm2_5: 90, pm10: 180, so2: 200, no2: 120, co: 9, o3: 250 },
    moderate: { pm2_5: 130, pm10: 300, so2: 600, no2: 240, co: 12, o3: 360 },
    heavy: { pm2_5: 200, pm10: 380, so2: 1000, no2: 400, co: 20, o3: 600 },
    severe: { pm2_5: 350, pm10: 450, so2: 1800, no2: 600, co: 35, o3: 900 }
  }
  
  const example = examples[type]
  if (example) {
    Object.assign(concentrationForm, example)
  }
}
</script>

<style scoped>
.aqi-calculator {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.unit {
  margin-left: 10px;
  color: #999;
  font-size: 12px;
}

.result-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.result-aqi {
  font-size: 32px;
  font-weight: bold;
}

.primary-pollutant {
  color: #F56C6C;
  font-weight: bold;
}

.no-primary {
  color: #999;
}

.gauge-wrapper {
  height: 300px;
}

.empty-card {
  min-height: 400px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.color-block {
  display: inline-block;
  width: 60px;
  height: 20px;
  border-radius: 4px;
  border: 1px solid #ddd;
}

h4 {
  margin-bottom: 15px;
  color: #333;
}
</style>
