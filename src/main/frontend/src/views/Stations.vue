<template>
  <div class="stations-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>监测点列表</span>
          <el-button type="primary" @click="handleAdd">
            <el-icon><Plus /></el-icon>
            新增监测点
          </el-button>
        </div>
      </template>
      
      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-form-item label="城市">
          <el-select v-model="searchForm.cityCode" placeholder="请选择城市" clearable>
            <el-option
              v-for="city in cities"
              :key="city.code"
              :label="city.name"
              :value="city.code"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="监测点名称">
          <el-input v-model="searchForm.keyword" placeholder="请输入关键词" clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            搜索
          </el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
      
      <el-table :data="tableData" style="width: 100%" v-loading="loading">
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="code" label="监测点代码" min-width="120" />
        <el-table-column prop="name" label="监测点名称" min-width="150" />
        <el-table-column prop="cityName" label="所属城市" min-width="100" />
        <el-table-column prop="address" label="地址" min-width="200" />
        <el-table-column prop="latitude" label="纬度" min-width="100" align="center" />
        <el-table-column prop="longitude" label="经度" min-width="100" align="center" />
        <el-table-column prop="active" label="状态" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.active ? 'success' : 'danger'" size="small">
              {{ row.active ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="handleView(row)">
              查看
            </el-button>
            <el-button type="primary" link size="small" @click="handleEdit(row)">
              编辑
            </el-button>
            <el-button type="danger" link size="small" @click="handleDelete(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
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

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="600px">
      <el-form :model="stationForm" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="监测点代码" prop="code">
          <el-input v-model="stationForm.code" :disabled="isEdit" placeholder="请输入监测点代码" />
        </el-form-item>
        <el-form-item label="监测点名称" prop="name">
          <el-input v-model="stationForm.name" placeholder="请输入监测点名称" />
        </el-form-item>
        <el-form-item label="所属城市" prop="cityCode">
          <el-select v-model="stationForm.cityCode" placeholder="请选择城市" style="width: 100%" @change="handleCitySelect">
            <el-option
              v-for="city in cities"
              :key="city.code"
              :label="city.name"
              :value="city.code"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="城市名称">
          <el-input v-model="stationForm.cityName" placeholder="请输入城市名称" disabled />
        </el-form-item>
        <el-form-item label="区域代码">
          <el-input v-model="stationForm.regionCode" placeholder="请输入区域代码" />
        </el-form-item>
        <el-form-item label="区域名称">
          <el-input v-model="stationForm.regionName" placeholder="请输入区域名称" />
        </el-form-item>
        <el-form-item label="地址" prop="address">
          <el-input v-model="stationForm.address" type="textarea" :rows="2" placeholder="请输入地址" />
        </el-form-item>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="纬度" prop="latitude">
              <el-input-number v-model="stationForm.latitude" :precision="6" :min="-90" :max="90" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="经度" prop="longitude">
              <el-input-number v-model="stationForm.longitude" :precision="6" :min="-180" :max="180" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="状态">
          <el-switch v-model="stationForm.active" active-text="启用" inactive-text="禁用" />
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="监测点详情" width="600px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="监测点代码">{{ detailData.code }}</el-descriptions-item>
        <el-descriptions-item label="监测点名称">{{ detailData.name }}</el-descriptions-item>
        <el-descriptions-item label="所属城市">{{ detailData.cityName }}</el-descriptions-item>
        <el-descriptions-item label="区域">{{ detailData.regionName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="地址" :span="2">{{ detailData.address || '-' }}</el-descriptions-item>
        <el-descriptions-item label="纬度">{{ detailData.latitude }}</el-descriptions-item>
        <el-descriptions-item label="经度">{{ detailData.longitude }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="detailData.active ? 'success' : 'danger'" size="small">
            {{ detailData.active ? '启用' : '禁用' }}
          </el-tag>
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { Plus, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { MOCK_CITIES, MOCK_STATIONS } from '@/utils/constants'

const loading = ref(false)
const dialogVisible = ref(false)
const detailVisible = ref(false)
const isEdit = ref(false)
const formRef = ref(null)

const searchForm = reactive({
  cityCode: '',
  keyword: ''
})

const pagination = reactive({
  currentPage: 1,
  pageSize: 10,
  total: 0
})

const stationForm = reactive({
  id: null,
  code: '',
  name: '',
  cityCode: '',
  cityName: '',
  regionCode: '',
  regionName: '',
  address: '',
  latitude: 0,
  longitude: 0,
  active: true
})

const detailData = ref({})

const cities = computed(() => MOCK_CITIES)
const allStations = ref([...MOCK_STATIONS])

const tableData = computed(() => {
  let data = allStations.value
  
  if (searchForm.cityCode) {
    data = data.filter(s => s.cityCode === searchForm.cityCode)
  }
  
  if (searchForm.keyword) {
    const keyword = searchForm.keyword.toLowerCase()
    data = data.filter(s => 
      s.name.toLowerCase().includes(keyword) ||
      s.code.toLowerCase().includes(keyword)
    )
  }
  
  pagination.total = data.length
  
  const start = (pagination.currentPage - 1) * pagination.pageSize
  const end = start + pagination.pageSize
  
  return data.slice(start, end)
})

const dialogTitle = computed(() => isEdit.value ? '编辑监测点' : '新增监测点')

const rules = {
  code: [
    { required: true, message: '请输入监测点代码', trigger: 'blur' }
  ],
  name: [
    { required: true, message: '请输入监测点名称', trigger: 'blur' }
  ],
  cityCode: [
    { required: true, message: '请选择城市', trigger: 'change' }
  ],
  address: [
    { required: true, message: '请输入地址', trigger: 'blur' }
  ],
  latitude: [
    { required: true, message: '请输入纬度', trigger: 'blur' }
  ],
  longitude: [
    { required: true, message: '请输入经度', trigger: 'blur' }
  ]
}

const resetForm = () => {
  stationForm.id = null
  stationForm.code = ''
  stationForm.name = ''
  stationForm.cityCode = ''
  stationForm.cityName = ''
  stationForm.regionCode = ''
  stationForm.regionName = ''
  stationForm.address = ''
  stationForm.latitude = 0
  stationForm.longitude = 0
  stationForm.active = true
  formRef.value?.resetFields()
}

const handleAdd = () => {
  isEdit.value = false
  resetForm()
  dialogVisible.value = true
}

const handleEdit = (row) => {
  isEdit.value = true
  Object.assign(stationForm, { ...row })
  dialogVisible.value = true
}

const handleView = (row) => {
  detailData.value = { ...row }
  detailVisible.value = true
}

const handleDelete = (row) => {
  ElMessageBox.confirm(
    `确定要删除监测点"${row.name}"吗？`,
    '提示',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(() => {
    const index = allStations.value.findIndex(s => s.code === row.code)
    if (index > -1) {
      allStations.value.splice(index, 1)
    }
    ElMessage.success('删除成功')
  }).catch(() => {
    // 取消删除
  })
}

const handleCitySelect = (code) => {
  const city = cities.value.find(c => c.code === code)
  if (city) {
    stationForm.cityName = city.name
  }
}

const handleSubmit = () => {
  formRef.value.validate((valid) => {
    if (valid) {
      if (isEdit.value) {
        const index = allStations.value.findIndex(s => s.code === stationForm.code)
        if (index > -1) {
          allStations.value[index] = { ...stationForm }
        }
        ElMessage.success('更新成功')
      } else {
        const exists = allStations.value.find(s => s.code === stationForm.code)
        if (exists) {
          ElMessage.error('监测点代码已存在')
          return
        }
        allStations.value.push({ ...stationForm })
        ElMessage.success('添加成功')
      }
      dialogVisible.value = false
    }
  })
}

const handleSearch = () => {
  pagination.currentPage = 1
}

const handleReset = () => {
  searchForm.cityCode = ''
  searchForm.keyword = ''
  pagination.currentPage = 1
}

const handleSizeChange = () => {
  // 处理分页大小变化
}

const handleCurrentChange = () => {
  // 处理页码变化
}

onMounted(() => {
  // 初始化数据
})
</script>

<style scoped>
.stations-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.search-form {
  margin-bottom: 20px;
}

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
