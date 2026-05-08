const { post, get } = require('../../utils/request')
const app = getApp()

Page({
  data: {
    userInfo: null
  },

  onLoad() {
    this.checkLogin()
  },

  onShow() {
    this.checkLogin()
  },

  checkLogin() {
    const userInfo = app.globalData.userInfo
    if (userInfo) {
      this.setData({ userInfo })
      this.refreshUserInfo()
    } else {
      this.setData({ userInfo: null })
    }
  },

  refreshUserInfo() {
    get('/api/user/info').then(res => {
      this.setData({ userInfo: res })
      app.globalData.userInfo = res
      wx.setStorageSync('userInfo', res)
    }).catch(() => {})
  },

  doLogin() {
    wx.login({
      success: (res) => {
        if (!res.code) {
          return
        }

        wx.getUserProfile({
          desc: '用于完善用户资料',
          success: (profileRes) => {
            post('/api/user/wx-login', {
              code: res.code,
              nickname: profileRes.userInfo.nickName,
              avatarUrl: profileRes.userInfo.avatarUrl
            }).then(data => {
              app.setLoginData(data.token, data.user)
              this.setData({ userInfo: data.user })
              wx.showToast({ title: '登录成功', icon: 'success' })
            })
          },
          fail: () => {
            post('/api/user/wx-login', {
              code: res.code,
              nickname: '微信用户',
              avatarUrl: ''
            }).then(data => {
              app.setLoginData(data.token, data.user)
              this.setData({ userInfo: data.user })
              wx.showToast({ title: '登录成功', icon: 'success' })
            })
          }
        })
      }
    })
  },

  testLogin() {
    post('/api/user/test-login').then(data => {
      app.setLoginData(data.token, data.user)
      this.setData({ userInfo: data.user })
      wx.showToast({ title: '测试登录成功', icon: 'success' })
    }).catch(err => {
      wx.showToast({ title: '登录失败', icon: 'none' })
      console.error(err)
    })
  },

  goUpload() {
    wx.navigateTo({ url: '/pages/my-uploads/my-uploads' })
  },

  goValuations() {
    wx.navigateTo({ url: '/pages/my-uploads/my-uploads?filter=valuated' })
  },

  goWallet() {
    wx.showToast({ title: '功能开发中', icon: 'none' })
  }
})
