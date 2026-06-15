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
