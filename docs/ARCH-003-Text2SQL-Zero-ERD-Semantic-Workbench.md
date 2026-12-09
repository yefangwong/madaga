# ARCH-003: Text-to-SQL 企業語意萃取工作台（Zero-ERD-Leakage + Dual-Layer MDL 架構規格書）

## 1. 核心理念與安全目標 (Zero-ERD-Leakage)

企業導入雲端 LLM 進行 Text-to-SQL 時，最大的資安阻礙在於**資料庫 Schema / ERD（真實資料表名稱、欄位名稱、主外鍵關聯與商業公式）外流風險**。

**Cornelius Text-to-SQL** 結合 **WrenAI MDL（Modeling Definition Language）** 語意層標準與自研 **`NLP2SQLCompiler`**，採用「**雙層隔離 MDL（Dual-Layer MDL）+ `NLP2SQLCompiler` 內封裝 `Wren Core`**」架構：

- **對外單一入口**：所有自然語言編譯與安全驗證統一經由 `NLP2SQLCompiler`，上層應用不直接耦合 `Wren Core`。
- **前包後守（Compiler Pipeline）**：形成「**脫敏反查與 RBAC 注入 ➔ `NLP2SQL Compiler`（底層封裝 `Wren Core`）展開 Physical MDL 與跨 DB 方言編譯 ➔ `LLM-SQL-Guard` 物理 SQL 終檢**」的完整安全閉環。

```mermaid
flowchart LR
    subgraph OnPrem["🔒 企業地端環境 (On-Premise)"]
        DB[("企業資料庫\n(MySQL / PG / SQLite / Oracle)")]
        EXT["1. 連線與 Table 勾選\n地端 Metadata 萃取器"]
        PMDL[("地端 Physical MDL\ntableReference / expression\nrelationships.condition\n(永不離境)")]
        LMDL[("脫敏 Logical MDL\n僅含抽象 Model / 業務語意\n與邏輯關聯 (無實體 ERD)")]

        subgraph Compiler["NLP2SQL Compiler (地端統一編譯入口，內封裝 Wren Core)"]
            PRE["1. 脫敏反查\nAST 白名單檢核 + RBAC RLS"]
            EXPAND["2. NLP2SQL Compiler 展開 Physical MDL\n(內封裝 Wren Core：JOIN / Metrics / 方言轉譯)"]
            GUARD["3. LLM-SQL-Guard 終檢\n唯讀 / 白名單 / 防注入"]
            PRE --> EXPAND --> GUARD
        end
    end

    subgraph Cloud["☁️ 雲端 AI 推理層"]
        LLM["Cloud LLM\n(僅見 Logical MDL)"]
    end

    DB --> EXT
    EXT --> PMDL
    EXT --> LMDL
    LMDL -->|"2. 僅送出問題 + Logical MDL"| LLM
    LLM -->|"3. 回傳匿名 Logical SQL"| PRE
    PMDL --> EXPAND
    GUARD -->|"4. 驗證通過之真實 SQL"| DB
```

---

## 2. 雙層 MDL（Dual-Layer MDL）隔離設計

| 層級 | 存放位置 | 包含內容 | 禁止包含 |
| :--- | :--- | :--- | :--- |
| **Logical MDL** | 可送雲端 AI / RAG | 抽象模型代碼（`M01`）、業務名稱與欄位語意、邏輯關聯類型（`MANY_TO_ONE`）、指標語意 | 真實 `tableReference`、真實欄位名、物理外鍵 `condition`、商業底層 SQL 公式 |
| **Physical MDL** | 嚴格鎖定企業地端 | 完整 Wren MDL 定義：`tableReference`、真實欄位 `expression`、`relationships.condition`、`metrics`、`views` | 永不傳送至任何外部雲端服務 |

---

## 3. 四步驟 Wireframe 互動規格

對應後台頁面路由：`GET /manage/semantic/workbench`（限系統管理員存取，套用 CorneliusUI 設計系統）。

1. **Step 1 — 資料庫連線管理（On-Premise Connector）**
   - 建立與測試地端企業資料庫連線，密碼統一透過 `EncryptUtil` 加密儲存，前端絕不回顯明碼。
2. **Step 2 — Table 勾選與地端語意萃取（Table Selector & Local Extractor）**
   - 掃描資料庫 Tables / Views，由管理員勾選最小授權範圍，於地端同時生成 **Logical MDL** 與 **Physical MDL**。
3. **Step 3 — Dual-Layer MDL 對照與語意校正**
   - 左欄檢視並校正 **Logical MDL（雲端 AI 可見）**；右欄檢視 **Physical MDL（地端 `NLP2SQL Compiler` 專用，含真實 `tableReference` 與 `relationships`）**。
4. **Step 4 — 零外流推理沙盒（`NLP2SQL Compiler` + `LLM-SQL-Guard`）**
   - 三階段透明化呈現：
     1. 送往雲端 AI 的脫敏 **Logical MDL Payload**。
     2. 雲端 AI 回傳的 **匿名 Logical SQL**。
     3. **脫敏反查 ➔ `NLP2SQL Compiler` 展開 Physical MDL ➔ `LLM-SQL-Guard` 終檢**後的最終真實 SQL。

---

## 4. 未來後端 RESTful API 契約規劃

所有 API 統一置於 `/api/v1/semantic` 下，受 Spring Security 管理員與細粒度 RBAC 權限保護，並於 `dev` 環境自動收錄至 OpenAPI 3 / Swagger UI：

| 領域 | HTTP Method & URI | 用途說明 |
| :--- | :--- | :--- |
| 資料源管理 | `GET /api/v1/semantic/datasources` | 取得已設定之資料源清單（不回傳密碼） |
| 資料源管理 | `POST /api/v1/semantic/datasources` | 新增資料源（密碼經 `EncryptUtil` 加密） |
| 資料源管理 | `PUT /api/v1/semantic/datasources/{id}` | 更新資料源設定 |
| 資料源管理 | `DELETE /api/v1/semantic/datasources/{id}` | 刪除資料源與關聯 MDL |
| 連線測試 | `POST /api/v1/semantic/datasources/{id}/test` | 測試地端資料庫連線可用性 |
| Table 掃描 | `GET /api/v1/semantic/datasources/{id}/tables` | 讀取資料庫 Schema 與 Table/Column 清單 |
| MDL 萃取 | `POST /api/v1/semantic/datasources/{id}/extract` | 依勾選的 `tableNames` 於地端產出 Logical MDL 與 Physical MDL |
| 語意校正 | `PUT /api/v1/semantic/mdl/{modelCode}` | 更新 Logical MDL 模型與欄位之企業業務語意 |
| 安全推理 | `POST /api/v1/semantic/infer` | 經 `NLP2SQL Compiler` 展開 Physical MDL 與初次 `LLM-SQL-Guard` 終檢（暫不打 DB） |
| 人工確認執行 | `POST /api/v1/semantic/execute` | 接收人工確認或 ✏️ 編輯後的 SQL，經二次 `LLM-SQL-Guard` 複檢後唯讀執行查詢 |
