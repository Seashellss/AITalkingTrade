const storageKeys = {
  apiBaseUrl: "ai-data-trade:web:api-base-url",
  token: "ai-data-trade:web:token",
};

const defaults = {
  apiBaseUrl: "http://127.0.0.1:8080",
};

const validViews = new Set(["home", "auth", "market", "mine"]);

const statusMap = {
  0: { label: "待估值", tone: "chip-warning" },
  1: { label: "已估值", tone: "" },
  2: { label: "已上架", tone: "chip-success" },
  3: { label: "已售出", tone: "chip-success" },
  4: { label: "已下架", tone: "chip-danger" },
};

const listingStatusMap = {
  0: { label: "草稿", tone: "chip-warning" },
  1: { label: "已发布", tone: "chip-success" },
  2: { label: "已售出", tone: "chip-success" },
  3: { label: "已下架", tone: "chip-danger" },
};

const valuationStatusMap = {
  0: { label: "待确认", tone: "chip-warning" },
  1: { label: "已接受", tone: "chip-success" },
  2: { label: "已拒绝", tone: "chip-danger" },
};

const uploadTypeMap = {
  1: "文本粘贴",
  2: "截图 OCR",
  3: "文件导入",
};

const uploadComposerMap = {
  1: {
    help: "推荐直接使用 user/assistant；也兼容 User/Assistant、用户/AI、平台名前缀等常见格式。",
    sample: "user: ...\nassistant: ...\nuser: ...\nassistant: ...",
  },
  2: {
    help: "先选择截图做本地预览，再粘贴你确认过的 OCR 文本。当前版本提交的是 OCR 文本本身。",
    sample: "user: 这是截图里识别出来的问题\nassistant: 这是截图里识别出来的回答",
  },
  3: {
    help: "支持 .jsonl / .json / .txt / .md / .log / .csv。前端会先读取文件文本，再交给后端按平台策略解析。",
    sample: '{"messages":[{"role":"user","content":"..."},{"role":"assistant","content":"..."}]}',
  },
};

const state = {
  apiBaseUrl: localStorage.getItem(storageKeys.apiBaseUrl) || defaults.apiBaseUrl,
  token: localStorage.getItem(storageKeys.token) || "",
  user: null,
  authView: "login",
  currentView: "home",
  market: [],
  filteredMarket: [],
  myConversations: [],
  selectedConversationIds: new Set(),
  activeDetail: null,
  activeScene: "market",
  publishConversation: null,
  publishListing: null,
  myListings: [],
  myIntents: [],
  uploadDraft: {
    documentName: "",
    imageName: "",
    imagePreviewUrl: "",
  },
};

const elements = {
  navButtons: [...document.querySelectorAll("[data-nav]")],
  viewPanels: [...document.querySelectorAll("[data-view]")],
  headerAuthButton: document.getElementById("header-auth-button"),
  heroStartButton: document.getElementById("hero-start-button"),
  marketSearch: document.getElementById("market-search"),
  marketList: document.getElementById("market-list"),
  marketMeta: document.getElementById("market-meta"),
  marketHelper: document.getElementById("market-helper"),
  refreshMarketButton: document.getElementById("refresh-market-button"),
  apiBaseInput: document.getElementById("api-base-input"),
  settingsForm: document.getElementById("settings-form"),
  logoutButton: document.getElementById("logout-button"),
  authPanel: document.getElementById("auth-panel"),
  uploadPanel: document.getElementById("upload-panel"),
  uploadForm: document.getElementById("upload-form"),
  uploadTitle: document.getElementById("upload-title"),
  uploadPlatform: document.getElementById("upload-platform"),
  uploadType: document.getElementById("upload-type"),
  uploadContent: document.getElementById("upload-content"),
  uploadOcrContent: document.getElementById("upload-ocr-content"),
  uploadFileContent: document.getElementById("upload-file-content"),
  uploadModeText: document.getElementById("upload-mode-text"),
  uploadModeOcr: document.getElementById("upload-mode-ocr"),
  uploadModeFile: document.getElementById("upload-mode-file"),
  uploadHelp: document.getElementById("upload-help"),
  uploadSampleCode: document.getElementById("upload-sample-code"),
  uploadImageFile: document.getElementById("upload-image-file"),
  uploadImageMeta: document.getElementById("upload-image-meta"),
  uploadImagePreviewFrame: document.getElementById("upload-image-preview-frame"),
  uploadImagePreview: document.getElementById("upload-image-preview"),
  uploadDocumentFile: document.getElementById("upload-document-file"),
  uploadDocumentMeta: document.getElementById("upload-document-meta"),
  uploadSubmitButton: document.getElementById("upload-submit-button"),
  refreshWorkspaceButton: document.getElementById("refresh-workspace-button"),
  selectionSummary: document.getElementById("selection-summary"),
  selectAllButton: document.getElementById("select-all-button"),
  clearSelectionButton: document.getElementById("clear-selection-button"),
  openExportButton: document.getElementById("open-export-button"),
  workspaceSummary: document.getElementById("workspace-summary"),
  myConversations: document.getElementById("my-conversations"),
  metricMarketCount: document.getElementById("metric-market-count"),
  metricMarketNote: document.getElementById("metric-market-note"),
  metricAveragePrice: document.getElementById("metric-average-price"),
  metricSessionState: document.getElementById("metric-session-state"),
  metricSessionNote: document.getElementById("metric-session-note"),
  detailDialog: document.getElementById("detail-dialog"),
  detailSceneLabel: document.getElementById("detail-scene-label"),
  detailTitle: document.getElementById("detail-title"),
  detailBody: document.getElementById("detail-body"),
  detailActions: document.getElementById("detail-actions"),
  closeDetailButton: document.getElementById("close-detail-button"),
  exportDialog: document.getElementById("export-dialog"),
  exportSummary: document.getElementById("export-summary"),
  exportForm: document.getElementById("export-form"),
  exportSubmitButton: document.getElementById("export-submit-button"),
  closeExportButton: document.getElementById("close-export-button"),
  cancelExportButton: document.getElementById("cancel-export-button"),
  publishDialog: document.getElementById("publish-dialog"),
  publishTitleHeading: document.getElementById("publish-title-heading"),
  publishChecklist: document.getElementById("publish-checklist"),
  publishForm: document.getElementById("publish-form"),
  publishTitleInput: document.getElementById("publish-title-input"),
  publishSummaryInput: document.getElementById("publish-summary-input"),
  publishCategoryInput: document.getElementById("publish-category-input"),
  publishTagsInput: document.getElementById("publish-tags-input"),
  publishUseCaseInput: document.getElementById("publish-use-case-input"),
  publishPriceInput: document.getElementById("publish-price-input"),
  publishSubmitButton: document.getElementById("publish-submit-button"),
  closePublishButton: document.getElementById("close-publish-button"),
  cancelPublishButton: document.getElementById("cancel-publish-button"),
  intentDialog: document.getElementById("intent-dialog"),
  intentListingTitle: document.getElementById("intent-listing-title"),
  intentForm: document.getElementById("intent-form"),
  intentBuyerName: document.getElementById("intent-buyer-name"),
  intentBuyerEmail: document.getElementById("intent-buyer-email"),
  intentBuyerOrg: document.getElementById("intent-buyer-org"),
  intentUseCase: document.getElementById("intent-use-case"),
  intentMessage: document.getElementById("intent-message"),
  intentSubmitButton: document.getElementById("intent-submit-button"),
  closeIntentButton: document.getElementById("close-intent-button"),
  cancelIntentButton: document.getElementById("cancel-intent-button"),
  myListings: document.getElementById("my-listings"),
  refreshListingsButton: document.getElementById("refresh-listings-button"),
  myIntents: document.getElementById("my-intents"),
  refreshIntentsButton: document.getElementById("refresh-intents-button"),
  toastContainer: document.getElementById("toast-container"),
};

init();

function init() {
  elements.apiBaseInput.value = state.apiBaseUrl;
  bindEvents();
  syncUploadMode();
  hydrateViewFromHash();
  renderAuthPanel();
  renderMarketHelper();
  renderWorkspace();
  renderMyListings();
  renderMyIntents();
  syncSelectionUi();
  syncSessionMetrics();
  updateHeaderAuthButton();
  syncUploadAccess();
  initRevealMotion();
  initCodeRain();
  initHeroSearch();
  loadInitialData();
}

