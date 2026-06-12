const { get } = require('../../utils/request')
const app = getApp()

const STATUS_TABS = [
  { key: 'all', label: '全部' },
  { key: 'pending', label: '待估值' },
  { key: 'valuated', label: '已估值' },
  { key: 'sale', label: '已上架' }
]

const STATUS_MAP = {
  pending: [0],
  valuated: [1],
  sale: [2]
}

function normalizeConversation(item) {
  const valuation = item.valuation || {}
  return {
    ...item,
    roundCount: item.roundCount || (item.rounds ? item.rounds.length : 0),
    scoreText: valuation.totalScore !== undefined && valuation.totalScore !== null ? valuation.totalScore : '--',
    priceText: valuation.estimatedPrice !== undefined && valuation.estimatedPrice !== null ? valuation.estimatedPrice : '0.00'
  }
}

Page({
  data: {
    searchKey: '',
    tabs: STATUS_TABS,
    activeTab: 'all',
    sourceList: [],
    dataList: [],
    needLogin: false
  },

  onLoad(options) {
    const activeTab = options.filter || 'all'
    this.setData({ activeTab })
  },

  onShow() {
    this.loadData()
  },

  loadData() {
    if (!app.globalData.token) {
      this.setData({
        needLogin: true,
        sourceList: [],
        dataList: []
      })
      return
    }

    get('/api/conversation/list').then(res => {
      const sourceList = res.map(normalizeConversation)
      this.setData({
        needLogin: false,
        sourceList
      }, () => this.applyFilters())
    }).catch(() => {
      this.setData({
        needLogin: false,
        sourceList: [],
        dataList: []
      })
    })
  },

  onSearchInput(e) {
    this.setData({ searchKey: e.detail.value }, () => this.applyFilters())
  },

  switchTab(e) {
    this.setData({ activeTab: e.currentTarget.dataset.key }, () => this.applyFilters())
  },

  applyFilters() {
    const { sourceList, searchKey, activeTab } = this.data
    const keyword = (searchKey || '').trim().toLowerCase()
    const statusList = STATUS_MAP[activeTab]

    const dataList = sourceList.filter(item => {
      if (statusList && !statusList.includes(item.status)) {
        return false
      }

      if (!keyword) {
        return true
      }

      return [item.title, item.aiPlatform, item.contentPreview]
        .filter(Boolean)
        .some(text => String(text).toLowerCase().includes(keyword))
    })

    this.setData({ dataList })
  },

  goDetail(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({
      url: `/pages/detail/detail?id=${id}&scene=mine`
    })
  },

  goLogin() {
    wx.switchTab({ url: '/pages/profile/profile' })
  }
})
