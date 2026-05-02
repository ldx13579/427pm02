<template>
  <div ref="chartRef" class="heatmap-chart"></div>
</template>

<script setup>
import { ref, onMounted, watch, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import { getAqiLevel } from '@/utils/constants'

const props = defineProps({
  data: {
    type: Array,
    default: () => []
  },
  title: {
    type: String,
    default: '空气质量分布热力图'
  }
})

const chartRef = ref(null)
let chart = null

const getVisualMapPieces = () => {
  return [
    { min: 0, max: 50, color: '#00E400', label: '优' },
    { min: 51, max: 100, color: '#FFFF00', label: '良' },
    { min: 101, max: 150, color: '#FF7E00', label: '轻度污染' },
    { min: 151, max: 200, color: '#FF0000', label: '中度污染' },
    { min: 201, max: 300, color: '#99004C', label: '重度污染' },
    { min: 301, max: 500, color: '#7E0023', label: '严重污染' }
  ]
}

const initChart = () => {
  if (!chartRef.value) return
  
  chart = echarts.init(chartRef.value)
  
  const scatterData = props.data.map(item => ({
    name: item.stationName,
    value: [item.longitude, item.latitude, item.aqi, item.cityName],
    itemStyle: {
      color: getAqiLevel(item.aqi).color
    }
  }))
  
  const minLng = Math.min(...props.data.map(d => d.longitude)) - 0.5
  const maxLng = Math.max(...props.data.map(d => d.longitude)) + 0.5
  const minLat = Math.min(...props.data.map(d => d.latitude)) - 0.5
  const maxLat = Math.max(...props.data.map(d => d.latitude)) + 0.5
  
  const centerLng = (minLng + maxLng) / 2
  const centerLat = (minLat + maxLat) / 2
  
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
      trigger: 'item',
      formatter: (params) => {
        const { name, value } = params
        const aqi = value[2]
        const cityName = value[3]
        const level = getAqiLevel(aqi)
        return `
          <div style="font-weight: bold;">${name}</div>
          <div>城市：${cityName}</div>
          <div>AQI：<span style="color: ${level.color}; font-weight: bold;">${aqi}</span></div>
          <div>等级：<span style="color: ${level.color};">${level.level}</span></div>
        `
      }
    },
    visualMap: {
      show: true,
      min: 0,
      max: 500,
      left: 'left',
      bottom: '5%',
      text: ['高', '低'],
      calculable: true,
      inRange: {
        color: ['#00E400', '#FFFF00', '#FF7E00', '#FF0000', '#99004C', '#7E0023']
      },
      pieces: getVisualMapPieces(),
      textStyle: {
        fontSize: 10
      }
    },
    grid: {
      left: '10%',
      right: '10%',
      top: '60px',
      bottom: '80px'
    },
    xAxis: {
      type: 'value',
      min: minLng,
      max: maxLng,
      name: '经度',
      axisLabel: {
        formatter: '{value}°',
        fontSize: 10
      },
      splitLine: {
        lineStyle: {
          type: 'dashed',
          color: '#ddd'
        }
      }
    },
    yAxis: {
      type: 'value',
      min: minLat,
      max: maxLat,
      name: '纬度',
      axisLabel: {
        formatter: '{value}°',
        fontSize: 10
      },
      splitLine: {
        lineStyle: {
          type: 'dashed',
          color: '#ddd'
        }
      }
    },
    series: [
      {
        type: 'scatter',
        coordinateSystem: 'cartesian2d',
        symbolSize: (val) => {
          const aqi = val[2]
          return Math.max(8, Math.min(30, 8 + aqi / 20))
        },
        encode: {
          value: 2
        },
        label: {
          show: true,
          formatter: (params) => {
            return params.name
          },
          position: 'top',
          fontSize: 9,
          color: '#333'
        },
        itemStyle: {
          shadowBlur: 10,
          shadowColor: 'rgba(0, 0, 0, 0.2)'
        },
        data: scatterData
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

watch(() => props.data, () => {
  updateChart()
}, { deep: true })

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chart?.dispose()
})
</script>

<style scoped>
.heatmap-chart {
  width: 100%;
  height: 100%;
}
</style>
