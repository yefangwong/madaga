# 🧪 Madaga (Cornelius CSP) 本地開發與測試技術指南

> **用途**：供日常開發、功能回歸測試與手動介面驗證快速查找啟動指令、測試帳號與資料庫配置。  
> **最後更新**：2026-12-06  
> **安全聲明**：本文件僅記錄**本地開發／測試環境預設種子帳號**，嚴禁將本頁帳密或任何真實環境憑證用於生產環境（Production）。

---

## 1. 本地啟動與自動化測試指令

### 1.1 啟動 `csp-portal-web` 本地開發伺服器
於專案根目錄（`madaga/`）執行：
```bash
./run_portal.sh
```
實際執行流程：
1. 先行安裝各子模組至本地 Maven 倉庫（跳過測試與混淆）。
2. 設定 `MADAGA_HOME=$(pwd)` 並進入 `csp/csp-portal-web` 執行 `mvn spring-boot:run -Dspring-boot.run.jvmArguments="-Dmadaga.home=$MADAGA_HOME"`。

### 1.2 執行全模組單元測試與回歸驗證
```bash
# 全模組（17 個模組）編譯與單元測試（含前端 Vite 構建）
mvn -f csp/pom.xml clean test

# 完整建置與測試（對應根目錄腳本）
./build_and_test.sh
```

---

## 2. 本地測試用預設登入帳密

### A. SQLite 本地測試環境（預設 `dhf.sqlite`，BCrypt 加密）
來源：`rbac_sqlite.sql` 與專案內建測試資料庫 `dhf.sqlite`。

| 角色 | 測試帳號 | 預設密碼 | 權限代碼 (Permissions) | 預期存取範圍 |
| :--- | :--- | :--- | :--- | :--- |
| **系統管理員** | `admin@madaga.com` | `password123` | `system:management`, `sys:user:management`, `sys:user:info` | 完整後台 `/dashboard/index` 與系統管理 |
| **測試人員** | `test@madaga.com` | `password123` | `sys:user:info` | 僅限使用者資訊讀取（無管理權限） |
| **訪客帳號** | `guest@madaga.com` | `password123` | *無權限 (Empty)* | 用於驗證受保護端點 `HTTP 403` 攔截 |

### B. MySQL 本地開發環境（源自 `mysql_csp.sql`，SHA-256 + Salt）
| 角色 | 測試帳號 | 預設密碼 | 備註 |
| :--- | :--- | :--- | :--- |
| **系統管理員** | `admin` | `123456` | Salt: `666` |
| **測試人員** | `test` | `123456` | 一般測試角色 |

> ⚠️ **密碼重置規範**：若需手動更新 SQLite / Spring Security 測試密碼，嚴禁直接寫入明文，必須使用 `BCryptPasswordEncoder`（強度 10）產生雜湊值後寫入 `sys_user.password`。

---

## 3. 資料庫連線配置

### A. SQLite 本地測試版（`db.properties`）
```properties
jdbc:sqlite:${madaga.home}/csp/csp-domain-jpa/src/main/resources/database/dhf/dhf.sqlite
```

### B. MySQL 開發版（`application-dev.yml`）
為遵守 Gitleaks 憑證安全門禁，本文件不紀錄明文資料庫密碼，請於本地環境變數或未納入版控之本地配置中注入：
```bash
export CSP_DB_URL="jdbc:mysql://localhost:3306/csp"
export CSP_DB_USERNAME="<your_local_db_user>"
export CSP_DB_PASSWORD="<your_local_db_password>"
```
*(個人本地開發環境密碼請查閱私有知識庫 `Projects/startup/madaga/default_credentials.md`。)*

---

## 4. 常見手動測試檢核點

1. **登入與導向驗證**：
   - 訪問 `/login`，使用 `admin@madaga.com` / `password123` 登入，確認成功導向 `/dashboard/index`。
2. **RBAC 權限邊界驗證（403 攔截）**：
   - 使用 `test@madaga.com` 或 `guest@madaga.com` 嘗試存取管理端點，確認被 Spring Security 攔截並回傳 `403 Access Denied`。
3. **已知環境差異備忘（Local vs. Fly.io）**：
   - 若遠端容器出現非管理員登入後於 `/dashboard/index` 觸發 403，優先排查：
     1. Docker Image 打包的 `dhf.sqlite` 是否與最新 `rbac_sqlite.sql` 權限表同步；
     2. 首頁 Thymeleaf 模板或初始 Ajax 是否呼叫了高權限 API（如 `/sysUser/info/{id}`）。

---

## 5. 相關技術文件
- [ADR-001-CorneliusUI-Design-System.md](./ADR-001-CorneliusUI-Design-System.md) — CorneliusUI 設計系統與微交互決策
- [ARCH-001-NL2SQL-Compiler-Philosophy.md](./ARCH-001-NL2SQL-Compiler-Philosophy.md) — NL2SQL 編譯器架構哲學
- [ARCH-002-NL2SQL-RSI-Tree.md](./ARCH-002-NL2SQL-RSI-Tree.md) — NL2SQL 探索決策樹
