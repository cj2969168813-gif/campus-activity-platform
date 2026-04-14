const { get, post } = require('../../utils/request')

const typeMap = {
  academic: '学术讲座',
  art: '文艺活动',
  sports: '体育运动',
  volunteer: '志愿服务',
  tech: '科技创新',
  career: '职业发展',
  practice: '社会实践',
  other: '其他'
}

Page({
  data: {
    activity: null,
    registrationStatus: 0, // 0未报名 1已报名 2已签到 3已取消
    loading: false
  },

  onLoad(options) {
    if (options.id) {
      this.loadActivity(options.id)
      this.checkRegistration(options.id)
    }
  },

  getTypeName(type) {
    return typeMap[type] || type || '其他'
  },

  async checkRegistration(activityId) {
    const userInfo = wx.getStorageSync('userInfo')
    if (!userInfo || !userInfo.userId) return

    try {
      const res = await get('/registrations/user/' + userInfo.userId)
      const list = res.data || []
      const found = list.find(item => item.activityId === parseInt(activityId))
      if (found) {
        this.setData({ registrationStatus: found.status })
      }
    } catch (err) {
      console.error('check registration failed', err)
    }
  },

  async loadActivity(id) {
    this.setData({ loading: true })
    try {
      const res = await get('/activities/' + id)
      this.setData({ activity: res.data })
    } catch (err) {
      wx.showToast({ title: '加载失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  },

  async onRegister() {
    const activity = this.data.activity
    const userInfo = wx.getStorageSync('userInfo')

    if (!userInfo || !userInfo.userId) {
      wx.showModal({
        title: '提示',
        content: '请先登录后再报名',
        confirmText: '去登录',
        success: (res) => {
          if (res.confirm) {
            wx.navigateTo({ url: '/pages/login/index' })
          }
        }
      })
      return
    }

    wx.showModal({
      title: '确认报名',
      content: `确定要报名参加「${activity.title}」吗？`,
      success: async (res) => {
        if (res.confirm) {
          try {
            await post('/registrations', {
              activityId: activity.id,
              remarks: ''
            })
            wx.showToast({ title: '报名成功', icon: 'success' })
            this.loadActivity(activity.id)
            this.checkRegistration(activity.id)
          } catch (err) {
            wx.showToast({ title: err.message || '报名失败', icon: 'none' })
          }
        }
      }
    })
  },

  onCheckin() {
    wx.scanCode({
      success: (res) => {
        const qrContent = res.result
        const parts = qrContent.split(':')
        if (parts[0] !== 'CHECKIN') {
          wx.showToast({ title: '无效的签到码', icon: 'none' })
          return
        }
        const activityId = parseInt(parts[1])
        const timestamp = parseInt(parts[2])
        const signature = parts[3]

        if (activityId !== this.data.activity.id) {
          wx.showToast({ title: '签到码与活动不匹配', icon: 'none' })
          return
        }

        this.doScanCheckin(activityId, timestamp, signature)
      },
      fail: () => {
        wx.showToast({ title: '扫码失败', icon: 'none' })
      }
    })
  },

  async doScanCheckin(activityId, timestamp, signature) {
    try {
      await post('/registrations/scan-checkin', {
        activityId,
        timestamp,
        signature
      })
      wx.showToast({ title: '签到成功', icon: 'success' })
      this.checkRegistration(activityId)
    } catch (err) {
      wx.showToast({ title: err.message || '签到失败', icon: 'none' })
    }
  }
})
