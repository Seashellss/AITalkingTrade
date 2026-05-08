const { post, get } = require('../../utils/request')

Page({
  data: {
    conversationId: null,
    valuation: null,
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
      wx.hideLoading()
      this.setValuationData(res)
    }).catch(err => {
      wx.hideLoading()
      console.error(err)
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
      dimensions,
      loading: false
    })
  },

  confirmSale() {
    const { conversationId } = this.data
    wx.showModal({
      title: '确认出售',
      content: '确认后该对话将上架到数据市场，其他用户可购买下载。',
      success: (res) => {
        if (res.confirm) {
          post('/api/valuation/confirm', {
            conversationId,
            accepted: true
          }).then(() => {
            wx.showToast({ title: '已确认出售', icon: 'success' })
            setTimeout(() => {
              wx.switchTab({ url: '/pages/profile/profile' })
            }, 1500)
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
      wx.showToast({ title: '已拒绝', icon: 'none' })
      setTimeout(() => {
        wx.switchTab({ url: '/pages/profile/profile' })
      }, 1500)
    })
  }
})
