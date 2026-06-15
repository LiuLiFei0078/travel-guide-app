const LAST_TRIP_PLAN_KEY = 'travel_last_trip_plan'

export function saveLastTripPlan(plan) {
  uni.setStorageSync(LAST_TRIP_PLAN_KEY, plan)
}

export function getLastTripPlan() {
  return uni.getStorageSync(LAST_TRIP_PLAN_KEY)
}

export function clearLastTripPlan() {
  uni.removeStorageSync(LAST_TRIP_PLAN_KEY)
}
