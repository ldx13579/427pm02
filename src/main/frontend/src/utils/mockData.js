import { MOCK_STATIONS, POLLUTANT_TYPES, getAqiLevel } from './constants'
import dayjs from 'dayjs'

function randomInRange(min, max) {
  return Math.random() * (max - min) + min
}

function generateRandomConcentrations(baseAqi = 60) {
  const concentrations = {}
  
  if (baseAqi <= 50) {
    concentrations.PM2_5 = randomInRange(0, 35)
    concentrations.PM10 = randomInRange(0, 50)
    concentrations.SO2 = randomInRange(0, 50)
    concentrations.NO2 = randomInRange(0, 40)
    concentrations.CO = randomInRange(0, 4)
    concentrations.O3 = randomInRange(0, 160)
  } else if (baseAqi <= 100) {
    concentrations.PM2_5 = randomInRange(35, 75)
    concentrations.PM10 = randomInRange(50, 150)
    concentrations.SO2 = randomInRange(50, 150)
    concentrations.NO2 = randomInRange(40, 80)
    concentrations.CO = randomInRange(4, 8)
    concentrations.O3 = randomInRange(160, 200)
  } else if (baseAqi <= 150) {
    concentrations.PM2_5 = randomInRange(75, 115)
    concentrations.PM10 = randomInRange(150, 250)
    concentrations.SO2 = randomInRange(150, 475)
    concentrations.NO2 = randomInRange(80, 180)
    concentrations.CO = randomInRange(8, 10)
    concentrations.O3 = randomInRange(200, 300)
  } else {
    concentrations.PM2_5 = randomInRange(115, 200)
    concentrations.PM10 = randomInRange(250, 400)
    concentrations.SO2 = randomInRange(475, 800)
    concentrations.NO2 = randomInRange(180, 280)
    concentrations.CO = randomInRange(10, 15)
    concentrations.O3 = randomInRange(300, 400)
  }
  
  return concentrations
}

function calculateIAQI(type, concentration) {
  const limits = {
    PM2_5: [
      { iaqiLow: 0, iaqiHigh: 50, bpLow: 0, bpHigh: 35 },
      { iaqiLow: 51, iaqiHigh: 100, bpLow: 35, bpHigh: 75 },
      { iaqiLow: 101, iaqiHigh: 150, bpLow: 75, bpHigh: 115 },
      { iaqiLow: 151, iaqiHigh: 200, bpLow: 115, bpHigh: 150 },
      { iaqiLow: 201, iaqiHigh: 300, bpLow: 150, bpHigh: 250 },
      { iaqiLow: 301, iaqiHigh: 500, bpLow: 250, bpHigh: 500 }
    ],
    PM10: [
      { iaqiLow: 0, iaqiHigh: 50, bpLow: 0, bpHigh: 50 },
      { iaqiLow: 51, iaqiHigh: 100, bpLow: 50, bpHigh: 150 },
      { iaqiLow: 101, iaqiHigh: 150, bpLow: 150, bpHigh: 250 },
      { iaqiLow: 151, iaqiHigh: 200, bpLow: 250, bpHigh: 350 },
      { iaqiLow: 201, iaqiHigh: 300, bpLow: 350, bpHigh: 420 },
      { iaqiLow: 301, iaqiHigh: 500, bpLow: 420, bpHigh: 500 }
    ],
    SO2: [
      { iaqiLow: 0, iaqiHigh: 50, bpLow: 0, bpHigh: 50 },
      { iaqiLow: 51, iaqiHigh: 100, bpLow: 50, bpHigh: 150 },
      { iaqiLow: 101, iaqiHigh: 150, bpLow: 150, bpHigh: 475 },
      { iaqiLow: 151, iaqiHigh: 200, bpLow: 475, bpHigh: 800 },
      { iaqiLow: 201, iaqiHigh: 300, bpLow: 800, bpHigh: 1600 },
      { iaqiLow: 301, iaqiHigh: 500, bpLow: 1600, bpHigh: 2100 }
    ],
    NO2: [
      { iaqiLow: 0, iaqiHigh: 50, bpLow: 0, bpHigh: 40 },
      { iaqiLow: 51, iaqiHigh: 100, bpLow: 40, bpHigh: 80 },
      { iaqiLow: 101, iaqiHigh: 150, bpLow: 80, bpHigh: 180 },
      { iaqiLow: 151, iaqiHigh: 200, bpLow: 180, bpHigh: 280 },
      { iaqiLow: 201, iaqiHigh: 300, bpLow: 280, bpHigh: 565 },
      { iaqiLow: 301, iaqiHigh: 500, bpLow: 565, bpHigh: 750 }
    ],
    CO: [
      { iaqiLow: 0, iaqiHigh: 50, bpLow: 0, bpHigh: 4 },
      { iaqiLow: 51, iaqiHigh: 100, bpLow: 4, bpHigh: 8 },
      { iaqiLow: 101, iaqiHigh: 150, bpLow: 8, bpHigh: 10 },
      { iaqiLow: 151, iaqiHigh: 200, bpLow: 10, bpHigh: 15 },
      { iaqiLow: 201, iaqiHigh: 300, bpLow: 15, bpHigh: 30 },
      { iaqiLow: 301, iaqiHigh: 500, bpLow: 30, bpHigh: 40 }
    ],
    O3: [
      { iaqiLow: 0, iaqiHigh: 50, bpLow: 0, bpHigh: 160 },
      { iaqiLow: 51, iaqiHigh: 100, bpLow: 160, bpHigh: 200 },
      { iaqiLow: 101, iaqiHigh: 150, bpLow: 200, bpHigh: 300 },
      { iaqiLow: 151, iaqiHigh: 200, bpLow: 300, bpHigh: 400 },
      { iaqiLow: 201, iaqiHigh: 300, bpLow: 400, bpHigh: 800 },
      { iaqiLow: 301, iaqiHigh: 500, bpLow: 800, bpHigh: 1000 }
    ]
  }
  
  const typeLimits = limits[type] || limits.PM2_5
  
  for (const limit of typeLimits) {
    if (concentration <= limit.bpHigh) {
      const iaqi = ((limit.iaqiHigh - limit.iaqiLow) / (limit.bpHigh - limit.bpLow)) * 
                   (concentration - limit.bpLow) + limit.iaqiLow
      return Math.round(iaqi)
    }
  }
  
  return typeLimits[typeLimits.length - 1].iaqiHigh
}

