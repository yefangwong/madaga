# Madaga — Cornelius Service Platform (CSP) & HR@IS

[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)
[![Java](https://img.shields.io/badge/Java-17%2B-orange.svg)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.1-brightgreen.svg)](https://spring.io/projects/spring-boot)

**Madaga** is the open-source reference implementation of the **Cornelius Service Platform (CSP)** and its enterprise portal **HR@IS (Human Resource AI Information System)** — combining Clean-Room Java architecture, Zero-ERD-Leakage Text-to-SQL, deterministic BI report management, and telecom-grade AI compute resource management.

> Looking for the original **June 2012 Cornelius Architecture Roadmap** and project history? Visit the [Madaga Wiki](https://github.com/yefangwong/madaga/wiki/Home).

---

## Key Capabilities

- **Cornelius Clean-Room Business Layer (Zero-Spring Pollution)**
  - Outer Spring Facade (`Controller` ➔ Stateless `Facade`) isolates HTTP, Security, and `@Transactional`.
  - Core business logic units (`BaseBL`) are **100% pure Java POJOs** using standard open-source abstractions: `DataPipeline`, `UnitOfWork`, `TxSubmitter`, `ISqlExecutor`, and `AppError` / `AppErrors`.
  - Millisecond-level pure **JUnit 5** unit tests (no `@SpringBootTest` in BL tests) and Alibaba P3C static code checks.
- **Determinism & Security First · Utility-Grade AI Compute (`ARCH-004`)**
  - AI compute is treated like tap water — plumbed via standard SPIs, metered, guarded, and available on demand, while **determinism and security always come first**.
  - Runs 100% deterministically on developer laptops (e.g., MacBook Pro) with **standby-by-default compute** (`AI Master Switch = OFF`, primary route = `NONE`) — zero idle local model loading and zero unintended external LLM API calls until opened on demand.
  - **System Management ➔ Compute Management** (`/manage/compute/*`) implements eTOM RM&O Community MVP: Resource Inventory, 24h QoS Monitor, Faults & Manual Routing, and Usage & Quota Mediation over extensible SPIs (`IComputeResourceAdapter`, `IComputeRoutingPolicy`).
- **Zero-ERD-Leakage Semantic Engine & Report Management (`ARCH-001` ~ `ARCH-003`)**
  - **Dual-Layer MDL**: Physical database schemas remain strictly on-premise; only sanitized Logical MDL is exposed for optional AI reasoning, compiled back locally via `NLP2SQLCompiler` and guarded by `LLM-SQL-Guard`.
  - **Report Management** (`/manage/report/builder`): Zero-SQL visual report builder with shuttle column selection, structured filters, and Excel preview approval.
  - **System Settings** (`/manage/semantic/workbench`, `/manage/semantic/ontology`): Unified tabbed UI for **Data Source & Field Definitions** and **Domain Semantic Dictionary (Ontology & 2D Word Embedding)**.
- **CorneliusUI Design System (`ADR-001`)**
  - Framework-agnostic Web Components and Apple HIG-inspired micro-interactions (`cui-*` / `--cui-*`).

---

## Quick Start

### Prerequisites
- **JDK 17+** (`JAVA_HOME` pointing to JDK 17 or newer)
- **Maven 3.8+** (or bundled `mvn`)

### Run HR@IS Portal (`dev` profile)

```bash
./run_portal.sh
```

Once started:
- **Portal Sign-In**: `http://localhost:8080/auth/signUp`
- **Dev-only Admin Swagger UI**: `http://localhost:8080/swagger-ui.html` (admin login required; automatically disabled outside `dev` profile)

### Run Pure JUnit 5 Tests

```bash
mvn -f csp/csp-portal-web/pom.xml test -Dskip.npm -DdependencyCheck.skip=true -Dproguard.skip=true
```

---

## Documentation

| Document | Description |
| :--- | :--- |
| [Madaga Wiki](https://github.com/yefangwong/madaga/wiki/Home) | Project overview, 2012–2026 architecture evolution & roadmap |
| [ADR-001-CorneliusUI-Design-System.md](docs/ADR-001-CorneliusUI-Design-System.md) | CorneliusUI Web Components & Apple HIG design decisions |
| [ARCH-001-NL2SQL-Compiler-Philosophy.md](docs/ARCH-001-NL2SQL-Compiler-Philosophy.md) | Deterministic NL2SQL compiler design philosophy |
| [ARCH-002-NL2SQL-RSI-Tree.md](docs/ARCH-002-NL2SQL-RSI-Tree.md) | RSI tree intermediate representation |
| [ARCH-003-Text2SQL-Zero-ERD-Semantic-Workbench.md](docs/ARCH-003-Text2SQL-Zero-ERD-Semantic-Workbench.md) | Dual-Layer MDL & Zero-ERD-Leakage semantic architecture |
| [ARCH-004-AI-Compute-Resource-Management-Portal.md](docs/ARCH-004-AI-Compute-Resource-Management-Portal.md) | eTOM RM&O AI compute management & Determinism-First Utility Compute |
| [TESTING_GUIDE.md](docs/TESTING_GUIDE.md) | Pure JUnit 5 testing and coverage standards |

---

## Author

**Mark Wong (yefangwong)**

---

## Citation

If you use this architecture or find this work helpful, please cite the following thesis:

**Plain Text:**
Wong, Y. F. (2023). *自然語言轉資料庫查詢語言合成器 (Text to SQL Synthesizer)* [Master's thesis, Tamkang University]. DOI: 10.6846/tku202300657

**BibTeX:**
```bibtex
@mastersthesis{wong2023text2sql,
  title={自然語言轉資料庫查詢語言合成器 (Text to SQL Synthesizer)},
  author={Wong, Ye-Fang},
  school={Tamkang University},
  year={2023},
  type={Master's Thesis},
  doi={10.6846/tku202300657},
  url={https://hdl.handle.net/11296/v4w5an}
}
```
