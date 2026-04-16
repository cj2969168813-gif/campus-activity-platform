var baseUrl = 'http://10.8.104.60:8080/api'

function buildQueryString(data) {
  if (!data) return ''
  var parts = []
  for (var key in data) {
    var value = data[key]
    if (value !== undefined && value !== null && value !== '') {
      parts.push(encodeURIComponent(key) + '=' + encodeURIComponent(value))
    }
  }
  return parts.length > 0 ? '?' + parts.join('&') : ''
}

function request(options) {
  return new Promise(function(resolve, reject) {
    var token = wx.getStorageSync('token')
    var header = {
      'content-type': 'application/json'
    }
    if (token) {
      header['Authorization'] = 'Bearer ' + token
    }

    var url = baseUrl + options.url
    var requestData = options.data

    // 对于 GET/DELETE 请求，将数据作为查询参数
    if ((options.method === 'GET' || options.method === 'DELETE') && requestData) {
      url = url + buildQueryString(requestData)
      requestData = undefined
    }

    wx.request({
      url: url,
      method: options.method || 'GET',
      data: requestData,
      header: header,
      success: function(res) {
        if (res.statusCode === 200) {
          var data = res.data
          if (data.code === 200) {
            resolve(data)
          } else {
            if (data.code === 401) {
              wx.removeStorageSync('token')
              wx.removeStorageSync('userInfo')
              wx.reLaunch({ url: '/pages/login/index' })
            }
            reject(new Error(data.message))
          }
        } else {
          reject(new Error('HTTP ' + res.statusCode))
        }
      },
      fail: function(err) {
        reject(err)
      }
    })
  })
}

function get(url, data) {
  return request({ url: url, method: 'GET', data: data })
}

function post(url, data) {
  return request({ url: url, method: 'POST', data: data })
}

function put(url, data) {
  return request({ url: url, method: 'PUT', data: data })
}

function del(url, data) {
  return request({ url: url, method: 'DELETE', data: data })
}

module.exports = {
  get: get,
  post: post,
  put: put,
  del: del
}
