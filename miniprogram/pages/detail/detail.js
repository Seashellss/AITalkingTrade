const { get } = require('../../utils/request')
const { formatDate } = require('../../utils/util')

Page({
  data: {
    conversation: null,
    formatDate
  },

  onLoad(options) {
    const id = options.id
    if (id) {
      this.loadDetail(id)
    }
  },

  loadDetail(id) {
    get('/api/conversation/' + id).then(res => {
      this.setData({ conversation: res })
    }).catch(err => {
      console.error(err)
      wx.showToast({ title: '加载失败', icon: 'none' })
    })
  }
})
