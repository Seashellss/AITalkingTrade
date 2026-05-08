const { post } = require('../../utils/request')

Page({
  data: {
    title: '',
    platforms: ['ChatGPT', 'Claude', 'DeepSeek', '文心一言', '通义千问', '其他'],
    platformIndex: 0,
    content: ''
  },

  onTitleInput(e) {
    this.setData({ title: e.detail.value })
  },

  onPlatformChange(e) {
    this.setData({ platformIndex: e.detail.value })
  },

  onContentInput(e) {
    this.setData({ content: e.detail.value })
  },

  submit() {
    const { title, platforms, platformIndex, content } = this.data
    if (!content.trim()) {
      wx.showToast({ title: '请输入对话内容', icon: 'none' })
      return
    }

    wx.showLoading({ title: '上传中...' })

    post('/api/conversation/upload', {
      title: title || '未命名对话',
      aiPlatform: platforms[platformIndex],
      uploadType: 1,
      content: content.trim()
    }).then(res => {
      wx.hideLoading()
      wx.showToast({ title: '上传成功', icon: 'success' })
      wx.navigateTo({
        url: '/pages/valuation/valuation?conversationId=' + res.id
      })
    }).catch(err => {
      wx.hideLoading()
      console.error(err)
    })
  }
})