function bindEvents() {
  window.addEventListener("hashchange", handleHashChange);

  document.addEventListener("click", (event) => {
    const navButton = event.target.closest("[data-nav], [data-nav-target]");
    if (navButton) {
      const targetView = navButton.dataset.nav || navButton.dataset.navTarget;
      if (validViews.has(targetView)) {
        setView(targetView);
        return;
      }
    }

    const authFocusButton = event.target.closest("[data-auth-focus]");
    if (authFocusButton) {
      focusAuthPanel(authFocusButton.dataset.authFocus || "login");
      return;
    }

    const authActionButton = event.target.closest("[data-auth-action]");
    if (authActionButton && !authActionButton.closest("#auth-panel")) {
      if (authActionButton.dataset.authAction === "test-login") {
        testLogin();
      }
    }
  });

  elements.headerAuthButton.addEventListener("click", () => {
    if (state.token && state.user) {
      setView("market");
    } else {
      focusAuthPanel("login");
    }
  });

  elements.heroStartButton.addEventListener("click", () => {
    if (state.token && state.user) {
      setView("market");
    } else {
      focusAuthPanel("login");
    }
  });

  elements.refreshMarketButton.addEventListener("click", () => loadMarket(true));
  elements.marketSearch.addEventListener("input", applyMarketFilter);
  elements.settingsForm.addEventListener("submit", handleSaveSettings);
  elements.logoutButton.addEventListener("click", handleLogout);
  elements.authPanel.addEventListener("click", handleAuthPanelClick);
  elements.authPanel.addEventListener("submit", handleAuthPanelSubmit);
  elements.uploadForm.addEventListener("submit", handleUpload);
  elements.uploadType.addEventListener("change", syncUploadMode);
  elements.uploadDocumentFile.addEventListener("change", handleUploadDocumentChange);
  elements.uploadImageFile.addEventListener("change", handleUploadImageChange);
  elements.refreshWorkspaceButton.addEventListener("click", () => refreshWorkspace(true));
  elements.refreshListingsButton.addEventListener("click", () => loadMyListings(true));
  elements.refreshIntentsButton.addEventListener("click", () => loadMyIntents(true));
  elements.selectAllButton.addEventListener("click", selectAllConversations);
  elements.clearSelectionButton.addEventListener("click", clearConversationSelection);
  elements.openExportButton.addEventListener("click", openExportDialog);
  elements.closeDetailButton.addEventListener("click", closeDetailDialog);
  elements.closeExportButton.addEventListener("click", closeExportDialog);
  elements.cancelExportButton.addEventListener("click", closeExportDialog);
  elements.exportForm.addEventListener("submit", handleExportSubmit);
  elements.closePublishButton.addEventListener("click", closePublishDialog);
  elements.cancelPublishButton.addEventListener("click", closePublishDialog);
  elements.publishForm.addEventListener("submit", handlePublishSubmit);
  elements.closeIntentButton.addEventListener("click", closeIntentDialog);
  elements.cancelIntentButton.addEventListener("click", closeIntentDialog);
  elements.intentForm.addEventListener("submit", handleIntentSubmit);

  elements.marketList.addEventListener("click", async (event) => {
    const button = event.target.closest("[data-market-id]");
    if (!button) {
      return;
    }
    await openMarketDetail(button.dataset.marketId);
  });

  elements.myConversations.addEventListener("change", (event) => {
    const checkbox = event.target.closest("[data-select-id]");
    if (!checkbox) {
      return;
    }
    updateConversationSelection(checkbox.dataset.selectId, checkbox.checked);
  });

  elements.myConversations.addEventListener("click", async (event) => {
    const actionTarget = event.target.closest("[data-my-action]");
    if (!actionTarget) {
      return;
    }

    const conversationId = actionTarget.dataset.conversationId;
    const action = actionTarget.dataset.myAction;

    if (action === "detail") {
      await openOwnDetail(conversationId);
      return;
    }

    if (action === "valuate") {
      await createValuationAndShow(conversationId);
      return;
    }

    if (action === "export") {
      prepareSingleConversationExport(conversationId);
      return;
    }

    if (action === "publish") {
      await openPublishDialog(conversationId);
    }
  });

  elements.detailActions.addEventListener("click", async (event) => {
    const actionTarget = event.target.closest("[data-detail-action]");
    if (!actionTarget) {
      return;
    }

    const action = actionTarget.dataset.detailAction;
    const conversationId = state.activeDetail?.id;

    if (action === "jump-upload") {
      if (state.token && state.user) {
        setView("mine");
        scrollToElement(elements.uploadPanel);
      } else {
        focusAuthPanel("register");
      }
      closeDetailDialog();
      return;
    }

    if (action === "export-jsonl") {
      prepareSingleConversationExport(conversationId);
      return;
    }

    if (action === "publish-listing") {
      await openPublishDialog(conversationId);
      return;
    }

    if (action === "open-intent") {
      openIntentDialog();
      return;
    }

    if (!conversationId) {
      return;
    }

    if (action === "refresh") {
      await openOwnDetail(conversationId);
      return;
    }

    if (action === "valuate") {
      await createValuationAndShow(conversationId);
      return;
    }

    if (action === "accept-sale") {
      await confirmValuation(conversationId, true);
      return;
    }

    if (action === "reject-sale") {
      await confirmValuation(conversationId, false);
    }
  });

  bindDialogBackdropClose(elements.detailDialog, closeDetailDialog);
  bindDialogBackdropClose(elements.exportDialog, closeExportDialog);
  bindDialogBackdropClose(elements.publishDialog, closePublishDialog);
  bindDialogBackdropClose(elements.intentDialog, closeIntentDialog);

  window.addEventListener("keydown", (event) => {
    if (event.key === "Escape") {
      closeDetailDialog();
      closeExportDialog();
      closePublishDialog();
      closeIntentDialog();
    }
  });
}

function handleHashChange() {
  const nextView = parseViewFromHash() || getDefaultView();
  setView(nextView, { syncHash: false });
}

function parseViewFromHash() {
  const rawHash = window.location.hash.replace("#", "").trim();
  return validViews.has(rawHash) ? rawHash : null;
}

function getDefaultView() {
  return state.token ? "market" : "home";
}

function normalizeViewForSession(view) {
  const candidate = validViews.has(view) ? view : getDefaultView();
  if (!state.token && candidate === "mine") {
    return "auth";
  }
  if (state.token && candidate === "auth") {
    return "market";
  }
  return candidate;
}

function hydrateViewFromHash() {
  const initialView = parseViewFromHash() || getDefaultView();
  setView(initialView, { syncHash: true, replaceHistory: true });
}

function setView(view, options = {}) {
  const resolvedView = normalizeViewForSession(view);
  const { syncHash = true, replaceHistory = false } = options;

  state.currentView = resolvedView;
  document.body.dataset.view = resolvedView;

  elements.viewPanels.forEach((panel) => {
    panel.classList.toggle("is-active", panel.dataset.view === resolvedView);
  });

  elements.navButtons.forEach((button) => {
    button.classList.toggle("is-active", button.dataset.nav === resolvedView);
  });

  if (syncHash) {
    const nextHash = `#${resolvedView}`;
    if (window.location.hash !== nextHash) {
      if (replaceHistory) {
        window.history.replaceState(null, "", nextHash);
      } else {
        window.history.replaceState(null, "", nextHash);
      }
    }
  }

  syncNavigationState();
  updateHeaderAuthButton();
}

function syncNavigationState() {
  elements.navButtons.forEach((button) => {
    const mode = button.dataset.navMode || "always";
    button.hidden = (mode === "member" && !state.token) || (mode === "guest" && Boolean(state.token));
  });
}

function updateHeaderAuthButton() {
  if (state.token && state.user) {
    elements.headerAuthButton.textContent = "进入市场";
    elements.heroStartButton.textContent = "进入公开市场";
  } else {
    elements.headerAuthButton.textContent = "登录 / 注册";
    elements.heroStartButton.textContent = "开始上架";
  }
  syncNavigationState();
}

function bindDialogBackdropClose(dialog, onClose) {
  dialog.addEventListener("click", (event) => {
    const rect = dialog.getBoundingClientRect();
    const inDialog =
      rect.top <= event.clientY &&
      event.clientY <= rect.top + rect.height &&
      rect.left <= event.clientX &&
      event.clientX <= rect.left + rect.width;

    if (!inDialog) {
      onClose();
    }
  });
}

async function loadInitialData() {
  await loadMarket();
  if (state.token) {
    await refreshWorkspace();
  } else {
    renderMarketHelper();
    syncSessionMetrics();
  }
}

async function handleSaveSettings(event) {
  event.preventDefault();
  state.apiBaseUrl = normalizeBaseUrl(elements.apiBaseInput.value);
  localStorage.setItem(storageKeys.apiBaseUrl, state.apiBaseUrl);
  toast(`接口地址已切换到 ${state.apiBaseUrl}`, "success");
  await loadMarket(true);
  if (state.token) {
    await refreshWorkspace(true);
  }
}

function focusAuthPanel(mode = "login") {
  state.authView = mode === "register" ? "register" : "login";
  setView("auth");
  renderAuthPanel();
  scrollToElement(elements.authPanel.closest(".panel"));
}

async function testLogin() {
  const buttons = [...document.querySelectorAll('[data-auth-action="test-login"]')];
  buttons.forEach((button) => setButtonBusy(button, true, "登录中..."));

  try {
    const data = await request("/api/user/test-login", {
      method: "POST",
      skipAuth: true,
    });
    await completeAuth(data, "测试登录成功");
  } catch (error) {
    toast(error.message, "error");
  } finally {
    buttons.forEach((button) => setButtonBusy(button, false, "开发测试登录"));
  }
}

function handleAuthPanelClick(event) {
  const viewButton = event.target.closest("[data-auth-view]");
  if (viewButton) {
    state.authView = viewButton.dataset.authView === "register" ? "register" : "login";
    renderAuthPanel();
    return;
  }

  const actionButton = event.target.closest("[data-auth-action]");
  if (!actionButton) {
    return;
  }

  if (actionButton.dataset.authAction === "test-login") {
    testLogin();
  }
}

async function handleAuthPanelSubmit(event) {
  const form = event.target.closest("[data-auth-form]");
  if (!form) {
    return;
  }
  event.preventDefault();

  const formType = form.dataset.authForm;
  const submitButton = form.querySelector('button[type="submit"]');
  const submitText = formType === "register" ? "注册并登录" : "登录";

  setButtonBusy(submitButton, true, formType === "register" ? "注册中..." : "登录中...");

  try {
    const payload = Object.fromEntries(new FormData(form).entries());
    const path = formType === "register" ? "/api/user/register" : "/api/user/login";
    const data = await request(path, {
      method: "POST",
      body: payload,
      skipAuth: true,
    });
    await completeAuth(data, formType === "register" ? "注册成功，已自动登录" : "登录成功");
    form.reset();
  } catch (error) {
    toast(error.message, "error");
  } finally {
    setButtonBusy(submitButton, false, submitText);
  }
}

async function completeAuth(data, successMessage) {
  state.token = data?.token || "";
  state.user = data?.user || null;
  state.authView = "login";
  localStorage.setItem(storageKeys.token, state.token);
  renderAuthPanel();
  updateHeaderAuthButton();
  syncSessionMetrics();
  renderMarketHelper();
  syncUploadAccess();
  toast(successMessage, "success");
  await refreshWorkspace(true);
  await Promise.all([loadMyListings(), loadMyIntents()]);
  setView("market");
}

function handleLogout() {
  state.token = "";
  state.user = null;
  state.authView = "login";
  state.myConversations = [];
  state.selectedConversationIds.clear();
  state.myListings = [];
  state.myIntents = [];
  localStorage.removeItem(storageKeys.token);
  closeDetailDialog();
  closeExportDialog();
  closePublishDialog();
  closeIntentDialog();
  renderAuthPanel();
  renderMarketHelper();
  renderWorkspace();
  syncSelectionUi();
  syncSessionMetrics();
  syncUploadAccess();
  updateHeaderAuthButton();
  setView("home");
  toast("已退出当前会话", "info");
}

