const { post } = require('../../utils/request')

const typeOptions = [
  { value: 'academic', label: '学术讲座' },
  { value: 'art', label: '文艺活动' },
  { value: 'sports', label: '体育运动' },
  { value: 'volunteer', label: '志愿服务' },
  { value: 'tech', label: '科技创新' },
  { value: 'career', label: '职业发展' },
  { value: 'practice', label: '社会实践' },
  { value: 'other', label: '其他' }
]

Page({
  data: {
    typeOptions: typeOptions,
    typeIndex: 0,
    formData: {
      title: '',
      summary: '',
      content: '',
      location: '',
      maxParticipants: '',
      tags: ''
    },
    startDate: '',
    endDate: '',
    regStartDate: '',
    regEndDate: '',
    showTypePicker: false,
    loading: false
  },

  onLoad() {
    // Set default dates
    const now = new Date()
    const formatDate = (d) => {
      return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
    }
    const nextWeek = new Date(now.getTime() + 7 * 24 * 60 * 60 * 1000)
    const twoWeeks = new Date(now.getTime() + 14 * 24 * 60 * 60 * 1000)

    this.setData({
      startDate: formatDate(nextWeek),
      endDate: formatDate(nextWeek),
      regStartDate: formatDate(now),
      regEndDate: formatDate(twoWeeks)
    })
  },

  onTitleInput(e) {
    this.setData({
      'formData.title': e.detail.value
    })
  },

  onSummaryInput(e) {
    this.setData({
      'formData.summary': e.detail.value
    })
  },

  onContentInput(e) {
    this.setData({
      'formData.content': e.detail.value
    })
  },

  onLocationInput(e) {
    this.setData({
      'formData.location': e.detail.value
    })
  },

  onMaxParticipantsInput(e) {
    this.setData({
      'formData.maxParticipants': e.detail.value
    })
  },

  onTagsInput(e) {
    this.setData({
      'formData.tags': e.detail.value
    })
  },

  onTypeChange(e) {
    this.setData({
      typeIndex: e.detail.value
    })
  },

  onStartDateChange(e) {
    this.setData({ startDate: e.detail.value })
  },

  onEndDateChange(e) {
    this.setData({ endDate: e.detail.value })
  },

  onRegStartDateChange(e) {
    this.setData({ regStartDate: e.detail.value })
  },

  onRegEndDateChange(e) {
    this.setData({ regEndDate: e.detail.value })
  },

  async onPublish() {
    const { formData, typeIndex, startDate, endDate, regStartDate, regEndDate } = this.data

    // Validation
    if (!formData.title.trim()) {
      wx.showToast({ title: '请填写活动标题', icon: 'none' })
      return
    }
    if (!formData.summary.trim()) {
      wx.showToast({ title: '请填写活动简介', icon: 'none' })
      return
    }
    if (!formData.location.trim()) {
      wx.showToast({ title: '请填写活动地点', icon: 'none' })
      return
    }

    const userInfo = wx.getStorageSync('userInfo')
    if (!userInfo || !userInfo.userId) {
      wx.showToast({ title: '请先登录', icon: 'none' })
      wx.navigateTo({ url: '/pages/login/index' })
      return
    }

    this.setData({ loading: true })

    try {
      const activityData = {
        title: formData.title.trim(),
        summary: formData.summary.trim(),
        content: formData.content.trim() || formData.summary.trim(),
        location: formData.location.trim(),
        activityType: typeOptions[typeIndex].value,
        maxParticipants: formData.maxParticipants ? parseInt(formData.maxParticipants) : 0,
        organizerId: userInfo.userId,
        startTime: startDate + 'T08:00:00',
        endTime: endDate + 'T18:00:00',
        registrationStart: regStartDate + 'T00:00:00',
        registrationEnd: regEndDate + 'T23:59:59',
        tags: formData.tags.trim(),
        status: 1
      }

      await post('/activities', activityData)

      wx.showToast({ title: '发布成功', icon: 'success' })

      // Clear form
      this.setData({
        formData: {
          title: '',
          summary: '',
          content: '',
          location: '',
          maxParticipants: '',
          tags: ''
        },
        typeIndex: 0
      })

      // Navigate to activity list after 1.5s
      setTimeout(() => {
        wx.switchTab({ url: '/pages/activity/index' })
      }, 1500)

    } catch (err) {
      wx.showToast({ title: err.message || '发布失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  }
})
