const { post } = require('../../utils/request')

const uploadModes = [
  { code: 1, label: '文本粘贴' },
  { code: 2, label: '截图 OCR' },
  { code: 3, label: '文件导入' }
]

const uploadTips = {
  1: '推荐直接粘贴 user/assistant，对其他常见前缀格式也会继续做兼容解析。',
  2: '选择截图后，请把你确认过的 OCR 文本粘贴到下方。当前版本提交的是 OCR 文本本身。',
  3: '支持 .jsonl / .json / .txt / .md / .log / .csv，读取成功后可以继续编辑。'
}

const uploadSamples = {
  1: 'user: ...\nassistant: ...\nuser: ...\nassistant: ...',
  2: 'user: 这是截图里识别出来的问题\nassistant: 这是截图里识别出来的回答',
  3: '{"messages":[{"role":"user","content":"..."},{"role":"assistant","content":"..."}]}'
}

const uploadPlaceholders = {
  1: '粘贴原始对话文本，例如：\nuser: 帮我写个 SQL\nassistant: 下面是一个示例...',
  2: '把截图识别出来的 OCR 文本粘贴到这里，再交给后端做 user/assistant 规范化解析',
  3: '读取后的文件内容会出现在这里，你也可以继续补充或修正'
}

Page({
  data: {
    title: '',
    platforms: ['ChatGPT', 'Claude', 'DeepSeek', '文心一言', '通义千问', '其他'],
    platformIndex: 0,
    uploadModeLabels: uploadModes.map((item) => item.label),
    uploadTypeIndex: 0,
    activeUploadType: 1,
    content: '',
    textContent: '',
    ocrContent: '',
    fileContent: '',
    documentName: '',
    imagePath: '',
    imageName: '',
    uploadTip: uploadTips[1],
    uploadSample: uploadSamples[1],
    contentPlaceholder: uploadPlaceholders[1]
  },

  onTitleInput(e) {
    this.setData({ title: e.detail.value })
  },

  onPlatformChange(e) {
    this.setData({ platformIndex: Number(e.detail.value || 0) })
  },

  onUploadTypeChange(e) {
    this.syncUploadMode(Number(e.detail.value || 0))
  },

  onContentInput(e) {
    this.setActiveContent(e.detail.value)
  },

  syncUploadMode(index) {
    const mode = uploadModes[index] || uploadModes[0]
    this.setData({
      uploadTypeIndex: index,
      activeUploadType: mode.code,
      content: this.getModeContent(mode.code),
      uploadTip: uploadTips[mode.code],
      uploadSample: uploadSamples[mode.code],
      contentPlaceholder: uploadPlaceholders[mode.code]
    })
  },

  chooseDocument() {
    wx.chooseMessageFile({
      count: 1,
      type: 'file',
      extension: ['jsonl', 'json', 'txt', 'md', 'log', 'csv'],
      success: (res) => {
        const file = res.tempFiles && res.tempFiles[0]
        if (!file || !file.path) {
          return
        }

        wx.getFileSystemManager().readFile({
          filePath: file.path,
          encoding: 'utf8',
          success: ({ data }) => {
            const documentName = file.name || extractBaseName(file.path)
            const fileContent = normalizeText(data)
            this.setData({
              content: this.data.activeUploadType === 3 ? fileContent : this.data.content,
              fileContent,
              documentName
            })
            this.suggestTitleFromSource(documentName)
          },
          fail: () => {
            wx.showToast({ title: '读取文件失败', icon: 'none' })
          }
        })
      }
    })
  },

  chooseImage() {
    wx.chooseImage({
      count: 1,
      sizeType: ['compressed', 'original'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        const imagePath = (res.tempFilePaths && res.tempFilePaths[0]) || ''
        const imageName = (res.tempFiles && res.tempFiles[0] && res.tempFiles[0].name) || extractBaseName(imagePath)
        this.setData({
          imagePath,
          imageName
        })
        this.suggestTitleFromSource(imageName)
      }
    })
  },

  suggestTitleFromSource(sourceName) {
    if (String(this.data.title || '').trim()) {
      return
    }
    this.setData({ title: extractBaseName(sourceName) })
  },

  submit() {
    const {
      title,
      platforms,
      platformIndex,
      activeUploadType,
      documentName,
      imageName
    } = this.data
    const normalizedContent = normalizeText(this.getModeContent(activeUploadType))
    if (!normalizedContent) {
      wx.showToast({ title: getEmptyMessage(activeUploadType), icon: 'none' })
      return
    }

    const fallbackTitle = extractBaseName(documentName || imageName)

    wx.showLoading({ title: '上传中...' })

    post('/api/conversation/upload', {
      title: String(title || '').trim() || fallbackTitle || '未命名对话',
      aiPlatform: platforms[platformIndex],
      uploadType: activeUploadType,
      content: normalizedContent
    }).then(res => {
      wx.hideLoading()
      wx.showToast({ title: '上传成功', icon: 'success' })
      this.resetComposer()
      wx.navigateTo({
        url: '/pages/valuation/valuation?conversationId=' + res.id
      })
    }).catch(err => {
      wx.hideLoading()
      console.error(err)
    })
  },

  resetComposer() {
    this.setData({
      title: '',
      platformIndex: 0,
      uploadTypeIndex: 0,
      activeUploadType: 1,
      content: '',
      textContent: '',
      ocrContent: '',
      fileContent: '',
      documentName: '',
      imagePath: '',
      imageName: '',
      uploadTip: uploadTips[1],
      uploadSample: uploadSamples[1],
      contentPlaceholder: uploadPlaceholders[1]
    })
  },

  getModeContent(uploadType) {
    if (uploadType === 2) {
      return this.data.ocrContent
    }
    if (uploadType === 3) {
      return this.data.fileContent
    }
    return this.data.textContent
  },

  setActiveContent(value) {
    const content = value
    const update = { content }
    if (this.data.activeUploadType === 2) {
      update.ocrContent = content
    } else if (this.data.activeUploadType === 3) {
      update.fileContent = content
    } else {
      update.textContent = content
    }
    this.setData(update)
  }
})

function normalizeText(value) {
  return String(value || '').replace(/^\uFEFF/, '').replace(/\r\n/g, '\n').replace(/\r/g, '\n').trim()
}

function extractBaseName(value) {
  const safeValue = String(value || '').trim()
  if (!safeValue) {
    return ''
  }

  const normalized = safeValue.split(/[\\/]/).pop() || safeValue
  const lastDotIndex = normalized.lastIndexOf('.')
  return lastDotIndex > 0 ? normalized.slice(0, lastDotIndex) : normalized
}

function getEmptyMessage(uploadType) {
  if (uploadType === 2) {
    return '请先补充 OCR 文本'
  }
  if (uploadType === 3) {
    return '请先选择文档或补充文档内容'
  }
  return '请输入对话内容'
}
