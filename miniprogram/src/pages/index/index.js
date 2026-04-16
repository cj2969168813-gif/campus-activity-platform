const { get } = require('../../utils/request')

Page({
  data: {
    userInfo: null,
    isLoggedIn: false,
    userAvatar: '',
    stats: {
      upcomingCount: 0,
      myRegCount: 0
    },
    recommendedActivities: []
  },

  onLoad() {
    // Initialize
  },

  onShow() {
    this.checkLoginStatus()
    this.loadStats()
    this.loadRecommended()
  },

  checkLoginStatus() {
    const userInfo = wx.getStorageSync('userInfo')
    const isLoggedIn = !!(userInfo && userInfo.userId)
    let userAvatar = '?'
    if (isLoggedIn && userInfo) {
      const name = userInfo.nickname || userInfo.username || '游'
      userAvatar = name.charAt(0)
    }
    this.setData({ userInfo, isLoggedIn, userAvatar })
  },

  async loadStats() {
    const userInfo = wx.getStorageSync('userInfo')
    if (!userInfo || !userInfo.userId) return

    try {
      const res = await get('/registrations/user/' + userInfo.userId)
      const list = res.data || []
      const activeCount = list.filter(item => item.status !== 3).length
      this.setData({
        'stats.myRegCount': activeCount
      })
    } catch (err) {
      console.error('load stats failed', err)
    }
  },

  async loadRecommended() {
    try {
      const res = await get('/activities/recommended')
      const list = (res.data || []).slice(0, 3)
      this.setData({
        recommendedActivities: list
      })
    } catch (err) {
      console.error('load recommended failed', err)
    }
  },

  goToActivities() {
    wx.switchTab({ url: '/pages/activity/index' })
  },

  goToMyRegistrations() {
    if (!this.data.isLoggedIn) {
      wx.navigateTo({ url: '/pages/login/index' })
      return
    }
    wx.navigateTo({ url: '/pages/my-registrations/index' })
  },

  goToUserInfo() {
    if (!this.data.isLoggedIn) {
      wx.navigateTo({ url: '/pages/login/index' })
      return
    }
    // userinfo 是 tabBar 页面，必须用 switchTab
    wx.switchTab({ url: '/pages/userinfo/index' })
  },

  goToPublish() {
    if (!this.data.isLoggedIn) {
      wx.navigateTo({ url: '/pages/login/index' })
      return
    }
    wx.switchTab({ url: '/pages/publish/index' })
  },

  goToActivityDetail(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: `/pages/activity-detail/index?id=${id}` })
  },

  onLogout() {
    wx.showModal({
      title: '确认退出',
      content: '确定要退出登录吗？',
      success: (res) => {
        if (res.confirm) {
          wx.removeStorageSync('token')
          wx.removeStorageSync('userInfo')
          this.setData({
            isLoggedIn: false,
            userInfo: null,
            stats: { upcomingCount: 0, myRegCount: 0 }
          })
          wx.showToast({ title: '已退出登录', icon: 'success' })
        }
      }
    })
  }
})
