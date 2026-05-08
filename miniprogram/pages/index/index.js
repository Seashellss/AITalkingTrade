const { get } = require('../../utils/request')

const PLATFORM_TABS = ['全部', 'ChatGPT', 'Claude', 'DeepSeek', '其他']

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
    tabs: PLATFORM_TABS,
    activeTab: '全部',
    sourceList: [],
    dataList: []
  },

  onLoad() {
    this.loadData()
  },

  onShow() {
    this.loadData()
  },

  loadData() {
    get('/api/conversation/market').then(res => {
      const sourceList = res.map(normalizeConversation)
      this.setData({ sourceList }, () => this.applyFilters())
    }).catch(() => {
      this.setData({ sourceList: [], dataList: [] })
    })
  },

  onSearchInput(e) {
    this.setData({ searchKey: e.detail.value }, () => this.applyFilters())
  },

  switchTab(e) {
    this.setData({ activeTab: e.currentTarget.dataset.tab }, () => this.applyFilters())
  },

  applyFilters() {
    const { sourceList, searchKey, activeTab } = this.data
    const keyword = (searchKey || '').trim().toLowerCase()

    const dataList = sourceList.filter(item => {
      if (!this.matchPlatform(item, activeTab)) {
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

  matchPlatform(item, activeTab) {
    if (activeTab === '全部') {
      return true
    }

    if (activeTab === '其他') {
      return !['ChatGPT', 'Claude', 'DeepSeek'].includes(item.aiPlatform)
    }

    return item.aiPlatform === activeTab
  },

  goDetail(e) {
    const id = e.currentTarget.dataset.id
    wx.navigateTo({
      url: `/pages/detail/detail?id=${id}&scene=market`
    })
  }
})
