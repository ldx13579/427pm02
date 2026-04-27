<template>
  <div ref="chartRef" class="trend-chart"></div>
</template>

<script setup>
import { ref, onMounted, watch, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import dayjs from 'dayjs'

const props = defineProps({
  data: {
    type: Array,
    default: () => []
  },
  pollutantType: {
    type: String,
    default: 'PM2_5'
  },
  title: {
    type: String,
    default: '污染物浓度趋势'
  }
})

const chartRef = ref(null)
let chart = null

const pollutantConfig = {
  PM2_5: { name: 'PM2.5', unit: 'μg/m³', color: '#FF6B6B' },
  PM10: { name: 'PM10', unit: 'μg/m³', color: '#4ECDC4' },
  SO2: { name: 'SO2', unit: 'μg/m³', color: '#45B7D1' },
  NO2: { name: 'NO2', unit: 'μg/m³', color: '#96CEB4' },
  CO: { name: 'CO', unit: 'mg/m³', color: '#FFEAA7' },
  O3: { name: 'O3', unit: 'μg/m³', color: '#DDA0DD' },
  AQI: { name: 'AQI', unit: '', color: '#409EFF' }
}

const getFieldName = (type) => {
  if (type === 'AQI') return 'aqi'
  return type.toLowerCase()
}

const initChart = () => {
  if (!chartRef.value) return
  
  chart = echarts.init(chartRef.value)
  
  const config = pollutantConfig[props.pollutantType] || pollutantConfig.PM2_5
  
  const xData = props.data.map(item => 
    dayjs(item.recordTime).format('HH:mm')
  )
  
  const yData = props.data.map(item => {
    const fieldName = getFieldName(props.pollutantType)
    return item[fieldName]
  })
  
  const option = {
    title: {
      text: props.title,
      left: 'center',
      top: 10,
      textStyle: {
        fontSize: 14,
        color: '#333'
      }
    },
    tooltip: {
      trigger: 'axis',
      formatter: (params) => {
        const param = params[0]
        return `${param.axisValue}<br/>${config.name}: ${param.value} ${config.unit}`
      }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      top: '50px',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: xData,
      axisLabel: {
        rotate: 45,
        fontSize: 10
      }
    },
    yAxis: {
      type: 'value',
      name: config.unit,
      axisLabel: {
        fontSize: 10
      }
    },
    series: [
      {
        name: config.name,
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 4,
        sampling: 'lttb',
        itemStyle: {
          color: config.color
        },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: config.color + '80' },
            { offset: 1, color: config.color + '10' }
          ])
        },
        data: yData
      }
    ]
  }
  
  chart.setOption(option)
}

const updateChart = () => {
  if (!chart) return
  initChart()
}

const handleResize = () => {
  chart?.resize()
}

onMounted(() => {
  initChart()
  window.addEventListener('resize', handleResize)
})

watch(() => [props.data, props.pollutantType], () => {
  updateChart()
}, { deep: true })

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chart?.dispose()
})
</script>

<style scoped>
.trend-chart {
  width: 100%;
  height: 100%;
}
</style>
