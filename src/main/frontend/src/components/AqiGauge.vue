<template>
  <div ref="chartRef" class="gauge-chart"></div>
</template>

<script setup>
import { ref, onMounted, watch, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import { AIR_QUALITY_LEVELS } from '@/utils/constants'

const props = defineProps({
  aqi: {
    type: Number,
    default: 0
  },
  title: {
    type: String,
    default: '空气质量指数'
  }
})

const chartRef = ref(null)
let chart = null

const getAqiLevel = (aqi) => {
  for (const level of AIR_QUALITY_LEVELS) {
    if (aqi >= level.minAqi && aqi <= level.maxAqi) {
      return level
    }
  }
  return AIR_QUALITY_LEVELS[AIR_QUALITY_LEVELS.length - 1]
}

const initChart = () => {
  if (!chartRef.value) return
  
  chart = echarts.init(chartRef.value)
  
  const level = getAqiLevel(props.aqi)
  
  const axisData = AIR_QUALITY_LEVELS.map(l => ({
    value: l.maxAqi,
    name: l.level,
    color: l.color
  }))
  
  const axisLine = {
    lineStyle: {
      width: 30,
      color: AIR_QUALITY_LEVELS.map(l => [l.maxAqi / 500, l.color])
    }
  }
  
  const splitLine = {
    lineStyle: {
      width: 2,
      color: '#fff'
    }
  }
  
  const axisLabel = {
    distance: 38,
    color: '#333',
    fontSize: 10,
    formatter: (value) => {
      if (value === 50) return '优'
      if (value === 100) return '良'
      if (value === 150) return '轻度'
      if (value === 200) return '中度'
      if (value === 300) return '重度'
      if (value === 500) return '严重'
      return ''
    }
  }
  
  const pointer = {
    icon: 'path://M12.8,0.7l12,40.1H0.7L12.8,0.7z',
    length: '12%',
    width: 20,
    offsetCenter: [0, '-60%'],
    itemStyle: {
      color: level.color
    }
  }
  
  const title = {
    offsetCenter: [0, '-20%'],
    fontSize: 14,
    color: '#666'
  }
  
  const detail = {
    valueAnimation: true,
    fontSize: 36,
    offsetCenter: [0, '10%'],
    formatter: '{value}',
    color: level.color,
    rich: {
      value: {
        fontSize: 48,
        fontWeight: 'bold'
      },
      unit: {
        fontSize: 16,
        color: '#999',
        padding: [0, 0, -20, 5]
      }
    }
  }
  
  const option = {
    series: [
      {
        type: 'gauge',
        startAngle: 225,
        endAngle: -45,
        min: 0,
        max: 500,
        splitNumber: 10,
        radius: '90%',
        axisLine,
        splitLine,
        axisTick: {
          show: false
        },
        axisLabel,
        pointer,
        anchor: {
          show: true,
          showAbove: true,
          size: 18,
          itemStyle: {
            borderWidth: 8,
            borderColor: level.color
          }
        },
        title,
        detail,
        data: [
          {
            value: props.aqi,
            name: props.title
          }
        ]
      }
    ]
  }
  
  chart.setOption(option)
}

const updateChart = () => {
  if (!chart) return
  
  const level = getAqiLevel(props.aqi)
  
  chart.setOption({
    series: [
      {
        pointer: {
          itemStyle: {
            color: level.color
          }
        },
        anchor: {
          itemStyle: {
            borderColor: level.color
          }
        },
        detail: {
          color: level.color
        },
        data: [
          {
            value: props.aqi,
            name: props.title
          }
        ]
      }
    ]
  })
}

const handleResize = () => {
  chart?.resize()
}

onMounted(() => {
  initChart()
  window.addEventListener('resize', handleResize)
})

watch(() => props.aqi, () => {
  updateChart()
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chart?.dispose()
})
</script>

<style scoped>
.gauge-chart {
  width: 100%;
  height: 100%;
}
</style>