async function loadMarket(showToast = false) {
  elements.marketMeta.textContent = "正在加载公开市场...";
  elements.marketList.innerHTML = buildLoadingCards("市场数据正在加载中");

  try {
    const market = await request("/api/listing/market", { skipAuth: true });
    state.market = Array.isArray(market) ? market : [];
    applyMarketFilter();
    updateMarketMetrics();
    renderMarketHelper();
    if (showToast) {
      toast("公开市场已刷新", "success");
    }
  } catch (error) {
    state.market = [];
    state.filteredMarket = [];
    renderMarket();
    updateMarketMetrics();
    renderMarketHelper();
    elements.marketMeta.textContent = "市场接口暂时不可用";
    if (showToast) {
      toast(error.message, "error");
    }
  }
}

async function refreshWorkspace(showToast = false) {
  if (!state.token) {
    state.selectedConversationIds.clear();
    renderAuthPanel();
    renderMarketHelper();
    renderWorkspace();
    syncSelectionUi();
    syncSessionMetrics();
    syncUploadAccess();
    updateHeaderAuthButton();
    return;
  }

  elements.workspaceSummary.innerHTML = buildLoadingBlock("正在同步你的资产工作台...");
  elements.myConversations.innerHTML = buildLoadingCards("正在拉取上传记录");

  try {
    const [user, conversations] = await Promise.all([
      request("/api/user/info"),
      request("/api/conversation/list"),
    ]);

    state.user = user;
    state.myConversations = Array.isArray(conversations) ? conversations : [];
    keepValidSelections();
    renderAuthPanel();
    renderMarketHelper();
    renderWorkspace();
    syncSelectionUi();
    syncSessionMetrics();
    syncUploadAccess();
    updateHeaderAuthButton();

    if (showToast) {
      toast("资产工作台已刷新", "success");
    }
  } catch (error) {
    if (isUnauthorizedMessage(error.message)) {
      handleLogout();
      toast("登录状态失效，请重新登录", "error");
      return;
    }

    renderWorkspace();
    syncSelectionUi();
    syncUploadAccess();
    if (showToast) {
      toast(error.message, "error");
    }
  }
}


async function loadMyListings(showToast = false) {
  if (!state.token) {
    state.myListings = [];
    renderMyListings();
    return;
  }
  try {
    const listings = await request("/api/listing/my");
    state.myListings = Array.isArray(listings) ? listings : [];
    renderMyListings();
    if (showToast) {
      toast("商品列表已刷新", "success");
    }
  } catch (error) {
    state.myListings = [];
    renderMyListings();
    if (showToast) {
      toast(error.message, "error");
    }
  }
}

async function loadMyIntents(showToast = false) {
  if (!state.token) {
    state.myIntents = [];
    renderMyIntents();
    return;
  }
  try {
    const intents = await request("/api/listing/my/intents");
    state.myIntents = Array.isArray(intents) ? intents : [];
    renderMyIntents();
    if (showToast) {
      toast("采购意向已刷新", "success");
    }
  } catch (error) {
    state.myIntents = [];
    renderMyIntents();
    if (showToast) {
      toast(error.message, "error");
    }
  }
}

function renderMyListings() {
  if (!elements.myListings) return;
  if (!state.token) {
    elements.myListings.innerHTML = "";
    return;
  }
  if (!state.myListings.length) {
    elements.myListings.innerHTML = `
      <article class="empty-state">
        <h4>还没有发布的商品</h4>
        <p>在资产工作台选一条对话，点「发布商品」即可上架到公开市场。</p>
      </article>
    `;
    return;
  }
  elements.myListings.innerHTML = state.myListings
    .map(
      (item) => `
        <article class="market-card">
          <div class="card-top">
            <span class="chip">${escapeHtml(item.aiPlatform || "未知平台")}</span>
            ${item.category ? `<span class="chip">${escapeHtml(item.category)}</span>` : ""}
            ${buildStatusChip(item.status, "listing")}
          </div>
          <div>
            <h4>${escapeHtml(item.title || "未命名商品")}</h4>
            <p class="card-preview">${escapeHtml(item.summary || item.contentPreview || "暂无摘要")}</p>
          </div>
          <div class="card-top">
            <div class="card-price">
              <span>报价</span>
              <strong>${formatMoney(item.askPrice)}</strong>
            </div>
            <div class="auth-actions">
              <span class="chip">意向 ${Number(item.intentCount || 0)}</span>
              <span class="chip">质量 ${formatPercent(item.qualityScore)}</span>
            </div>
          </div>
        </article>
      `
    )
    .join("");
}

function renderMyIntents() {
  if (!elements.myIntents) return;
  if (!state.token) {
    elements.myIntents.innerHTML = "";
    return;
  }
  if (!state.myIntents.length) {
    elements.myIntents.innerHTML = `
      <article class="empty-state">
        <h4>暂时还没有采购意向</h4>
        <p>等买方在公开市场点击「提交采购意向」，记录会同步到这里。</p>
      </article>
    `;
    return;
  }
  elements.myIntents.innerHTML = state.myIntents
    .map(
      (item) => `
        <article class="market-card">
          <div class="card-top">
            <span class="chip">${escapeHtml(item.statusDesc || "待处理")}</span>
            <span class="chip">商品 ${escapeHtml(item.listingTitle || "未命名商品")}</span>
          </div>
          <div>
            <h4>${escapeHtml(item.buyerName || "匿名买方")}</h4>
            <p class="card-preview">邮箱：${escapeHtml(item.buyerEmail || "--")} | 机构：${escapeHtml(item.buyerOrg || "--")}</p>
          </div>
          <div>
            <p class="card-preview">用途：${escapeHtml(item.useCase || "--")}</p>
            ${item.message ? `<p class="card-preview">备注：${escapeHtml(item.message)}</p>` : ""}
          </div>
          <div class="card-footer">
            <span class="chip">${formatDate(item.createdAt)}</span>
          </div>
        </article>
      `
    )
    .join("");
}

function syncUploadAccess() {
  const enabled = Boolean(state.token && state.user);
  [...elements.uploadForm.elements].forEach((control) => {
    control.disabled = !enabled;
  });
  applyUploadModeState(enabled);
  elements.uploadSubmitButton.dataset.originalText = enabled ? "上传并生成样本" : "登录后可上传";
  elements.uploadSubmitButton.textContent = elements.uploadSubmitButton.dataset.originalText;
}

function syncUploadMode() {
  const activeType = getActiveUploadType();
  const composer = uploadComposerMap[activeType] || uploadComposerMap[1];

  elements.uploadHelp.textContent = composer.help;
  elements.uploadSampleCode.textContent = composer.sample;
  applyUploadModeState(Boolean(state.token && state.user));
}

function applyUploadModeState(enabled) {
  const activeType = getActiveUploadType();
  const modePanels = [
    {
      type: 1,
      panel: elements.uploadModeText,
      fields: [elements.uploadContent],
      files: [],
    },
    {
      type: 2,
      panel: elements.uploadModeOcr,
      fields: [elements.uploadOcrContent],
      files: [elements.uploadImageFile],
    },
    {
      type: 3,
      panel: elements.uploadModeFile,
      fields: [elements.uploadFileContent],
      files: [elements.uploadDocumentFile],
    },
  ];

  modePanels.forEach(({ type, panel, fields, files }) => {
    const isActive = activeType === type;
    panel.hidden = !isActive;
    fields.forEach((field) => {
      field.disabled = !enabled || !isActive;
      field.required = isActive;
    });
    files.forEach((field) => {
      field.disabled = !enabled || !isActive;
    });
  });
}

function getActiveUploadType() {
  return Number(elements.uploadType.value || "1");
}

async function handleUpload(event) {
  event.preventDefault();

  if (!state.token) {
    focusAuthPanel("login");
    toast("请先登录，再上传对话", "error");
    return;
  }

  const uploadType = getActiveUploadType();
  const payload = {
    title: elements.uploadTitle.value.trim(),
    aiPlatform: elements.uploadPlatform.value.trim(),
    uploadType,
    content: getActiveUploadContent(),
  };

  if (!payload.aiPlatform) {
    toast("AI 平台不能为空", "error");
    return;
  }

  if (!payload.content) {
    toast(getUploadEmptyMessage(uploadType), "error");
    return;
  }

  setButtonBusy(elements.uploadSubmitButton, true, "上传解析中...");

  try {
    const uploaded = await request("/api/conversation/upload", {
      method: "POST",
      body: payload,
    });

    toast(
      uploaded?.valuation ? "上传成功，评分已生成" : "上传成功，可在详情页继续查看分析结果",
      "success"
    );

    resetUploadComposer();
    await refreshWorkspace();
    await openOwnDetail(uploaded.id);
  } catch (error) {
    toast(error.message, "error");
  } finally {
    setButtonBusy(elements.uploadSubmitButton, false, "上传并生成样本");
  }
}

function getActiveUploadContent() {
  const uploadType = getActiveUploadType();
  if (uploadType === 2) {
    return normalizeUploadText(elements.uploadOcrContent.value);
  }
  if (uploadType === 3) {
    return normalizeUploadText(elements.uploadFileContent.value);
  }
  return normalizeUploadText(elements.uploadContent.value);
}

function getUploadEmptyMessage(uploadType) {
  if (uploadType === 2) {
    return "请先补充 OCR 文本，再提交截图内容";
  }
  if (uploadType === 3) {
    return "请先选择文档，或把文档内容粘贴到文本框里";
  }
  return "请输入对话内容";
}

async function handleUploadDocumentChange(event) {
  const file = event.target.files?.[0];
  if (!file) {
    state.uploadDraft.documentName = "";
    elements.uploadFileContent.value = "";
    setUploadMeta(elements.uploadDocumentMeta, "还没有选择文件。读取成功后，内容会回填到下面的文本框里。", true);
    return;
  }

  try {
    const text = await readFileAsText(file);
    state.uploadDraft.documentName = file.name;
    elements.uploadFileContent.value = normalizeUploadText(text);
    setUploadMeta(elements.uploadDocumentMeta, `${file.name} · ${formatBytes(file.size)}`, false);
    suggestUploadTitleFromSource(file.name);
  } catch (error) {
    state.uploadDraft.documentName = "";
    elements.uploadDocumentFile.value = "";
    elements.uploadFileContent.value = "";
    setUploadMeta(elements.uploadDocumentMeta, "读取文件失败，请确认文件编码是 UTF-8 或内容是文本格式。", true);
    toast(error.message, "error");
  }
}

