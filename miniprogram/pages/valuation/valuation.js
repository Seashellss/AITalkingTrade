const { post, get } = require('../../utils/request')

Page({
  data: {
    conversationId: null,
    valuation: null,
    conversation: null,
    dimensions: [],
    loading: true
  },

  onLoad(options) {
    const conversationId = options.conversationId
    this.setData({ conversationId })
    this.createValuation(conversationId)
  },

  createValuation(conversationId) {
    wx.showLoading({ title: 'AI评估中...' })

    post('/api/valuation/create/' + conversationId).then(res => {
      this.setValuationData(res)
      return get('/api/conversation/' + conversationId).catch(() => null)
    }).then(conversation => {
      if (conversation) {
        this.setData({ conversation })
      }
    }).catch(err => {
      console.error(err)
    }).finally(() => {
      wx.hideLoading()
      this.setData({ loading: false })
    })
  },

  setValuationData(valuation) {
    const dimensions = [
      { label: '信息密度', score: valuation.infoDensityScore, color: '#1677ff' },
      { label: '逻辑连贯性', score: valuation.logicScore, color: '#52c41a' },
      { label: '领域专业度', score: valuation.professionalScore, color: '#faad14' },
      { label: '创新性', score: valuation.innovationScore, color: '#ff4d4f' },
      { label: '完整性', score: valuation.completenessScore, color: '#722ed1' }
    ]

    this.setData({
      valuation,
      dimensions
    })
  },

  confirmSale() {
    const { conversationId } = this.data
    wx.showModal({
      title: '确认出售',
      content: '确认后这段对话会进入数据市场，其他用户只能看到脱敏后的内容。',
      success: (res) => {
        if (res.confirm) {
          post('/api/valuation/confirm', {
            conversationId,
            accepted: true
          }).then(() => {
            wx.showToast({ title: '已确认出售', icon: 'success' })
            setTimeout(() => {
              wx.redirectTo({
                url: `/pages/detail/detail?id=${conversationId}&scene=mine`
              })
            }, 1000)
          })
        }
      }
    })
  },

  rejectSale() {
    const { conversationId } = this.data
    post('/api/valuation/confirm', {
      conversationId,
      accepted: false
    }).then(() => {
      wx.showToast({ title: '已暂不出售', icon: 'none' })
      setTimeout(() => {
        wx.redirectTo({
          url: `/pages/detail/detail?id=${conversationId}&scene=mine`
        })
      }, 1000)
    })
  }
})
