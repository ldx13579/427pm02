export const AIR_QUALITY_LEVELS = [
  {
    level: '优',
    minAqi: 0,
    maxAqi: 50,
    color: '#00E400',
    advice: '空气质量令人满意，基本无空气污染，各类人群可正常活动'
  },
  {
    level: '良',
    minAqi: 51,
    maxAqi: 100,
    color: '#FFFF00',
    advice: '空气质量可接受，但某些污染物可能对极少数异常敏感人群健康有较弱影响'
  },
  {
    level: '轻度污染',
    minAqi: 101,
    maxAqi: 150,
    color: '#FF7E00',
    advice: '易感人群症状有轻度加剧，健康人群出现刺激症状'
  },
  {
    level: '中度污染',
    minAqi: 151,
    maxAqi: 200,
    color: '#FF0000',
    advice: '进一步加剧易感人群症状，可能对健康人群心脏、呼吸系统有影响'
  },
  {
    level: '重度污染',
    minAqi: 201,
    maxAqi: 300,
    color: '#99004C',
    advice: '心脏病和肺病患者症状显著加剧，运动耐受力降低，健康人群普遍出现症状'
  },
  {
    level: '严重污染',
    minAqi: 301,
    maxAqi: 500,
    color: '#7E0023',
    advice: '健康人群运动耐受力降低，有明显强烈症状，提前出现某些疾病'
  }
]

export const POLLUTANT_TYPES = [
  { code: 'PM2_5', name: 'PM2.5', unit: 'μg/m³' },
  { code: 'PM10', name: 'PM10', unit: 'μg/m³' },
  { code: 'SO2', name: 'SO2', unit: 'μg/m³' },
  { code: 'NO2', name: 'NO2', unit: 'μg/m³' },
  { code: 'CO', name: 'CO', unit: 'mg/m³' },
  { code: 'O3', name: 'O3', unit: 'μg/m³' }
]

export function getAqiLevel(aqi) {
  for (const level of AIR_QUALITY_LEVELS) {
    if (aqi >= level.minAqi && aqi <= level.maxAqi) {
      return level
    }
  }
  return AIR_QUALITY_LEVELS[AIR_QUALITY_LEVELS.length - 1]
}

export function getAqiColor(aqi) {
  return getAqiLevel(aqi).color
}

export const MOCK_CITIES = [
  { code: 'BJ', name: '北京市', regionCode: 'CN' },
  { code: 'SH', name: '上海市', regionCode: 'CN' },
  { code: 'GZ', name: '广州市', regionCode: 'CN' },
  { code: 'SZ', name: '深圳市', regionCode: 'CN' },
  { code: 'CD', name: '成都市', regionCode: 'CN' },
  { code: 'WH', name: '武汉市', regionCode: 'CN' },
  { code: 'NJ', name: '南京市', regionCode: 'CN' },
  { code: 'HZ', name: '杭州市', regionCode: 'CN' }
]

export const MOCK_STATIONS = [
  { code: 'BJ-001', name: '东四', cityCode: 'BJ', cityName: '北京市', latitude: 39.9339, longitude: 116.4341 },
  { code: 'BJ-002', name: '天坛', cityCode: 'BJ', cityName: '北京市', latitude: 39.8862, longitude: 116.4174 },
  { code: 'BJ-003', name: '农展馆', cityCode: 'BJ', cityName: '北京市', latitude: 39.9421, longitude: 116.4735 },
  { code: 'SH-001', name: '黄浦', cityCode: 'SH', cityName: '上海市', latitude: 31.2304, longitude: 121.4737 },
  { code: 'SH-002', name: '徐汇', cityCode: 'SH', cityName: '上海市', latitude: 31.1941, longitude: 121.4365 },
  { code: 'GZ-001', name: '天河', cityCode: 'GZ', cityName: '广州市', latitude: 23.1291, longitude: 113.2644 },
  { code: 'GZ-002', name: '越秀', cityCode: 'GZ', cityName: '广州市', latitude: 23.1318, longitude: 113.2668 },
  { code: 'SZ-001', name: '福田', cityCode: 'SZ', cityName: '深圳市', latitude: 22.5332, longitude: 114.0579 },
  { code: 'SZ-002', name: '南山', cityCode: 'SZ', cityName: '深圳市', latitude: 22.5346, longitude: 113.9294 },
  { code: 'CD-001', name: '武侯', cityCode: 'CD', cityName: '成都市', latitude: 30.6447, longitude: 104.0428 },
  { code: 'WH-001', name: '江汉', cityCode: 'WH', cityName: '武汉市', latitude: 30.5954, longitude: 114.2885 },
  { code: 'NJ-001', name: '鼓楼', cityCode: 'NJ', cityName: '南京市', latitude: 32.0617, longitude: 118.7778 },
  { code: 'HZ-001', name: '拱墅', cityCode: 'HZ', cityName: '杭州市', latitude: 30.3016, longitude: 120.1489 }
]
