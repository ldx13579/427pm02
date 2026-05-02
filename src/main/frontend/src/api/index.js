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

export const pollutionAnalysisApi = {
  analyze(stationCode, analysisTime) {
    return api.post('/pollution-analysis/analyze', null, {
      params: {
        stationCode,
        analysisTime
      }
    })
  },
  getTrajectory(stationCode, analysisTime, backwardHours) {
    return api.get('/pollution-analysis/trajectory', {
      params: {
        stationCode,
        analysisTime,
        backwardHours
      }
    })
  },
  generateHeatmap(stationCode, analysisTime, backwardHours) {
    return api.post('/pollution-analysis/heatmap/generate', null, {
      params: {
        stationCode,
        analysisTime,
        backwardHours
      }
    })
  },
  getHeatmapHistory(params) {
    return api.get('/pollution-analysis/heatmap/history', {
      params: {
        regionCode: params.regionCode,
        stationCode: params.stationCode,
        startTime: params.startTime,
        endTime: params.endTime,
        page: params.page || 1,
        size: params.size || 20
      }
    })
  },
  getHeatmapById(id) {
    return api.get(`/pollution-analysis/heatmap/${id}`)
  },
  generateReport(stationCode, analysisTime, format) {
    return api.post('/pollution-analysis/report/generate', null, {
      params: {
        stationCode,
        analysisTime,
        format
      }
    })
  },
  getReportHistory(params) {
    return api.get('/pollution-analysis/report/history', {
      params: {
        regionCode: params.regionCode,
        stationCode: params.stationCode,
        startDate: params.startDate,
        endDate: params.endDate,
        page: params.page || 1,
        size: params.size || 20
      }
    })
  },
  getReportById(id) {
    return api.get(`/pollution-analysis/report/${id}`)
  },
  exportReportAsHtml(id) {
    return `/api/pollution-analysis/report/${id}/html`
  },
  exportReportAsText(id) {
    return `/api/pollution-analysis/report/${id}/text`
  },
  getHistory(params) {
    return api.get('/pollution-analysis/history', {
      params: {
        regionCode: params.regionCode,
        stationCode: params.stationCode,
        startTime: params.startTime,
        endTime: params.endTime,
        page: params.page || 1,
        size: params.size || 20
      }
    })
  },
  getById(id) {
    return api.get(`/pollution-analysis/${id}`)
  },
  getLawEnforcementCases(regionCode, startTime, endTime) {
    return api.get('/pollution-analysis/law-enforcement-cases', {
      params: {
        regionCode,
        startTime,
        endTime
      }
    })
  },
  updateVerification(id, status, notes, verifiedBy) {
    return api.post(`/pollution-analysis/${id}/verify`, null, {
      params: {
        status,
        notes,
        verifiedBy
      }
    })
  }
}

export const healthInterventionApi = {
  analyzeCorrelation(regionCode, startDate, endDate) {
    return api.get('/health-intervention/correlation', {
      params: {
        regionCode,
        startDate,
        endDate
      }
    })
  },
  generate(regionCode) {
    return api.post('/health-intervention/generate', null, {
      params: { regionCode }
    })
  },
  triggerWarningCheck() {
    return api.post('/health-intervention/notifications/check')
  },
  sendNotification(id) {
    return api.post(`/health-intervention/notifications/${id}/send`)
  },
  getNotificationHistory(params) {
    return api.get('/health-intervention/notifications/history', {
      params: {
        userId: params.userId,
        regionCode: params.regionCode,
        type: params.type,
        status: params.status,
        startDate: params.startDate,
        endDate: params.endDate,
        page: params.page || 1,
        size: params.size || 20
      }
    })
  },
  getNotificationById(id) {
    return api.get(`/health-intervention/notifications/${id}`)
  },
  getUnreadNotifications(userId) {
    return api.get(`/health-intervention/notifications/unread/${userId}`)
  },
  markNotificationAsRead(id) {
    return api.post(`/health-intervention/notifications/${id}/mark-read`)
  },
  getHistory(params) {
    return api.get('/health-intervention/history', {
      params: {
        regionCode: params.regionCode,
        startDate: params.startDate,
        endDate: params.endDate,
        page: params.page || 1,
        size: params.size || 20
      }
    })
  },
  getLatest(regionCode) {
    return api.get('/health-intervention/latest', {
      params: { regionCode }
    })
  },
  markAsNotified(id) {
    return api.post(`/health-intervention/${id}/mark-notified`)
  }
}

export const personalizedTravelApi = {
  saveProfile(profile) {
    return api.post('/personalized-travel/profile', profile)
  },
  getProfile(userId) {
    return api.get(`/personalized-travel/profile/${userId}`)
  },
  deleteProfile(userId) {
    return api.delete(`/personalized-travel/profile/${userId}`)
  },
  generateAdvice(userId) {
    return api.post('/personalized-travel/generate-advice', null, {
      params: { userId }
    })
  },
  generateAdviceWithRoute(userId, routeId) {
    return api.post('/personalized-travel/generate-advice-with-route', null, {
      params: {
        userId,
        routeId
      }
    })
  },
  createCommuteRoute(route) {
    return api.post('/personalized-travel/commute-route', route)
  },
  updateCommuteRoute(id, route) {
    return api.put(`/personalized-travel/commute-route/${id}`, route)
  },
  deleteCommuteRoute(id) {
    return api.delete(`/personalized-travel/commute-route/${id}`)
  },
  getCommuteRoutesByUser(userId) {
    return api.get(`/personalized-travel/commute-route/user/${userId}`)
  },
  getPreferredRoute(userId) {
    return api.get(`/personalized-travel/commute-route/preferred/${userId}`)
  },
  getCommuteRouteById(id) {
    return api.get(`/personalized-travel/commute-route/${id}`)
  },
  getNearbyPharmacies(routeId) {
    return api.get(`/personalized-travel/commute-route/${routeId}/pharmacies`)
  },
  refreshRoutePharmacies(routeId) {
    return api.post(`/personalized-travel/commute-route/${routeId}/refresh-pharmacies`)
  },
  getLatestAdvice(userId) {
    return api.get('/personalized-travel/advice/latest', {
      params: { userId }
    })
  },
  getAdviceHistory(params) {
    return api.get('/personalized-travel/advice/history', {
      params: {
        userId: params.userId,
        startDate: params.startDate,
        endDate: params.endDate,
        page: params.page || 1,
        size: params.size || 20
      }
    })
  },
  getQuickAdvice(userId) {
    return api.get('/personalized-travel/quick-advice', {
      params: { userId }
    })
  }
}

export default api
