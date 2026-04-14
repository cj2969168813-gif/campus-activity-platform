import request from '@/utils/request'

export function getActivityList(params: any) {
  return request({
    url: '/activities',
    method: 'get',
    params
  })
}

export function getActivity(id: number) {
  return request({
    url: `/activities/${id}`,
    method: 'get'
  })
}

export function createActivity(data: any) {
  return request({
    url: '/activities',
    method: 'post',
    data
  })
}

export function updateActivity(id: number, data: any) {
  return request({
    url: `/activities/${id}`,
    method: 'put',
    data
  })
}

export function deleteActivity(id: number) {
  return request({
    url: `/activities/${id}`,
    method: 'delete'
  })
}

export function getRecommendedActivities() {
  return request({
    url: '/activities/recommended',
    method: 'get'
  })
}

export function getUpcomingActivities() {
  return request({
    url: '/activities/upcoming',
    method: 'get'
  })
}

export function getDashboardStats() {
  return request({
    url: '/dashboard/stats',
    method: 'get'
  })
}