function handleUploadImageChange(event) {
  const file = event.target.files?.[0];
  if (!file) {
    state.uploadDraft.imageName = "";
    clearUploadImagePreview();
    setUploadMeta(elements.uploadImageMeta, "还没有选择图片。支持先选图预览，再补充 OCR 文本。", true);
    return;
  }

  state.uploadDraft.imageName = file.name;
  setUploadMeta(elements.uploadImageMeta, `${file.name} · ${formatBytes(file.size)}`, false);
  suggestUploadTitleFromSource(file.name);
  setUploadImagePreview(URL.createObjectURL(file));
}

async function readFileAsText(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(typeof reader.result === "string" ? reader.result : "");
    reader.onerror = () => reject(new Error("读取文件失败"));
    reader.readAsText(file, "UTF-8");
  });
}

function setUploadMeta(element, message, isEmpty) {
  element.textContent = message;
  element.classList.toggle("is-empty", Boolean(isEmpty));
}

function setUploadImagePreview(previewUrl) {
  clearUploadImagePreview();
  state.uploadDraft.imagePreviewUrl = previewUrl;
  elements.uploadImagePreview.src = previewUrl;
  elements.uploadImagePreviewFrame.hidden = false;
}

function clearUploadImagePreview() {
  if (state.uploadDraft.imagePreviewUrl) {
    URL.revokeObjectURL(state.uploadDraft.imagePreviewUrl);
  }
  state.uploadDraft.imagePreviewUrl = "";
  elements.uploadImagePreview.removeAttribute("src");
  elements.uploadImagePreviewFrame.hidden = true;
}

function resetUploadComposer() {
  clearUploadImagePreview();
  state.uploadDraft.documentName = "";
  state.uploadDraft.imageName = "";
  elements.uploadForm.reset();
  elements.uploadContent.value = "";
  elements.uploadOcrContent.value = "";
  elements.uploadFileContent.value = "";
  setUploadMeta(elements.uploadDocumentMeta, "还没有选择文件。读取成功后，内容会回填到下面的文本框里。", true);
  setUploadMeta(elements.uploadImageMeta, "还没有选择图片。支持先选图预览，再补充 OCR 文本。", true);
  syncUploadMode();
  syncUploadAccess();
}

function suggestUploadTitleFromSource(filename) {
  if (elements.uploadTitle.value.trim()) {
    return;
  }
  elements.uploadTitle.value = extractBaseName(filename);
}

function extractBaseName(filename) {
  const safeName = String(filename || "").trim();
  const lastDotIndex = safeName.lastIndexOf(".");
  return lastDotIndex > 0 ? safeName.slice(0, lastDotIndex) : safeName;
}

function normalizeUploadText(value) {
  return String(value || "").replace(/^\uFEFF/, "").replace(/\r\n/g, "\n").replace(/\r/g, "\n").trim();
}

async function openMarketDetail(conversationId) {
  try {
    const detail = await request(`/api/listing/market/${conversationId}`, { skipAuth: true });
    state.activeDetail = detail;
    state.activeScene = "market";
    renderDetail();
    showDetailDialog();
  } catch (error) {
    toast(error.message, "error");
  }
}

async function openOwnDetail(conversationId) {
  if (!state.token) {
    focusAuthPanel("login");
    toast("请先登录", "error");
    return;
  }

  try {
    const detail = await request(`/api/conversation/${conversationId}`);
    state.activeDetail = detail;
    state.activeScene = "mine";
    renderDetail();
    showDetailDialog();
  } catch (error) {
    toast(error.message, "error");
  }
}

async function createValuationAndShow(conversationId) {
  if (!state.token) {
    focusAuthPanel("login");
    toast("请先登录", "error");
    return;
  }

  try {
    await request(`/api/valuation/create/${conversationId}`, {
      method: "POST",
    });
    await refreshWorkspace();
    await openOwnDetail(conversationId);
    toast("估值结果已生成", "success");
  } catch (error) {
    toast(error.message, "error");
  }
}

async function confirmValuation(conversationId, accepted) {
  try {
    await request("/api/valuation/confirm", {
      method: "POST",
      body: {
        conversationId: Number(conversationId),
        accepted,
      },
    });

    await Promise.all([loadMarket(), refreshWorkspace()]);
    await openOwnDetail(conversationId);
    toast(accepted ? "估值已确认，下一步可以授权并发布商品" : "已保留为私有数据", "success");
  } catch (error) {
    toast(error.message, "error");
  }
}

function applyMarketFilter() {
  const keyword = (elements.marketSearch.value || "").trim().toLowerCase();

  state.filteredMarket = state.market.filter((item) => {
    if (!keyword) {
      return true;
    }

    const source = [
      item.title,
      item.aiPlatform,
      item.summary,
      item.category,
      Array.isArray(item.tags) ? item.tags.join(" ") : "",
      item.useCase,
      item.contentPreview,
    ]
      .join(" ")
      .toLowerCase();

    return source.includes(keyword);
  });

  renderMarket();
}

function renderMarket() {
  if (!state.filteredMarket.length) {
    elements.marketList.innerHTML = `
      <article class="empty-state">
        <h4>${state.market.length ? "没有匹配的搜索结果" : "还没有公开在售样本"}</h4>
        <p>${state.market.length ? "换个关键词试试看，或者刷新市场。" : "等第一批对话确认上架后，这里就会开始出现数据。"}</p>
      </article>
    `;

    elements.marketMeta.textContent = state.market.length
      ? "没有匹配当前关键词的结果"
      : "公开市场目前为空";
    return;
  }

  elements.marketMeta.textContent = `共 ${state.filteredMarket.length} 个公开商品，点击卡片即可查看样本说明与采购入口。`;

  elements.marketList.innerHTML = state.filteredMarket
    .map(
      (item) => `
        <article class="market-card">
          <div class="card-top">
            <span class="chip">${escapeHtml(item.aiPlatform || "未知平台")}</span>
            ${item.category ? `<span class="chip">${escapeHtml(item.category)}</span>` : ""}
            ${buildStatusChip(item.status, "listing")}
          </div>
          <div>
            <h4>${escapeHtml(item.title || "未命名商品")}</h4>
            <p class="card-preview">${escapeHtml(item.summary || item.contentPreview || "暂无摘要")}</p>
          </div>
          <div class="card-footer">
            <span class="chip">交付 ${escapeHtml(item.deliveryFormat || "JSONL")}</span>
            <span class="chip">约 ${Number(item.roundCount || 0)} 轮</span>
            ${
              Array.isArray(item.tags)
                ? item.tags.slice(0, 2).map((tag) => `<span class="chip">${escapeHtml(tag)}</span>`).join("")
                : ""
            }
          </div>
          <div class="card-top">
            <div class="card-price">
              <span>报价</span>
              <strong>${formatMoney(item.askPrice)}</strong>
            </div>
            <div class="auth-actions">
              <span class="chip">质量 ${formatPercent(item.qualityScore)}</span>
              <span class="chip">意向 ${Number(item.intentCount || 0)}</span>
              <button class="secondary-button" type="button" data-market-id="${item.id}">查看详情</button>
            </div>
          </div>
        </article>
      `
    )
    .join("");
}

function renderMarketHelper() {
  if (!elements.marketHelper) {
    return;
  }

  if (!state.token || !state.user) {
    elements.marketHelper.innerHTML = `
      <article class="helper-card">
        <p class="section-kicker">For Contributors</p>
        <h3>想把 AI 对话上架为可售数据？</h3>
        <p>登录后即可上传对话、生成评分、授权出售，并把单条对话发布成可交易商品。</p>
        <div class="auth-actions">
          <button class="primary-button" type="button" data-auth-focus="register">注册开始</button>
          <button class="ghost-button" type="button" data-auth-action="test-login">测试登录</button>
        </div>
      </article>
      <article class="helper-card">
        <p class="section-kicker">For Buyers</p>
        <h3>买方看到的是结构化商品，而不是零散聊天截图</h3>
        <ul class="bullet-list">
          <li>统一交付为 JSONL，可直接进入训练或评测流程。</li>
          <li>授权、脱敏、质量评分都有记录，便于判断风险。</li>
          <li>可直接提交采购意向，先验证真实买方需求。</li>
        </ul>
      </article>
    `;
    return;
  }

  const displayName = escapeHtml(state.user.nickname || state.user.account || "已登录用户");
  elements.marketHelper.innerHTML = `
    <article class="helper-card">
      <p class="section-kicker">Contributor</p>
      <h3>${displayName}</h3>
      <p>你已进入贡献者系统。现在可以继续上传新对话、管理授权，并把符合条件的资产发布到公开市场。</p>
      <div class="auth-actions">
        <button class="primary-button" type="button" data-nav-target="mine">进入工作台</button>
      </div>
    </article>
    <article class="helper-card">
      <p class="section-kicker">Growth</p>
      <h3>先完成第一批可售商品</h3>
      <ul class="bullet-list">
        <li>优先上传高质量、可复用场景对话。</li>
        <li>先完成估值确认、出售授权与商品发布。</li>
        <li>有真实买方后，再打包成完整数据集。</li>
      </ul>
    </article>
  `;
}

