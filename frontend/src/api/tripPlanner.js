import { request } from '../utils/request'

export function getTripPlannerOptions() {
  return request({
    url: '/api/trip-planner/options'
  })
}

export function generateTripPlan(data) {
  return request({
    url: '/api/trip-planner/generate',
    method: 'POST',
    data
  })
}

export function generateOpenTripPlan(data) {
  return request({
    url: '/api/ai-trip-planner/generate-open',
    method: 'POST',
    data
  })
}
