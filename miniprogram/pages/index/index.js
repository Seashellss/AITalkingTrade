const { get } = require('../../utils/request')

Page({
  data: {
    searchKey: '',
    tabs: ['全部', '代码', '学术', '商业', '创意'],
    activeTab: '全部',
    dataList: []
  },

  onLoad() {
    this.loadData()
  },

  onShow() {
    this.loadData()
  },

  loadData() {
    get('/api/conversation/list').then(res => {
      const list = res.map(item => ({
        ...item,
        roundCount: item.rounds ? item.rounds.length : 0,
        estimatedPrice: item.valuation ? item.valuation.estimatedPrice : '0.00'
      }))
      this.setData({ dataList: list })
    }).catch(() => {
      this.setData({ dataList: [] })
    })
  },

  onSearchInput(e) {
    this.setData({ searchKey: e.detail.value })
  },

  switchTab(e) {
    this.setData({ activeTab: e.currentTarget.dataset.tab })
  },

  goDetail(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({
      url: '/pages/detail/detail?id=' + id
    })
  }
})
