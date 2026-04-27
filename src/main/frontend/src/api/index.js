import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json'
  }
})

api.interceptors.response.use(
  (response) => {
    const data = response.data
    if (data.code === 200) {
      return data.data
    }
    return Promise.reject(new Error(data.message || '请求失败'))
  },
  (error) => {
    return Promise.reject(error)
  }
)

export const aqiApi = {
  calculate(params) {
    return api.post('/aqi/calculate', params)
  },
  getLatestByStation(stationCode) {
    return api.get(`/aqi/station/${stationCode}`)
  },
  getHistory(params) {
    return api.get('/aqi/history', {
      params: {
        stationCode: params.stationCode,
        cityCode: params.cityCode,
        regionCode: params.regionCode,
        startTime: params.startTime,
        endTime: params.endTime,
        page: params.page || 1,
        size: params.size || 20
      }
    })
  }
}

export const stationApi = {
  getAll() {
    return api.get('/stations')
  },
  getActive() {
    return api.get('/stations/active')
  },
  getByCode(code) {
    return api.get(`/stations/${code}`)
  },
  getByCity(cityCode) {
    return api.get(`/stations/city/${cityCode}`)
  },
  getByRegion(regionCode) {
    return api.get(`/stations/region/${regionCode}`)
  },
  create(station) {
    return api.post('/stations', station)
  },
  update(code, station) {
    return api.put(`/stations/${code}`, station)
  },
  delete(code) {
    return api.delete(`/stations/${code}`)
  }
}

export default api
