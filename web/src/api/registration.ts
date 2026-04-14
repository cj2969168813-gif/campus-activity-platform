import request from '@/utils/request'

export function getRegistrationList(params: any) {
  return request({
    url: '/registrations',
    method: 'get',
    params
  })
}

export function register(data: any) {
  return request({
    url: '/registrations',
    method: 'post',
    data
  })
}

export function cancelRegistration(activityId: number, userId: number) {
  return request({
    url: '/registrations/cancel',
    method: 'delete',
    params: { activityId, userId }
  })
}

export function checkin(data: any) {
  return request({
    url: '/registrations/checkin',
    method: 'post',
    params: data
  })
}

export function getUserRegistrations(userId: number) {
  return request({
    url: `/registrations/user/${userId}`,
    method: 'get'
  })
}
