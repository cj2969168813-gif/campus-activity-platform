const { get } = require('../../utils/request')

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
    activities: [],
    searchKey: '',
    currentType: '',
    loading: false,
    page: 1,
    size: 10
  },

  onLoad() {
    this.loadActivities()
  },

  onShow() {
    // Refresh on back
  },

  onPullDownRefresh() {
    this.setData({ page: 1, activities: [] })
    this.loadActivities().finally(() => {
      wx.stopPullDownRefresh()
    })
  },

  onReachBottom() {
    // 我的报名不支持分页，不触发加载
    if (this.data.currentType === 'upcoming') {
      return
    }
    this.setData({ page: this.data.page + 1 })
    this.loadActivities(true)
  },

  getTypeName(type) {
    return typeMap[type] || type || '其他'
  },

  async loadActivities(isAppend = false) {
    // 如果不是追加模式，先清空列表
    if (!isAppend) {
      this.setData({ activities: [] })
    }
    this.setData({ loading: true })
    try {
      let res
      if (this.data.currentType === 'upcoming') {
        // 我的报名 - 调用用户报名活动 API（需要登录）
        const userInfo = wx.getStorageSync('userInfo')
        if (!userInfo || !userInfo.userId) {
          wx.showToast({ title: '请先登录', icon: 'none' })
          this.setData({ activities: [], loading: false })
          return
        }
        const token = wx.getStorageSync('token')
        if (!token) {
          wx.showToast({ title: '请先登录', icon: 'none' })
          this.setData({ activities: [], loading: false })
          return
        }
        res = await get(`/registrations/user/${userInfo.userId}/with-activity`)
        const list = res.data || []
        // 按开始时间排序（最近的在前）
        list.sort((a, b) => new Date(a.startTime) - new Date(b.startTime))
        this.setData({ activities: list })
      } else {
        // 其他类型 - 调用普通列表 API
        res = await get('/activities', {
          page: this.data.page,
          size: this.data.size,
          keyword: this.data.searchKey || undefined,
          type: this.data.currentType || undefined,
          status: 1
        })
        const list = res.data?.records || []
        this.setData({
          activities: isAppend ? [...this.data.activities, ...list] : list
        })
      }
    } catch (err) {
      console.error('loadActivities error:', err)
      wx.showToast({ title: '加载失败: ' + (err.message || '请重试'), icon: 'none' })
      this.setData({ activities: [] })
    } finally {
      this.setData({ loading: false })
    }
  },

  onSearch(e) {
    this.setData({ searchKey: e.detail.value, page: 1 })
    clearTimeout(this.searchTimer)
    this.searchTimer = setTimeout(() => {
      this.loadActivities()
    }, 500)
  },

  onTabChange(e) {
    const type = e.currentTarget.dataset.type
    this.setData({ currentType: type, page: 1, activities: [] })
    this.loadActivities()
  },

  goToDetail(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: `/pages/activity-detail/index?id=${id}` })
  }
})