function renderAuthPanel() {
  elements.logoutButton.hidden = !state.token || !state.user;

  if (!state.user || !state.token) {
    const isRegisterView = state.authView === "register";
    elements.authPanel.innerHTML = `
      <div class="auth-switch">
        <button class="auth-tab ${!isRegisterView ? "is-active" : ""}" type="button" data-auth-view="login">登录</button>
        <button class="auth-tab ${isRegisterView ? "is-active" : ""}" type="button" data-auth-view="register">注册</button>
      </div>
      <article class="empty-state">
        <h4>${isRegisterView ? "创建贡献者账户" : "登录后继续管理你的对话资产"}</h4>
        <p class="auth-note">公开市场可浏览；上传、估值、授权和导出，需要登录后进行。</p>
      </article>
      <form class="stack-form auth-form ${isRegisterView ? "is-hidden" : ""}" data-auth-form="login">
        <label class="form-field">
          <span class="field-label">账号</span>
          <input name="account" type="text" placeholder="例如：aitrader01" autocomplete="username" required />
        </label>
        <label class="form-field">
          <span class="field-label">密码</span>
          <input name="password" type="password" placeholder="请输入密码" autocomplete="current-password" required />
        </label>
        <button class="primary-button full-width" type="submit">登录</button>
      </form>
      <form class="stack-form auth-form ${isRegisterView ? "" : "is-hidden"}" data-auth-form="register">
        <label class="form-field">
          <span class="field-label">账号</span>
          <input
            name="account"
            type="text"
            placeholder="4-32 位，字母开头，可包含数字和下划线"
            autocomplete="username"
            required
          />
        </label>
        <label class="form-field">
          <span class="field-label">昵称</span>
          <input name="nickname" type="text" placeholder="展示给市场与买方的名称" autocomplete="nickname" />
        </label>
        <label class="form-field">
          <span class="field-label">密码</span>
          <input name="password" type="password" placeholder="8-64 位密码" autocomplete="new-password" required />
        </label>
        <label class="form-field">
          <span class="field-label">确认密码</span>
          <input
            name="confirmPassword"
            type="password"
            placeholder="再次输入密码"
            autocomplete="new-password"
            required
          />
        </label>
        <button class="primary-button full-width" type="submit">注册并登录</button>
      </form>
      <div class="auth-actions auth-actions-justify">
        <button class="ghost-button" type="button" data-auth-action="test-login">开发测试登录</button>
      </div>
    `;
    return;
  }

  const displayName = state.user.nickname || state.user.account || "未命名用户";
  const accountLabel = state.user.account ? `账号 ${state.user.account}` : "微信登录用户";

  elements.authPanel.innerHTML = `
    <div class="auth-user">
      <div>
        <div class="auth-name">${escapeHtml(displayName)}</div>
        <div class="auth-status">${escapeHtml(accountLabel)} · 已登录</div>
      </div>
      <span class="chip chip-success">在线</span>
    </div>
    <div class="summary-grid">
      <article class="summary-stat">
        <span class="summary-label">钱包余额</span>
        <strong>${formatMoney(state.user.walletBalance)}</strong>
      </article>
      <article class="summary-stat">
        <span class="summary-label">累计上传</span>
        <strong>${Number(state.user.totalUploads || 0)}</strong>
      </article>
      <article class="summary-stat">
        <span class="summary-label">累计成交</span>
        <strong>${Number(state.user.totalSales || 0)}</strong>
      </article>
    </div>
    <div class="auth-actions">
      <button class="primary-button" type="button" data-nav-target="market">进入公开市场</button>
      <button class="ghost-button" type="button" data-nav-target="mine">进入工作台</button>
    </div>
  `;
}

function renderWorkspace() {
  if (!state.token || !state.user) {
    elements.workspaceSummary.innerHTML = `
      <article class="empty-state">
        <h4>登录后可进入贡献者工作台</h4>
        <p>这里会展示你的上传记录、估值状态、导出次数和出售授权情况。</p>
      </article>
    `;
    elements.myConversations.innerHTML = "";
    syncSelectionUi();
    return;
  }

  const authorizedCount = state.myConversations.filter((item) => Number(item.authorizedForSale) === 1).length;
  const listedCount = state.myConversations.filter((item) => Number(item.status) === 2).length;

  elements.workspaceSummary.innerHTML = `
    <div class="summary-grid">
      <article class="summary-stat">
        <span class="summary-label">累计收益</span>
        <strong>${formatMoney(state.user.totalIncome)}</strong>
      </article>
      <article class="summary-stat">
        <span class="summary-label">待估值</span>
        <strong>${state.myConversations.filter((item) => Number(item.status) === 0).length}</strong>
      </article>
      <article class="summary-stat">
        <span class="summary-label">已授权出售</span>
        <strong>${authorizedCount}</strong>
      </article>
      <article class="summary-stat">
        <span class="summary-label">公开在售</span>
        <strong>${listedCount}</strong>
      </article>
    </div>
  `;

  if (!state.myConversations.length) {
    elements.myConversations.innerHTML = `
      <article class="empty-state">
        <h4>你还没有上传记录</h4>
        <p>先上传一段高质量对话，系统会生成结构化结果、评分和可导出格式。</p>
      </article>
    `;
    syncSelectionUi();
    return;
  }

  elements.myConversations.innerHTML = state.myConversations.map((item) => buildConversationCard(item)).join("");
  syncSelectionUi();
}

function buildConversationCard(item) {
  const isSelected = state.selectedConversationIds.has(String(item.id));
  const publishButton = canPublishConversation(item)
    ? `<button class="primary-button" type="button" data-my-action="publish" data-conversation-id="${item.id}">${getPublishActionLabel(item)}</button>`
    : "";
  const authorizedChip =
    Number(item.authorizedForSale) === 1
      ? '<span class="chip chip-success">已授权出售</span>'
      : '<span class="chip">未授权出售</span>';
  const exportedChip = item.lastExportedAt
    ? `<span class="chip">已导出 ${escapeHtml(formatDate(item.lastExportedAt))}</span>`
    : '<span class="chip">未导出</span>';

  return `
    <article class="conversation-card ${isSelected ? "is-selected" : ""}">
      <div class="card-top">
        <label class="select-toggle">
          <input type="checkbox" data-select-id="${item.id}" ${isSelected ? "checked" : ""} />
          <span>加入导出</span>
        </label>
        <div class="auth-actions">
          <span class="chip">${escapeHtml(item.aiPlatform || "未知平台")}</span>
          ${buildStatusChip(item.status, "conversation")}
        </div>
      </div>
      <div>
        <h4>${escapeHtml(item.title || "未命名对话")}</h4>
        <p class="card-preview">${escapeHtml(item.contentPreview || "暂无摘要")}</p>
      </div>
      <div class="card-footer">
        <span class="chip">${getUploadTypeLabel(item.uploadType, item.uploadTypeDesc)}</span>
        <span class="chip">约 ${Number(item.roundCount || 0)} 轮</span>
        ${item.valuation ? buildStatusChip(item.valuation.status, "valuation") : '<span class="chip chip-warning">未估值</span>'}
        ${authorizedChip}
        ${exportedChip}
      </div>
      <div class="card-top">
        <div class="card-price">
          <span>估值</span>
          <strong>${formatMoney(item.valuation?.estimatedPrice)}</strong>
        </div>
        <div class="auth-actions">
          <button class="ghost-button" type="button" data-my-action="detail" data-conversation-id="${item.id}">查看详情</button>
          <button class="secondary-button" type="button" data-my-action="export" data-conversation-id="${item.id}">导出 JSONL</button>
          ${publishButton}
          ${
            item.valuation
              ? ""
              : `<button class="ghost-button" type="button" data-my-action="valuate" data-conversation-id="${item.id}">生成估值</button>`
          }
        </div>
      </div>
    </article>
  `;
}

function renderDetail() {
  const detail = state.activeDetail;
  if (!detail) {
    return;
  }

  const isMine = state.activeScene === "mine";
  if (!isMine) {
    renderListingDetail(detail);
    elements.detailActions.innerHTML = buildDetailActions(detail, detail.valuation || null, false);
    return;
  }

  const valuation = detail.valuation || null;
  const summaryText = valuation?.evaluationSummary || "系统会根据对话的信息密度、逻辑性、专业度、创新性和完整度给出估值。";
  const scoreItems = extractScoreItems(valuation);

  elements.detailSceneLabel.textContent = isMine ? "我的对话" : "公开市场";
  elements.detailTitle.textContent = detail.title || "未命名对话";
  elements.detailBody.innerHTML = `
    <div class="card-top">
      <div class="auth-actions">
        <span class="chip">${escapeHtml(detail.aiPlatform || "未知平台")}</span>
        <span class="chip">${getUploadTypeLabel(detail.uploadType, detail.uploadTypeDesc)}</span>
        ${buildStatusChip(detail.status, "conversation")}
        ${valuation ? buildStatusChip(valuation.status, "valuation") : ""}
        ${Number(detail.authorizedForSale) === 1 ? '<span class="chip chip-success">已授权出售</span>' : '<span class="chip">未授权出售</span>'}
      </div>
      <p class="panel-meta">${formatDate(detail.createdAt)}</p>
    </div>

    <div class="detail-meta-grid">
      <article class="score-card">
        <span class="stat-label">对话轮数</span>
        <strong>${Number(detail.roundCount || 0)}</strong>
      </article>
      <article class="score-card">
        <span class="stat-label">估值</span>
        <strong>${formatMoney(valuation?.estimatedPrice)}</strong>
      </article>
      <article class="score-card">
        <span class="stat-label">脱敏状态</span>
        <strong>${Number(detail.isDesensitized) === 1 ? "已脱敏" : "待确认"}</strong>
      </article>
      <article class="score-card">
        <span class="stat-label">最近导出</span>
        <strong>${detail.lastExportedAt ? escapeHtml(formatDate(detail.lastExportedAt)) : "--"}</strong>
      </article>
    </div>

    <section class="content-block">
      <h4 class="detail-section-title">估值摘要</h4>
      <p class="detail-text">${escapeHtml(summaryText)}</p>
    </section>

    ${
      scoreItems.length
        ? `
          <section>
            <h4 class="detail-section-title">评分拆解</h4>
            <div class="score-grid">
              ${scoreItems
                .map(
                  ([label, value]) => `
                    <article class="score-card">
                      <span class="stat-label">${label}</span>
                      <strong>${value ?? "--"}</strong>
                    </article>
                  `
                )
                .join("")}
            </div>
          </section>
        `
        : ""
    }

    <section>
      <h4 class="detail-section-title">${isMine ? "内容视图" : "市场可见内容"}</h4>
      <div class="content-grid">
        ${
          isMine && detail.originalContent
            ? `
              <article class="content-block">
                <h4 class="detail-section-title">原始内容</h4>
                <pre>${escapeHtml(detail.originalContent)}</pre>
              </article>
            `
            : ""
        }
        <article class="content-block">
          <h4 class="detail-section-title">${isMine ? "脱敏内容" : "公开脱敏内容"}</h4>
          <pre>${escapeHtml(detail.desensitizedContent || detail.contentPreview || "暂无内容")}</pre>
        </article>
      </div>
    </section>

    ${
      isMine && Array.isArray(detail.rounds) && detail.rounds.length
        ? `
          <section>
            <h4 class="detail-section-title">轮次拆解</h4>
            <div class="round-list">
              ${detail.rounds
                .map(
                  (round) => `
                    <article class="round-item">
                      <div class="round-index">#${round.roundNo || "-"}</div>
                      <div>
                        <div class="round-role">${formatConversationRoleLabel(round.role)}</div>
                        <p>${escapeHtml(round.content || "")}</p>
                      </div>
                    </article>
                  `
                )
                .join("")}
            </div>
          </section>
        `
        : ""
    }
  `;

  elements.detailActions.innerHTML = buildDetailActions(detail, valuation, isMine);
}

