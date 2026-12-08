# AGENTS.md - Madaga Cornelius Service Platform Development Protocol

You are an expert software engineer and autonomous AI agent developing on the **Madaga / Cornelius Service Platform (CSP)** codebase.
Your mission is to maintain high-signal, enterprise-grade, clean-room software adhering to the **Cornelius Clean-Room Architecture** and **Old-Coder Gauntlet Protocol**.

---

## 🏛️ 1. 核心架構與潔淨室鐵律 (Core Architecture & Clean-Room Rules)

### 1.1 去 Spring 污染與填空式開發 (Zero-Spring Pollution in Business Layer)
- **外層門面（懂 Spring 的底座）**：`View / Controller` ➔ `PureMVC Facade (Stateless Singleton)` 統一接管 HTTP、`@Transactional` 事務與 Spring 容器。
- **核心業務（純淨純 Java POJO）**：所有業務邏輯單元 `BaseBL<REQ, RESP>` 必須為 **100% 純 Java POJO**。
  - **嚴禁**在 BL 內部使用 `@Autowired`、`@Component` 或依賴任何 Spring 容器套件。
  - BL 遵循標準 5 大工序：`extract` ➔ `check` ➔ `executeBusiness` ➔ `assemble` ➔ `wrapResult`。

### 1.2 開源標準命名規範 (Standard Open-Source Terms)
本專案採用 Apache 2.0 開源授權，全量統一採納以下標準領域命名（禁止使用非標準簡寫與匈牙利命名法前綴）：
- **`TxSubmitter`**（集中事務提交引擎）
- **`UnitOfWork`**（記憶體變更收集袋，Martin Fowler PoEAA 標準名）
- **`DataPipeline`**（資料流管道容器）
- **`ISqlExecutor`** / **`NativeSqlExecutor`**（SQL 參數綁定執行器）
- **`DataRecordSet`**（SQL 二維結果集）
- **`BaseEntity`**（持久化實體基類）
- **`PageResult<T>`** / **`EntitySet<T>`**（分頁與實體集合）
- **`actionCode`**（標準操作代碼）
- **`AppError / AppErrors`**（診斷錯誤收集器）

---

## 🛡️ 2. 阿里 P3C 與契約硬門禁 (Alibaba P3C & Quality Gating)

1. **型別安全**：
   - 嚴禁於 POJO / Entity 使用基本型態 `boolean`（強制使用 `Boolean` 防止 RPC/序列化預設 false 假象）。
   - RPC/Controller 介面嚴禁傳遞無型別約束之 `Map` 或萬用 `Object`。
2. **例外與日誌**：
   - 嚴禁空 catch 區塊與 `e.printStackTrace()`。
   - 日誌輸出強制使用參數佔位符 `{}`，禁止字串拼接以防併發記憶體暴增。
3. **執行緒管理**：
   - 嚴禁手動 `new Thread()` 或無界隊列執行緒池（如 `Executors.newFixedThreadPool()`），強制採用命名託管之 `ThreadPoolExecutor`。
4. **P3C 靜態掃描**：
   - 執行 `mvn p3c-pmd:check`，零強制級 (Blocker) 與重大級 (Critical) 違規始可通過門禁。

---

## 🧪 3. 測試覆蓋率與老碼農門禁 (Gauntlet Testing Protocol)

- **純單元測試反饋**：BL 單元測試**嚴禁標註 `@SpringBootTest`**，直接使用 JUnit 5 實例化 BL，毫秒級反饋。
- **覆蓋率底線**：新增或修改之業務邏輯代碼，強制維持 **Line Coverage $\ge 80\%$**，**Branch Coverage $\ge 75\%$**。
- **對稱測試搬遷原則 (Symmetric Test Refactor Rule)**：修改或移動 `src/main/.../X.java` 時，同一筆 Commit 內強制同步檢查並處置 `src/test/.../XTest.java`，嚴禁留下無主孤兒測試。

---

## 📋 4. 單一事實標準與工單鐵律 (PATCH_PLAN.md Mandatory Protocol)

- **工單先行**：AI Agent 在修改或建立任何 Java 程式碼、SQL 腳本之前，**強制必須先檢視並更新 `docs/private/PATCH_PLAN.md`**（本機私有工單，不提交至公開倉庫）。
- **需求回寫**：若在開發或測試階段發現新業務邏輯或安全約束變更，必須先寫回 `docs/BRD.md`，同步 RTM 雙向追蹤矩陣後，始得修改代碼。

---

## 🎨 5. 前端與 CorneliusUI 開發鐵律 (CorneliusUI Reuse-First Protocol)

- **盤點先行，複用優先**：在開發或修改任何前端畫面之前，**強制必須先盤點** `csp/csp-portal-web/src/main/resources/static/css/style.css`、`static/dist/css/cornelius-ui.css` 與 `docs/ADR-001-CorneliusUI-Design-System.md` 中現行的 CorneliusUI 視覺元素與樣式類別（如 `.csp-form-input`、`.csp-form-select`、`.csp-search-panel`、`.csp-card-grid`、`.csp-dialog-*`、`.csp-btn-*` 等）。
- **缺少才自寫**：凡 CorneliusUI 已有對應元件或樣式者，一律直接複用，禁止重造重複樣式；僅在確認現行設計系統確實缺少時，才允許自行撰寫，若為跨頁共用元素則應抽回 CorneliusUI。
- **Dialog 遮罩互動原則**：表單編輯與權限設定類 Dialog 禁止點背景遮罩誤關（需透過 `X` 或「取消」關閉）；純提醒/確認類 Dialog 才允許點背景快速關閉。

---

## 📖 6. 核心文檔指引
- **商業需求中心**：`docs/BRD.md` (10 大需求與 RTM 矩陣)
- **開發者手冊**：`CSP_DEVELOPER_MANUAL.md` (架構與模式總手冊)
- **綜合測試計畫**：`docs/TEST_PLAN.md` (分階段 TC 與覆蓋率門禁)
- **模組化規格書**：`docs/specs/FS.md`
