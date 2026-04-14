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
    this.setData({ page: this.data.page + 1 })
    this.loadActivities(true)
  },

  getTypeName(type) {
    return typeMap[type] || type || '其他'
  },

  async loadActivities(isAppend = false) {
    this.setData({ loading: true })
    try {
      const res = await get('/activities', {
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
    } catch (err) {
      wx.showToast({ title: '加载失败', icon: 'none' })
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
    this.setData({ currentType: type, page: 1 })
    this.loadActivities()
  },

  goToDetail(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({ url: `/pages/activity-detail/index?id=${id}` })
  }
})