function renderListingDetail(detail) {
  const valuation = detail.valuation || null;
  const scoreItems = extractScoreItems(valuation);
  const tagChips = Array.isArray(detail.tags)
    ? detail.tags.map((tag) => `<span class="chip">${escapeHtml(tag)}</span>`).join("")
    : "";

  elements.detailSceneLabel.textContent = "公开商品";
  elements.detailTitle.textContent = detail.title || "未命名商品";
  elements.detailBody.innerHTML = `
    <div class="card-top">
      <div class="auth-actions">
        <span class="chip">${escapeHtml(detail.aiPlatform || "未知平台")}</span>
        ${detail.category ? `<span class="chip">${escapeHtml(detail.category)}</span>` : ""}
        ${buildStatusChip(detail.status, "listing")}
        <span class="chip">交付 ${escapeHtml(detail.deliveryFormat || "JSONL")}</span>
      </div>
      <p class="panel-meta">${detail.publishedAt ? formatDate(detail.publishedAt) : formatDate(detail.createdAt)}</p>
    </div>

    <div class="detail-meta-grid">
      <article class="score-card">
        <span class="stat-label">报价</span>
        <strong>${formatMoney(detail.askPrice)}</strong>
      </article>
      <article class="score-card">
        <span class="stat-label">质量分</span>
        <strong>${formatPercent(detail.qualityScore)}</strong>
      </article>
      <article class="score-card">
        <span class="stat-label">轮数</span>
        <strong>${Number(detail.roundCount || 0)}</strong>
      </article>
      <article class="score-card">
        <span class="stat-label">采购意向</span>
        <strong>${Number(detail.intentCount || 0)}</strong>
      </article>
    </div>

    <section class="content-block">
      <h4 class="detail-section-title">商品摘要</h4>
      <p class="detail-text">${escapeHtml(detail.summary || detail.contentPreview || "暂无摘要")}</p>
    </section>

    <section class="content-block">
      <h4 class="detail-section-title">交易说明</h4>
      <div class="detail-kv-grid">
        <div><span class="stat-label">卖方</span><strong>${escapeHtml(detail.sellerDisplayName || "匿名贡献者")}</strong></div>
        <div><span class="stat-label">用途</span><strong>${escapeHtml(detail.useCase || "待补充")}</strong></div>
      </div>
      ${tagChips ? `<div class="card-footer">${tagChips}</div>` : ""}
    </section>

    ${
      scoreItems.length
        ? `
          <section>
            <h4 class="detail-section-title">质量评分</h4>
            <div class="score-grid">
              ${scoreItems
                .map(
                  ([label, value]) => `
                    <article class="score-card">
                      <span class="stat-label">${label}</span>
                      <strong>${value ?? "--"}</strong>
                    </article>
                  `
                )
                .join("")}
            </div>
          </section>
        `
        : ""
    }

    <section>
      <h4 class="detail-section-title">公开样本</h4>
      <article class="content-block">
        <pre>${escapeHtml(detail.desensitizedContent || detail.contentPreview || "暂无内容")}</pre>
      </article>
    </section>
  `;
}

function extractScoreItems(valuation) {
  if (!valuation) {
    return [];
  }

  return [
    ["信息密度", valuation.infoDensityScore],
    ["逻辑性", valuation.logicScore],
    ["专业度", valuation.professionalScore],
    ["创新性", valuation.innovationScore],
    ["完整性", valuation.completenessScore],
    ["综合分", valuation.totalScore],
  ];
}

function formatConversationRoleLabel(role) {
  const normalized = String(role || "").trim().toLowerCase();
  if (normalized === "assistant") {
    return "assistant";
  }
  if (normalized === "user") {
    return "user";
  }
  return escapeHtml(String(role || "user"));
}

function buildDetailActions(detail, valuation, isMine) {
  if (!isMine) {
    return `
      <button class="primary-button" type="button" data-detail-action="open-intent">提交采购意向</button>
      <button class="ghost-button" type="button" data-detail-action="jump-upload">我也来上架</button>
    `;
  }

  const buttons = [
    `<button class="ghost-button" type="button" data-detail-action="refresh">刷新详情</button>`,
    `<button class="${
      valuation && Number(valuation.status) === 1 && Number(detail.authorizedForSale) !== 1 ? "primary-button" : "secondary-button"
    }" type="button" data-detail-action="export-jsonl">${
      valuation && Number(valuation.status) === 1 && Number(detail.authorizedForSale) !== 1 ? "导出并授权" : "导出 JSONL"
    }</button>`,
  ];

  if (!valuation) {
    buttons.unshift(`<button class="primary-button" type="button" data-detail-action="valuate">生成估值</button>`);
  } else if (Number(valuation.status) === 0) {
    buttons.unshift(`<button class="primary-button" type="button" data-detail-action="accept-sale">接受估值</button>`);
    buttons.unshift(`<button class="ghost-button" type="button" data-detail-action="reject-sale">暂不出售</button>`);
  } else if (canPublishConversation(detail)) {
    buttons.unshift(
      `<button class="primary-button" type="button" data-detail-action="publish-listing">${getPublishActionLabel(detail)}</button>`
    );
  }

  return buttons.join("");
}

function updateMarketMetrics() {
  if (elements.metricMarketCount) {
    elements.metricMarketCount.textContent = formatCounter(state.market.length);
  }
  if (elements.metricAveragePrice) {
    elements.metricAveragePrice.textContent = formatMoney(getAveragePrice(state.market));
  }
  if (elements.metricMarketNote) {
    elements.metricMarketNote.textContent = state.market.length
      ? `覆盖 ${new Set(state.market.map((item) => item.category || "未分类")).size} 个交易分类的公开样本`
      : "公开市场尚无在售样本";
  }
}

function syncSessionMetrics() {
  if (!state.user || !state.token) {
    if (elements.metricSessionState) elements.metricSessionState.textContent = "游客";
    if (elements.metricSessionNote) elements.metricSessionNote.textContent = "可浏览公开市场与平台教程";
    return;
  }

  if (elements.metricSessionState) {
    elements.metricSessionState.textContent = state.user.nickname || state.user.account || "已登录";
  }
  if (elements.metricSessionNote) {
    elements.metricSessionNote.textContent = state.user.account
      ? `账号 ${state.user.account} · 已连接贡献者账户`
      : `已连接贡献者账户，当前共有 ${Number(state.user.totalUploads || 0)} 条上传记录`;
  }
}

function formatCounter(n) {
  const value = Number(n) || 0;
  return value.toLocaleString("en-US");
}

function updateConversationSelection(conversationId, checked) {
  const key = String(conversationId);
  if (checked) {
    state.selectedConversationIds.add(key);
  } else {
    state.selectedConversationIds.delete(key);
  }
  renderWorkspace();
}

function selectAllConversations() {
  if (!state.token || !state.myConversations.length) {
    toast("先登录并确保有上传记录", "error");
    return;
  }

  state.selectedConversationIds = new Set(state.myConversations.map((item) => String(item.id)));
  renderWorkspace();
}

function clearConversationSelection() {
  state.selectedConversationIds.clear();
  renderWorkspace();
}

function keepValidSelections() {
  const availableIds = new Set(state.myConversations.map((item) => String(item.id)));
  state.selectedConversationIds.forEach((id) => {
    if (!availableIds.has(id)) {
      state.selectedConversationIds.delete(id);
    }
  });
}

function syncSelectionUi() {
  const selectedCount = state.selectedConversationIds.size;
  const authorizedSelectedCount = getSelectedConversations().filter((item) => Number(item.authorizedForSale) === 1).length;
  const totalCount = state.myConversations.length;

  if (!state.token) {
    elements.selectionSummary.textContent = "登录后选择要导出的对话，平台会清洗为标准 JSONL 并记录授权状态。";
  } else if (!totalCount) {
    elements.selectionSummary.textContent = "还没有可导出的对话，先上传一段内容。";
  } else if (!selectedCount) {
    elements.selectionSummary.textContent = `共有 ${totalCount} 条记录可导出，先勾选你要打包上架的数据。`;
  } else {
    elements.selectionSummary.textContent = `已选择 ${selectedCount} 条对话，其中 ${authorizedSelectedCount} 条已经授权出售。`;
  }

  const disableToolbar = !state.token || !totalCount;
  elements.selectAllButton.disabled = disableToolbar;
  elements.clearSelectionButton.disabled = disableToolbar || !selectedCount;
  elements.openExportButton.disabled = disableToolbar || !selectedCount;
}

function prepareSingleConversationExport(conversationId) {
  if (!conversationId) {
    toast("找不到要导出的对话", "error");
    return;
  }

  state.selectedConversationIds = new Set([String(conversationId)]);
  renderWorkspace();
  openExportDialog();
}

function openExportDialog() {
  if (!state.token) {
    focusAuthPanel("login");
    toast("请先登录后再导出 JSONL", "error");
    return;
  }

  const selected = getSelectedConversations();
  if (!selected.length) {
    toast("请先选择要导出的对话", "error");
    return;
  }

  renderExportPreview(selected);
  showExportDialog();
}

