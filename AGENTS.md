# AGENTS.md — bbr5 Project Guide

This file provides essential context for LLMs and AI agents working on the bbr5 codebase.

## Project Overview

**bbr5** (Brass Band Results 5) is a complete rewrite of [brassbandresults.co.uk](https://brassbandresults.co.uk) in Java, targeting Azure cloud deployment. It is a contest results record with crowdsourcing for information.

## Repository Structure

```
bbr5/
├── site/          # Main Spring Boot application
├── extract/       # Data extraction tool (separate Maven project)
├── static/        # Static frontend assets (CSS, JS, images, maps)
├── terraform/     # Azure Infrastructure as Code
├── postman/       # API testing collection
├── LICENSE
├── Logo.psd
└── README.md
```

## Technology Stack

### Core Framework
- **Spring Boot 3.5.16** (Java)
- **Maven** for build management (`pom.xml`, `mvnw` wrapper)
- **Docker** for containerization (`Dockerfile`, `docker-compose.yaml`)

### Spring Starters
- `spring-boot-starter-web` — REST controllers and web MVC
- `spring-boot-starter-data-jpa` — JPA/Hibernate ORM
- `spring-boot-starter-jdbc` — JDBC access
- `spring-boot-starter-security` — Authentication and authorization
- `spring-boot-starter-thymeleaf` — Server-side HTML templating
- `spring-boot-starter-validation` — Bean validation
- `spring-boot-starter-mail` — Email sending (SMTP)

### Key Libraries
- **Flyway** (`flyway-sqlserver`) — Database schema migrations
- **springdoc-openapi-ui** — API documentation (OpenAPI/Swagger UI)
- **Thymeleaf extras** — SpringSecurity6 integration, Java8Time, Layout dialect
- **mssql-jdbc** — Microsoft SQL Server driver
- **Caffeine** — In-memory caching
- **java-jwt** — JWT token handling
- **commonmark** — Markdown parsing
- **slugify** — URL slug generation
- **commons-lang3** — Java utilities

### Frontend
- **Thymeleaf** templates with layout dialect
- **Leaflet.js** — Mapping
- **Easy Markdown Editor** — Markdown visual editing
- Static assets (CSS, JS, images, flags, icons) served from Azure Storage

### Infrastructure (Azure)
- **Azure App Service** — Application hosting
- **Azure SQL Server** — Primary database (one per environment)
- **Azure Storage Account** — Static assets hosting
- **Azure Cosmos DB** — Used for specific data (see `cosmos.tf`)
- **Azure DNS** — Domain management
- **Terraform** — Infrastructure provisioning (12 `.tf` files)

## Main Application (`site/`)

### Package Structure (`uk.co.bbr`)

```
uk.co.bbr/
├── Bbr5Application.java        # Main entry point
├── CacheConfiguration.java     # Caching setup
├── LocaleConfiguration.java    # Internationalization
├── SecurityConfiguration.java  # Security rules
├── services/                   # Business logic layer
│   ├── bands/                  # Band management
│   ├── contests/               # Contest management
│   ├── email/                  # Email sending
│   ├── events/                 # Contest events
│   ├── feedback/               # User feedback
│   ├── framework/              # Shared service infrastructure
│   ├── groups/                 # Band groups
│   ├── lookup/                 # Lookup/reference data
│   ├── map/                    # Mapping services
│   ├── payments/               # Stripe payment processing
│   ├── people/                 # Person/member management
│   ├── performances/           # Performance records
│   ├── pieces/                 # Musical pieces
│   ├── regions/                # Geographic regions
│   ├── results/                # Contest results
│   ├── sections/               # Band sections
│   ├── security/               # Security services
│   ├── statistics/             # Statistics calculations
│   ├── tags/                   # Tagging system
│   ├── venues/                 # Venue management
│   └── years/                  # Year-based data
└── web/                        # Web controller layer
    ├── bands/, contests/, events/, ...   # Controllers mirror service domains
    ├── home/                   # Home page
    ├── search/                 # Search functionality
    ├── security/               # Auth/login controllers
    ├── signup/                 # Registration
    ├── profile/                # User profiles
    ├── payment/                # Payment processing
    ├── calendar/               # Event calendar
    ├── embed/                  # Embeddable widgets
    ├── GlobalModelAttribute.java
    ├── SessionKeys.java
    ├── Tools.java
    └── WebConfiguration.java
```

### Service Layer Pattern

Each service domain follows a consistent layered structure:

```
services/<domain>/
├── <Domain>Service.java        # Service interface
├── <Domain>ServiceImpl.java    # Service implementation
├── dao/                        # Data Access Objects
│   └── <Domain>Dao.java
├── dto/                        # Data Transfer Objects
│   └── <Domain>Dto.java
├── repo/                       # Spring Data JPA repositories
│   └── <Domain>Repository.java
├── sql/                        # Raw SQL queries (when needed)
│   ├── <Domain>Sql.java
│   └── dto/                    # SQL-specific DTOs
└── types/                      # Domain enums and converters
```

### Resources (`site/src/main/resources/`)

```
resources/
├── application.yml             # Main configuration
├── docker-application.yml      # Docker-specific overrides
├── db/
│   └── migration/              # Flyway migration scripts
├── templates/                  # Thymeleaf HTML templates
│   ├── layout.html             # Base layout
│   ├── layout-map.html         # Map layout
│   ├── layout-markdown.html    # Markdown layout
│   ├── bands/, contests/, ...  # Feature-specific templates
│   ├── navigation/             # Nav components
│   ├── components/             # Reusable components
│   ├── error/                  # Error pages
│   └── security/               # Auth pages
└── translations/
    └── messages.properties     # i18n messages
```

### Build & Run

- **Build**: `./mvnw clean package` (or `mvnw.cmd` on Windows)
- **Test**: `./mvnw test`
- **Run locally (Mac)**: `./run.sh`
- **Run locally (Windows)**: `run.bat`
- **Docker Compose**: `cd site && docker-compose up` (includes SQL Server)
- **Local DB**: Requires Azure SQL Edge Docker container with `MSSQL_SA_PASSWORD` set

## Data Extraction (`extract/`)

Separate Maven project for exporting contest event data to GitHub, providing an immutable change history.

- **Full Extract**: Complete data export
- **Recent Changes**: Weekly incremental export of changed records, committed to Git

Structure: `pom.xml`, `Dockerfile`, `src/`

## Static Assets (`static/`)

Frontend assets hosted on Azure Storage:
- `css2023/` — Stylesheets
- `js2023/` — JavaScript
- `images/`, `photos/` — Images
- `flags/`, `icons/` — Flag and icon assets
- `map/` — Map data
- `index.html` — Static site index

## Terraform (`terraform/`)

Azure Infrastructure as Code:
- `main.tf` — Root module
- `provider.tf` — Azure provider configuration
- `backend.tf` — Terraform state backend
- `variables.tf` — Input variables (including `environment`)
- `versions.tf` — Provider version constraints
- `db.tf` — SQL Server database
- `storage.tf` — Storage accounts
- `app-service.tf` — App Service
- `static-site.tf` — Static website hosting
- `dns.tf` — DNS records
- `cosmos.tf` — Cosmos DB

**Required environment variables**: `ARM_TENANT_ID`, `ARM_SUBSCRIPTION_ID`, `ARM_CLIENT_ID`, `ARM_CLIENT_SECRET`, `ARM_ACCESS_KEY`

## Postman (`postman/`)

- `bbr.postman_collection.json` — API test collection

## Environment Variables

The application requires these environment variables:

| Variable | Purpose |
|----------|---------|
| `BBR_DATABASE_URL` | SQL Server JDBC URL |
| `BBR_DATABASE_USERNAME` | Database username |
| `BBR_DATABASE_PASSWORD` | Database password |
| `BBR_SMTP_SERVER_HOST` | SMTP hostname (e.g., `smtp.sendgrid.net`) |
| `BBR_SMTP_SERVER_USERNAME` | SMTP username |
| `BBR_SMTP_SERVER_PASSWORD` | SMTP password |
| `BBR_STATIC_FILES_HOST` | Static files hostname |
| `BBR_WEB_SITE_PREFIX` | Website domain prefix |
| `BBR_STRIPE_PUBLIC_BUY_BUTTON` | Stripe buy button ID |
| `BBR_STRIPE_PUBLIC_PUBLISHABLE_KEY` | Stripe publishable key |
| `BBR_STRIPE_PRIVATE_API_KEY` | Stripe private API key |

## Key Conventions

1. **Layered Architecture**: Controllers (web) → Services → DAO/Repository → Database
2. **Naming**: Interfaces end with `Service`, implementations with `ServiceImpl`
3. **DTOs**: Used for data transfer between layers
4. **SQL**: Raw SQL in `sql/` subpackages for complex queries not suited for JPA
5. **Templates**: Thymeleaf with layout dialect, organized by feature
6. **Migrations**: Flyway for schema changes
7. **Security**: Role-based access (Public, Pro, Admin, Superuser)
8. **Testing**: Web integration tests organized by feature area

## Navigation Menu Rules

The top-level navigation menu (defined in `templates/layout.html`) follows these visibility rules based on user roles:

1. **Superuser-only items** (`sec:authorize="hasRole('BBR_SUPERUSER')"`): Only appear when a superuser is logged in. These are administrative features that should not be visible to other users.
2. **Admin-only items** (`sec:authorize="hasRole('BBR_ADMIN')"`): Only appear when an admin is logged in. These are management features restricted to administrators.
3. **Pro-only items** (`sec:authorize="isAuthenticated()"` with `[pro]` suffix): Visible to **any logged-in user**, but must include a `[pro]` suffix in the menu title to indicate it's a premium feature. This allows non-pro users to discover pro features and encourages upgrades. The actual access restriction is enforced at the service level.
4. **Public/Member items** (no `sec:authorize` or `sec:authorize="isAuthenticated()"`): Always visible, including for anonymous/public users.

**Scope**: These rules apply only to data page menu items in the top navigation bar. They do **not** apply to account management links (Sign In, Sign Out, Create Account, Profile), which follow their own visibility logic (anonymous vs authenticated).

**Implementation notes**:
- Use `sec:authorize` Thymeleaf attributes on menu items in `layout.html`
- For pro items, append ` [pro]` to the display text in the template (e.g., `th:text="#{menu.pieces.performance-counts} + ' [pro]'"`)
- The translation key should remain clean (without the suffix) so it can be reused elsewhere

## Checks
- Make sure that all database migrations work with both h2 and Azure SQL Server
- When changing code, add a unit test that matches existing patterns

## Azure SQL Server Migration Limitations
- Azure SQL Server does not allow ALTER TABLE (schema changes) and UPDATE (data changes) statements in the same Flyway migration. If a migration requires both adding/modifying columns and seeding data, split it into two separate migrations: one for the schema change (ALTER TABLE) and one for the data seeding (UPDATE).

## Useful Starting Points

- **New feature**: Add service domain in `services/`, controller in `web/`, templates in `templates/`
- **Database changes**: Add Flyway migration in `resources/db/migration/`
- **API testing**: Use Postman collection or `springdoc-openapi-ui` at `/swagger-ui`
- **Local development**: `cd site && docker-compose up` (includes SQL Server)
- **Infrastructure changes**: Modify Terraform files in `terraform/`
