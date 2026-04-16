const { get, del } = require('../../utils/request')

const statusMap = {
  1: '已报名',
  2: '已签到',
  3: '已取消'
}

Page({
  data: {
    registrations: [],
    currentStatus: '',
    loading: false
  },

  onLoad() {
    this.loadRegistrations()
  },

  onShow() {
    this.loadRegistrations()
  },

  onPullDownRefresh() {
    this.loadRegistrations().finally(() => {
      wx.stopPullDownRefresh()
    })
  },

  getStatusText(status) {
    return statusMap[status] || '未知'
  },

  async loadRegistrations() {
    const userInfo = wx.getStorageSync('userInfo')
    if (!userInfo || !userInfo.userId) {
      wx.showToast({ title: '请先登录', icon: 'none' })
      return
    }

    this.setData({ loading: true })
    try {
      // 使用带活动详情的 API
      const res = await get(`/registrations/user/${userInfo.userId}/with-activity`)
      let list = res.data || []
      // Filter by status if needed
      if (this.data.currentStatus) {
        list = list.filter(item => item.status === parseInt(this.data.currentStatus))
      }
      this.setData({ registrations: list })
    } catch (err) {
      wx.showToast({ title: '加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  },

  onTabChange(e) {
    const status = e.currentTarget.dataset.status
    this.setData({ currentStatus: status })
    this.loadRegistrations()
  },

  goToActivity(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: '/pages/activity-detail/index?id=' + id })
  },

  goToActivities() {
    wx.switchTab({ url: '/pages/index/index' })
  },

  onCancel(e) {
    const id = e.currentTarget.dataset.id
    const activityId = e.currentTarget.dataset.activityid
    const userInfo = wx.getStorageSync('userInfo')

    wx.showModal({
      title: '确认取消',
      content: '确定要取消该活动的报名吗？',
      success: async (res) => {
        if (res.confirm) {
          try {
            await del('/registrations/cancel', { activityId, userId: userInfo.userId })
            wx.showToast({ title: '取消成功', icon: 'success' })
            this.loadRegistrations()
          } catch (err) {
            wx.showToast({ title: err.message || '取消失败', icon: 'none' })
          }
        }
      }
    })
  }
})