function renderExportPreview(selectedConversations) {
  const allAuthorized = selectedConversations.every((item) => Number(item.authorizedForSale) === 1);
  const authorizeRadio = elements.exportForm.querySelector('input[name="authorizeForSale"][value="true"]');
  const privateRadio = elements.exportForm.querySelector('input[name="authorizeForSale"][value="false"]');

  if (allAuthorized) {
    authorizeRadio.checked = true;
  } else {
    privateRadio.checked = true;
  }

  const previewTitles = selectedConversations
    .slice(0, 6)
    .map(
      (item) => `
        <li>${escapeHtml(item.title || "未命名对话")} · ${escapeHtml(item.aiPlatform || "未知平台")} · ${formatMoney(item.valuation?.estimatedPrice)}</li>
      `
    )
    .join("");

  elements.exportSummary.innerHTML = `
    <p class="microcopy">将导出 ${selectedConversations.length} 条对话。系统会自动使用脱敏后的 message 内容，补充语言、领域和质量分数字段。</p>
    <ul class="export-summary-list">${previewTitles}</ul>
    ${
      selectedConversations.length > 6
        ? `<p class="microcopy">其余 ${selectedConversations.length - 6} 条会一并打包到同一个 JSONL 文件中。</p>`
        : ""
    }
  `;
}

async function handleExportSubmit(event) {
  event.preventDefault();

  const selectedIds = Array.from(state.selectedConversationIds).map((id) => Number(id));
  if (!selectedIds.length) {
    toast("请先选择要导出的对话", "error");
    return;
  }

  const formData = new FormData(elements.exportForm);
  const authorizeForSale = formData.get("authorizeForSale") === "true";

  setButtonBusy(elements.exportSubmitButton, true, authorizeForSale ? "导出并授权中..." : "导出中...");

  try {
    const file = await requestFile("/api/conversation/export/jsonl", {
      method: "POST",
      body: {
        conversationIds: selectedIds,
        authorizeForSale,
      },
    });

    downloadBlob(file.blob, file.filename);
    closeExportDialog();
    await refreshWorkspace();
    state.selectedConversationIds.clear();
    renderWorkspace();
    toast(
      authorizeForSale
        ? `已导出 ${selectedIds.length} 条 JSONL，并记录授权出售`
        : `已导出 ${selectedIds.length} 条 JSONL`,
      "success"
    );
  } catch (error) {
    toast(error.message, "error");
  } finally {
    setButtonBusy(elements.exportSubmitButton, false, "下载 JSONL");
  }
}

async function openPublishDialog(conversationId) {
  if (!state.token) {
    focusAuthPanel("login");
    toast("请先登录后再发布商品", "error");
    return;
  }

  try {
    const [detail, listing] = await Promise.all([
      state.activeScene === "mine" && String(state.activeDetail?.id) === String(conversationId)
        ? Promise.resolve(state.activeDetail)
        : request(`/api/conversation/${conversationId}`),
      request(`/api/listing/conversation/${conversationId}`),
    ]);

    state.publishConversation = detail;
    state.publishListing = listing || null;
    renderPublishDialog();
    showPublishDialog();
  } catch (error) {
    toast(error.message, "error");
  }
}

function renderPublishDialog() {
  const detail = state.publishConversation;
  const listing = state.publishListing;
  if (!detail) {
    return;
  }

  const checklist = [
    {
      label: "已生成估值",
      passed: Boolean(detail.valuation),
      hint: "先对这段对话生成质量评分和参考价格。",
    },
    {
      label: "已接受估值",
      passed: Number(detail.valuation?.status) === 1,
      hint: "卖家需要先确认当前估值结果。",
    },
    {
      label: "已授权出售",
      passed: Number(detail.authorizedForSale) === 1,
      hint: "导出 JSONL 时勾选“授权出售”即可完成留痕。",
    },
  ];

  elements.publishTitleHeading.textContent = listing ? "更新商品信息" : "发布新商品";
  elements.publishChecklist.innerHTML = checklist
    .map(
      (item) => `
        <article class="check-item ${item.passed ? "is-passed" : ""}">
          <div>
            <strong>${item.label}</strong>
            <p class="microcopy">${item.hint}</p>
          </div>
          <span class="chip ${item.passed ? "chip-success" : "chip-warning"}">${item.passed ? "已完成" : "未完成"}</span>
        </article>
      `
    )
    .join("");

  elements.publishForm.dataset.conversationId = String(detail.id);
  elements.publishTitleInput.value = listing?.title || detail.title || "";
  elements.publishSummaryInput.value = listing?.summary || detail.contentPreview || "";
  elements.publishCategoryInput.value = listing?.category || detail.aiPlatform || "";
  elements.publishTagsInput.value = Array.isArray(listing?.tags)
    ? listing.tags.join(", ")
    : [detail.aiPlatform, "Conversation"].filter(Boolean).join(", ");
  elements.publishUseCaseInput.value =
    listing?.useCase || "Fine-tuning, eval benchmarks, internal knowledge workflows";
  elements.publishPriceInput.value = listing?.askPrice ?? detail.valuation?.estimatedPrice ?? "";

  const submitText = listing ? "更新商品" : "发布商品";
  elements.publishSubmitButton.dataset.originalText = submitText;
  elements.publishSubmitButton.textContent = submitText;
  elements.publishSubmitButton.disabled = !canPublishConversation(detail);
}

async function handlePublishSubmit(event) {
  event.preventDefault();

  const detail = state.publishConversation;
  if (!detail) {
    toast("没有可发布的对话", "error");
    return;
  }
  if (!canPublishConversation(detail)) {
    toast("请先完成估值确认和出售授权", "error");
    return;
  }

  const askPriceValue = String(elements.publishPriceInput.value || "").trim();
  const askPrice = askPriceValue ? Number(askPriceValue) : null;
  if (askPriceValue && (!Number.isFinite(askPrice) || askPrice <= 0)) {
    toast("请输入有效的商品报价", "error");
    return;
  }

  setButtonBusy(elements.publishSubmitButton, true, state.publishListing ? "更新中..." : "发布中...");

  try {
    await request("/api/listing/publish", {
      method: "POST",
      body: {
        conversationId: Number(detail.id),
        title: elements.publishTitleInput.value.trim(),
        summary: elements.publishSummaryInput.value.trim(),
        category: elements.publishCategoryInput.value.trim(),
        tags: elements.publishTagsInput.value.trim(),
        useCase: elements.publishUseCaseInput.value.trim(),
        askPrice: askPriceValue ? askPrice : undefined,
      },
    });

    closePublishDialog();
    await Promise.all([loadMarket(), refreshWorkspace()]);
    await openOwnDetail(detail.id);
    toast(state.publishListing ? "商品已更新" : "商品已发布到公开市场", "success");
  } catch (error) {
    toast(error.message, "error");
  } finally {
    setButtonBusy(elements.publishSubmitButton, false, state.publishListing ? "更新商品" : "发布商品");
  }
}

function openIntentDialog() {
  if (!state.activeDetail || state.activeScene !== "market") {
    toast("请先打开一个公开商品", "error");
    return;
  }

  elements.intentListingTitle.textContent = state.activeDetail.title || "未命名商品";
  elements.intentForm.dataset.listingId = String(state.activeDetail.id);
  elements.intentForm.reset();
  showIntentDialog();
}

async function handleIntentSubmit(event) {
  event.preventDefault();

  const listingId = Number(elements.intentForm.dataset.listingId);
  if (!Number.isFinite(listingId)) {
    toast("缺少商品信息", "error");
    return;
  }

  setButtonBusy(elements.intentSubmitButton, true, "提交中...");

  try {
    await request("/api/listing/intent", {
      method: "POST",
      skipAuth: true,
      body: {
        listingId,
        buyerName: elements.intentBuyerName.value.trim(),
        buyerEmail: elements.intentBuyerEmail.value.trim(),
        buyerOrg: elements.intentBuyerOrg.value.trim(),
        useCase: elements.intentUseCase.value.trim(),
        message: elements.intentMessage.value.trim(),
      },
    });

    closeIntentDialog();
    await Promise.all([loadMarket(), openMarketDetail(listingId)]);
    toast("采购意向已提交，平台会尽快跟进", "success");
  } catch (error) {
    toast(error.message, "error");
  } finally {
    setButtonBusy(elements.intentSubmitButton, false, "提交采购意向");
  }
}

function getSelectedConversations() {
  return state.myConversations.filter((item) => state.selectedConversationIds.has(String(item.id)));
}

function showDetailDialog() {
  if (!elements.detailDialog.open) {
    elements.detailDialog.showModal();
  }
}

function closeDetailDialog() {
  if (elements.detailDialog.open) {
    elements.detailDialog.close();
  }
}

function showExportDialog() {
  if (!elements.exportDialog.open) {
    elements.exportDialog.showModal();
  }
}

function closeExportDialog() {
  if (elements.exportDialog.open) {
    elements.exportDialog.close();
  }
}

function showPublishDialog() {
  if (!elements.publishDialog.open) {
    elements.publishDialog.showModal();
  }
}

function closePublishDialog() {
  if (elements.publishDialog.open) {
    elements.publishDialog.close();
  }
  elements.publishForm.reset();
  state.publishConversation = null;
  state.publishListing = null;
}

function showIntentDialog() {
  if (!elements.intentDialog.open) {
    elements.intentDialog.showModal();
  }
}

function closeIntentDialog() {
  if (elements.intentDialog.open) {
    elements.intentDialog.close();
  }
  elements.intentForm.reset();
  delete elements.intentForm.dataset.listingId;
}

async function request(path, options = {}) {
  const url = `${state.apiBaseUrl.replace(/\/$/, "")}${path}`;
  const headers = new Headers(options.headers || {});
  let body = options.body;

  if (body && !(body instanceof FormData)) {
    headers.set("Content-Type", "application/json");
    body = JSON.stringify(body);
  }

  if (!options.skipAuth && state.token) {
    headers.set("Authorization", `Bearer ${state.token}`);
  }

  let response;
  try {
    response = await fetch(url, {
      method: options.method || "GET",
      headers,
      body,
    });
  } catch (error) {
    throw new Error("无法连接后端，请确认服务已经启动");
  }

  let payload = null;
  try {
    payload = await response.json();
  } catch (error) {
    payload = null;
  }

  if (!response.ok) {
    if (response.status === 401) {
      throw new Error(options.skipAuth ? "公开接口返回 401，请确认后端已重启到最新版本" : "登录状态已失效，请重新登录");
    }
    throw new Error(payload?.message || `请求失败（${response.status}）`);
  }

  if (!payload || payload.code !== 200) {
    throw new Error(payload?.message || "接口返回异常");
  }

  return payload.data;
}

