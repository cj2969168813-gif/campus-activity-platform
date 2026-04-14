Page({
  data: {
    username: '',
    nickname: '',
    password: '',
    confirmPassword: ''
  },

  onUsernameInput: function(e) {
    this.setData({ username: e.detail.value })
  },

  onNicknameInput: function(e) {
    this.setData({ nickname: e.detail.value })
  },

  onPasswordInput: function(e) {
    this.setData({ password: e.detail.value })
  },

  onConfirmPasswordInput: function(e) {
    this.setData({ confirmPassword: e.detail.value })
  },

  onRegister: function() {
    var username = this.data.username
    var nickname = this.data.nickname
    var password = this.data.password
    var confirmPassword = this.data.confirmPassword

    if (!username) {
      wx.showToast({ title: '请输入用户名', icon: 'none' })
      return
    }
    if (!nickname) {
      wx.showToast({ title: '请输入昵称', icon: 'none' })
      return
    }
    if (!password) {
      wx.showToast({ title: '请输入密码', icon: 'none' })
      return
    }
    if (password !== confirmPassword) {
      wx.showToast({ title: '两次密码输入不一致', icon: 'none' })
      return
    }
    if (password.length < 6) {
      wx.showToast({ title: '密码长度不能少于6位', icon: 'none' })
      return
    }

    var that = this
    wx.request({
      url: 'http://10.8.104.60:8080/api/auth/register',
      method: 'POST',
      data: {
        username: username,
        nickname: nickname,
        password: password
      },
      header: {
        'content-type': 'application/json'
      },
      success: function(rs) {
        if (rs.statusCode === 200 && rs.data.code === 200) {
          wx.showToast({ title: '注册成功', icon: 'success' })
          setTimeout(function() {
            wx.redirectTo({ url: '/pages/login/index' })
          }, 1500)
        } else {
          wx.showToast({ title: rs.data.message || '注册失败', icon: 'none' })
        }
      },
      fail: function(err) {
        wx.showToast({ title: '网络请求失败', icon: 'none' })
      }
    })
  },

  goToLogin: function() {
    wx.redirectTo({ url: '/pages/login/index' })
  }
})
