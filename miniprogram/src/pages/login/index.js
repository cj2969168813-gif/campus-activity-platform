Page({
  data: {
    username: '',
    password: ''
  },

  onUsernameInput: function(e) {
    this.setData({ username: e.detail.value })
  },

  onPasswordInput: function(e) {
    this.setData({ password: e.detail.value })
  },

  onLogin: function() {
    var username = this.data.username
    var password = this.data.password

    if (!username || !password) {
      wx.showToast({ title: '请输入用户名和密码', icon: 'none' })
      return
    }

    wx.request({
      url: 'http://10.8.104.60:8080/api/auth/login',
      method: 'POST',
      data: {
        username: username,
        password: password
      },
      header: {
        'content-type': 'application/json'
      },
      success: function(rs) {
        if (rs.statusCode === 200 && rs.data.code === 200) {
          wx.setStorageSync('token', rs.data.data.token)
          wx.setStorageSync('userInfo', rs.data.data.userInfo)
          wx.showToast({ title: '登录成功', icon: 'success' })
          setTimeout(function() {
            wx.switchTab({ url: '/pages/index/index' })
          }, 1500)
        } else {
          wx.showToast({ title: rs.data.message || '登录失败', icon: 'none' })
        }
      },
      fail: function(err) {
        wx.showToast({ title: '网络请求失败', icon: 'none' })
      }
    })
  },

  goToRegister: function() {
    wx.navigateTo({ url: '/pages/register/index' })
  }
})