async function requestFile(path, options = {}) {
  const url = `${state.apiBaseUrl.replace(/\/$/, "")}${path}`;
  const headers = new Headers(options.headers || {});
  let body = options.body;

  if (body && !(body instanceof FormData)) {
    headers.set("Content-Type", "application/json");
    body = JSON.stringify(body);
  }

  if (!options.skipAuth && state.token) {
    headers.set("Authorization", `Bearer ${state.token}`);
  }

  let response;
  try {
    response = await fetch(url, {
      method: options.method || "GET",
      headers,
      body,
    });
  } catch (error) {
    throw new Error("无法连接后端，请确认服务已经启动");
  }

  if (!response.ok) {
    const fallbackResponse = response.clone();
    let errorMessage = `请求失败（${response.status}）`;

    try {
      const payload = await response.json();
      errorMessage = payload?.message || errorMessage;
    } catch (error) {
      const text = await fallbackResponse.text();
      if (text) {
        errorMessage = text;
      }
    }

    if (response.status === 401) {
      throw new Error(options.skipAuth ? "公开接口返回 401，请确认后端已重启到最新版本" : "登录状态已失效，请重新登录");
    }

    throw new Error(errorMessage);
  }

  return {
    blob: await response.blob(),
    filename: extractFilename(response.headers.get("Content-Disposition")),
  };
}

function extractFilename(contentDisposition) {
  if (!contentDisposition) {
    return `aitalkingtrade-${Date.now()}.jsonl`;
  }

  const utf8Match = contentDisposition.match(/filename\*=UTF-8''([^;]+)/i);
  if (utf8Match?.[1]) {
    return decodeURIComponent(utf8Match[1]);
  }

  const basicMatch = contentDisposition.match(/filename="?([^"]+)"?/i);
  if (basicMatch?.[1]) {
    return basicMatch[1];
  }

  return `aitalkingtrade-${Date.now()}.jsonl`;
}

function downloadBlob(blob, filename) {
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = filename;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(url);
}

function toast(message, type = "info") {
  const item = document.createElement("div");
  item.className = `toast toast-${type}`;
  item.textContent = message;
  elements.toastContainer.appendChild(item);

  window.setTimeout(() => {
    item.remove();
  }, 3200);
}

function setButtonBusy(button, busy, text) {
  if (!button) {
    return;
  }

  if (!button.dataset.originalText) {
    button.dataset.originalText = button.textContent || "";
  }

  button.disabled = busy;
  button.textContent = busy ? text : button.dataset.originalText;
}

function buildStatusChip(code, type) {
  const mapping =
    type === "valuation" ? valuationStatusMap : type === "listing" ? listingStatusMap : statusMap;
  const current = mapping[Number(code)] || { label: "未知状态", tone: "" };
  return `<span class="chip ${current.tone}">${current.label}</span>`;
}

function formatMoney(value) {
  const number = Number(value);
  if (!Number.isFinite(number)) {
    return "--";
  }
  return `¥${number.toFixed(2)}`;
}

function formatDate(value) {
  if (!value) {
    return "时间未知";
  }

  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return String(value);
  }

  return new Intl.DateTimeFormat("zh-CN", {
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
    hour: "2-digit",
    minute: "2-digit",
  }).format(date);
}

function getAveragePrice(items) {
  const prices = items
    .map((item) => Number(item?.askPrice))
    .filter((value) => Number.isFinite(value));

  if (!prices.length) {
    return null;
  }

  return prices.reduce((sum, value) => sum + value, 0) / prices.length;
}

function formatPercent(value) {
  const number = Number(value);
  if (!Number.isFinite(number)) {
    return "--";
  }
  return `${Math.round(number * 100)}%`;
}

function canPublishConversation(detail) {
  return Boolean(
    detail &&
      detail.valuation &&
      Number(detail.valuation.status) === 1 &&
      Number(detail.authorizedForSale) === 1 &&
      Number(detail.status) !== 3
  );
}

function getPublishActionLabel(detail) {
  return Number(detail?.status) === 2 ? "更新商品" : "发布商品";
}

function getUploadTypeLabel(code, fallback) {
  return uploadTypeMap[Number(code)] || fallback || "未知方式";
}

function formatBytes(size) {
  const value = Number(size);
  if (!Number.isFinite(value) || value <= 0) {
    return "0 B";
  }
  if (value < 1024) {
    return `${value} B`;
  }
  if (value < 1024 * 1024) {
    return `${(value / 1024).toFixed(1)} KB`;
  }
  return `${(value / (1024 * 1024)).toFixed(1)} MB`;
}

function normalizeBaseUrl(value) {
  const trimmed = String(value || "").trim();
  if (!trimmed) {
    return defaults.apiBaseUrl;
  }
  return trimmed.replace(/\/$/, "");
}

function isUnauthorizedMessage(message) {
  const text = String(message || "");
  return text.includes("登录状态已失效") || text.includes("登录已过期") || text.includes("请先登录");
}

function escapeHtml(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function buildLoadingCards(message) {
  return `
    <article class="empty-state">
      <h4>加载中</h4>
      <p>${escapeHtml(message)}</p>
    </article>
  `;
}

function buildLoadingBlock(message) {
  return `
    <article class="empty-state">
      <h4>同步中</h4>
      <p>${escapeHtml(message)}</p>
    </article>
  `;
}

function scrollToElement(element) {
  element?.scrollIntoView({ behavior: "smooth", block: "start" });
}

function initRevealMotion() {
  const revealTargets = [...document.querySelectorAll("[data-reveal]")];
  if (!revealTargets.length) {
    return;
  }

  if (!("IntersectionObserver" in window)) {
    revealTargets.forEach((target) => target.classList.add("is-visible"));
    return;
  }

  const observer = new IntersectionObserver(
    (entries) => {
      entries.forEach((entry) => {
        if (!entry.isIntersecting) {
          return;
        }
        entry.target.classList.add("is-visible");
        observer.unobserve(entry.target);
      });
    },
    {
      threshold: 0.18,
      rootMargin: "0px 0px -8% 0px",
    }
  );

  revealTargets.forEach((target, index) => {
    target.style.setProperty("--reveal-delay", `${Math.min(index * 70, 280)}ms`);
    observer.observe(target);
  });
}

function initCodeRain() {
  const canvas = document.getElementById("code-rain");
  if (!canvas) return;

  const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  const ctx = canvas.getContext("2d");

  const charset = "01アイウエオカキクケコサシスセソタチツテトナニヌネノハヒフヘホ{}[]()<>/\\|:;.,+-*=&#@$".split("");
  const fontSize = 13;
  const lineHeight = 18;
  const charWidth = 10;
  let dpr = Math.min(window.devicePixelRatio || 1, 2);
  let cols = 0;
  let rows = 0;
  let grid = [];
  let opacityGrid = [];

  function pickChar() {
    return charset[(Math.random() * charset.length) | 0];
  }

  function pickOpacity() {
    const r = Math.random();
    if (r < 0.012) return 0.38;
    if (r < 0.06) return 0.16;
    return 0.06;
  }

  function resize() {
    dpr = Math.min(window.devicePixelRatio || 1, 2);
    const w = window.innerWidth;
    const h = window.innerHeight;
    canvas.width = Math.floor(w * dpr);
    canvas.height = Math.floor(h * dpr);
    canvas.style.width = w + "px";
    canvas.style.height = h + "px";
    ctx.setTransform(1, 0, 0, 1, 0, 0);
    ctx.scale(dpr, dpr);
    cols = Math.ceil(w / charWidth) + 1;
    rows = Math.ceil(h / lineHeight) + 1;
    grid = new Array(cols * rows);
    opacityGrid = new Array(cols * rows);
    for (let i = 0; i < grid.length; i++) {
      grid[i] = pickChar();
      opacityGrid[i] = pickOpacity();
    }
    paintAll();
  }

  function paintAll() {
    const w = window.innerWidth;
    const h = window.innerHeight;
    ctx.fillStyle = "#000";
    ctx.fillRect(0, 0, w, h);
    ctx.font = `${fontSize}px "IBM Plex Mono", "JetBrains Mono", "Cascadia Code", "Consolas", monospace`;
    ctx.textBaseline = "top";
    for (let r = 0; r < rows; r++) {
      for (let c = 0; c < cols; c++) {
        const idx = r * cols + c;
        ctx.fillStyle = `rgba(255,255,255,${opacityGrid[idx]})`;
        ctx.fillText(grid[idx], c * charWidth, r * lineHeight);
      }
    }
  }

  function tick() {
    if (document.body.dataset.view && document.body.dataset.view !== "home") {
      setTimeout(tick, 800);
      return;
    }
    const total = cols * rows;
    if (!total) {
      requestAnimationFrame(tick);
      return;
    }
    const glitches = Math.max(12, Math.floor(total * 0.006));
    for (let i = 0; i < glitches; i++) {
      const idx = (Math.random() * total) | 0;
      const c = idx % cols;
      const r = (idx / cols) | 0;
      const x = c * charWidth;
      const y = r * lineHeight;

      ctx.fillStyle = "#000";
      ctx.fillRect(x, y, charWidth + 1, lineHeight);

      const ch = pickChar();
      const op = pickOpacity();
      grid[idx] = ch;
      opacityGrid[idx] = op;
      ctx.fillStyle = `rgba(255,255,255,${op})`;
      ctx.font = `${fontSize}px "IBM Plex Mono", "JetBrains Mono", "Cascadia Code", "Consolas", monospace`;
      ctx.textBaseline = "top";
      ctx.fillText(ch, x, y);
    }
    requestAnimationFrame(tick);
  }

  resize();
  window.addEventListener("resize", () => {
    clearTimeout(resize._timer);
    resize._timer = setTimeout(resize, 120);
  });

  if (!reduceMotion) {
    requestAnimationFrame(tick);
  }
}

function initHeroSearch() {
  const form = document.getElementById("hero-search-form");
  const input = document.getElementById("hero-search-input");
  if (!form || !input) return;

  form.addEventListener("submit", (event) => {
    event.preventDefault();
    const keyword = input.value.trim();
    setView("market");
    if (elements.marketSearch) {
      elements.marketSearch.value = keyword;
      applyMarketFilter();
      elements.marketSearch.focus();
    }
  });
}
