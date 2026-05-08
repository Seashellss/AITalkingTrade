const { get } = require('../../utils/request')
const { formatDate } = require('../../utils/util')

Page({
  data: {
    conversation: null,
    scene: 'mine',
    formatDate
  },

  onLoad(options) {
    const id = options.id
    const scene = options.scene || 'mine'
    this.setData({ scene })
    if (id) {
      this.loadDetail(id, scene)
    }
  },

  loadDetail(id, scene) {
    const url = scene === 'market'
      ? '/api/conversation/market/' + id
      : '/api/conversation/' + id

    get(url).then(res => {
      this.setData({ conversation: res })
    }).catch(err => {
      console.error(err)
      wx.showToast({ title: '加载失败', icon: 'none' })
    })
  }
})