export function generateMockAqiResult(baseAqi = 60) {
  const concentrations = generateRandomConcentrations(baseAqi)
  
  const iaqiMap = {}
  let maxIaqi = 0
  let primaryPollutant = null
  
  for (const [type, conc] of Object.entries(concentrations)) {
    const iaqi = calculateIAQI(type, conc)
    iaqiMap[type] = iaqi
    if (iaqi > maxIaqi) {
      maxIaqi = iaqi
      primaryPollutant = type
    }
  }
  
  const aqiLevel = getAqiLevel(maxIaqi)
  
  return {
    aqi: maxIaqi,
    airQualityLevel: {
      levelName: aqiLevel.level
    },
    primaryPollutant: maxIaqi > 50 ? primaryPollutant : null,
    iaqiMap,
    concentrationMap: concentrations,
    healthAdvice: aqiLevel.advice,
    levelColor: aqiLevel.color
  }
}

export function generateMockHistoryData(stationCode, days = 7) {
  const data = []
  const now = dayjs()
  const station = MOCK_STATIONS.find(s => s.code === stationCode) || MOCK_STATIONS[0]
  
  for (let i = 0; i < days * 24; i++) {
    const time = now.subtract(days * 24 - 1 - i, 'hour')
    const baseAqi = 40 + Math.sin(i / 12) * 30 + Math.random() * 20
    const concentrations = generateRandomConcentrations(baseAqi)
    
    const iaqiMap = {}
    let maxIaqi = 0
    let primaryPollutant = null
    
    for (const [type, conc] of Object.entries(concentrations)) {
      const iaqi = calculateIAQI(type, conc)
      iaqiMap[type] = iaqi
      if (iaqi > maxIaqi) {
        maxIaqi = iaqi
        primaryPollutant = type
      }
    }
    
    data.push({
      id: i + 1,
      stationCode: station.code,
      stationName: station.name,
      cityCode: station.cityCode,
      cityName: station.cityName,
      recordTime: time.format('YYYY-MM-DD HH:mm:ss'),
      pm2_5: concentrations.PM2_5.toFixed(2),
      pm10: concentrations.PM10.toFixed(2),
      so2: concentrations.SO2.toFixed(2),
      no2: concentrations.NO2.toFixed(2),
      co: concentrations.CO.toFixed(2),
      o3: concentrations.O3.toFixed(2),
      aqi: maxIaqi,
      primaryPollutant: maxIaqi > 50 ? primaryPollutant : null
    })
  }
  
  return data
}

export function generateAllStationsLatestData() {
  return MOCK_STATIONS.map(station => {
    const baseAqi = 30 + Math.random() * 120
    const result = generateMockAqiResult(baseAqi)
    
    return {
      ...station,
      ...result,
      recordTime: dayjs().format('YYYY-MM-DD HH:mm:ss')
    }
  })
}
