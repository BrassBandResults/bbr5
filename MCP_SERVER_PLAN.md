# MCP Server Implementation Plan for bbr5

## Overview

This plan outlines the implementation of a Model Context Protocol (MCP) server for the bbr5 (Brass Band Results) application. The MCP server will expose bbr5's business capabilities as tools that AI assistants can discover and invoke, enabling natural language queries about brass band results, contests, performers, and statistics.

The MCP server will be implemented as a **standalone Azure Function** written in **C#**, providing direct access to **Azure AI Foundation** tools. This architecture segregates AI workload from the main application and enables tight integration with Azure's AI services.

## Architecture

### Approach: Azure Functions + Azure AI Foundation

The MCP server will be built as an independent **Azure Function** (C# isolated worker model) that:

- Connects directly to the bbr5 Azure SQL database for data access
- Uses **Azure AI Foundation** for LLM orchestration (no external providers)
- Implements time-limited API keys for authentication
- Tracks per-user usage with configurable quotas
- Runs independently of the main Spring Boot application, segregating AI workload

### Benefits of This Approach

- **Load segregation:** AI processing doesn't impact the main web application
- **Azure AI integration:** Direct access to Azure AI Foundation tools and services
- **Independent scaling:** Scale MCP/AI workload separately from the web app
- **Cost control:** Pay-per-execution Azure Functions with usage quotas
- **Simplified auth:** API key validation without coupling to Spring Security

### Component Structure

```
mcp-server/
├── BbrMcpServer.csproj           # Azure Functions project
├── host.json                     # Azure Functions host configuration
├── local.settings.json           # Local development settings
├── appsettings.json              # Application configuration
├── Functions/
│   ├── McpHttpTrigger.cs         # HTTP trigger for MCP protocol
│   ├── BandTools.cs              # MCP tools wrapping band queries
│   ├── ContestTools.cs           # MCP tools wrapping contest queries
│   ├── EventTools.cs             # MCP tools wrapping event queries
│   ├── ResultTools.cs            # MCP tools wrapping result queries
│   ├── PersonTools.cs            # MCP tools wrapping person queries
│   ├── PieceTools.cs             # MCP tools wrapping piece queries
│   ├── StatisticsTools.cs        # MCP tools wrapping statistics
│   ├── VenueTools.cs             # MCP tools wrapping venue queries
│   ├── RegionTools.cs            # MCP tools wrapping region queries
│   └── AdvancedQueryTools.cs     # Complex cross-entity queries
├── Services/
│   ├── ApiKeyService.cs          # Time-limited API key management
│   ├── UsageTrackingService.cs   # Per-user usage tracking & quotas
│   ├── McpToolExecutor.cs        # MCP protocol handling & tool dispatch
│   ├── BbrDataAccess.cs          # Data access to bbr5 Azure SQL
│   └── AzureAiService.cs         # Azure AI Foundation orchestration
├── Models/
│   ├── McpRequest.cs             # MCP request DTO
│   ├── McpResponse.cs            # MCP response DTO
│   ├── McpToolDefinition.cs      # Tool metadata for discovery
│   ├── ApiKey.cs                 # API key entity
│   └── UsageRecord.cs            # Usage tracking entity
└── AzureAI/
    ├── AzureAiOrchestrator.cs    # Chat orchestration with Azure AI
    └── ChatSessionManager.cs     # Conversation state management
```

### Dependencies (NuGet Packages)

```xml
<!-- Azure Functions -->
<PackageReference Include="Microsoft.Azure.Functions.Worker" Version="2.x" />
<PackageReference Include="Microsoft.Azure.Functions.Worker.Extensions.Http" Version="3.x" />
<PackageReference Include="Microsoft.Azure.Functions.Worker.Extensions.Timer" Version="4.x" />
<PackageReference Include="Microsoft.Azure.Functions.Worker.Extensions.Storage" Version="6.x" />

<!-- Azure AI -->
<PackageReference Include="Azure.AI.OpenAI" Version="2.x" />
<PackageReference Include="Azure.Identity" Version="1.x" />

<!-- Data Access -->
<PackageReference Include="Azure.Data.SqlClient" Version="5.x" />
<PackageReference Include="Dapper" Version="2.x" />

<!-- Monitoring -->
<PackageReference Include="Azure.Monitoring.OpenTelemetryExporter" Version="1.x" />
<PackageReference Include="OpenTelemetry" Version="1.x" />

<!-- Caching -->
<PackageReference Include="Microsoft.Extensions.Caching.StackExchangeRedis" Version="8.x" />
```

### Configuration (appsettings.json)

```json
{
  "BbrDatabase": {
    "ConnectionString": "@Microsoft.Identity.Client@"
  },
  "AzureAI": {
    "Endpoint": "@Microsoft.Identity.Client@",
    "Model": "gpt-4o",
    "DeploymentName": "gpt-4o"
  },
  "ApiKeys": {
    "DefaultExpiryHours": 24,
    "MaxKeysPerUser": 10
  },
  "Quotas": {
    "DefaultDailyRequests": 1000,
    "DefaultMonthlyRequests": 20000
  },
  "Logging": {
    "LogLevel": {
      "Default": "Information",
      "Microsoft.Azure.Functions.Worker": "Warning"
    }
  }
}
```

## API Key Management

### Time-Limited API Keys

All MCP access requires a valid API key. Keys are:

- **Time-limited:** Each key has a configurable expiry (default 24 hours)
- **Scoped:** Keys can be scoped to specific tool categories
- **Revocable:** Admins can immediately revoke any key
- **Audited:** All key creation, use, and revocation is logged

### Key Creation (Admins & Superusers Only)

API keys are created through:

1. **Admin API endpoint** on the main bbr5 application (Spring Boot)
   - Only `BBR_ADMIN` and `BBR_SUPERUSER` roles can create keys
   - Endpoint: `POST /api/mcp/api-keys`
   - Parameters: `description`, `expiryHours`, `scopes` (optional)
   - Returns: API key string + metadata (key ID, expiry, scopes)

2. **Stored in bbr5 database** (`mcp_api_keys` table)
   - Key ID (UUID)
   - Key hash (SHA-256, never store raw key)
   - Owner user ID
   - Created timestamp
   - Expiry timestamp
   - Scopes (JSON array of allowed tool categories)
   - Quota limits (daily/monthly request counts)
   - Status (active/revoked/expired)

### Validation Flow

Every MCP request:

1. Extract API key from `X-API-Key` header or query parameter
2. Hash the key and look up in database
3. Validate: not expired, not revoked, within quota
4. Track usage (increment counters)
5. Execute tool if valid, return 401/429 if not

## Usage Tracking & Quotas

### Per-User Tracking

- Every API request is logged with: key ID, user ID, tool name, timestamp, duration, status
- Aggregated daily and monthly counts per user
- Stored in `mcp_usage_records` table
- Retained for 90 days for auditing

### Configurable Quotas

Each API key can have:

- **Daily request limit** (default: 1000)
- **Monthly request limit** (default: 20000)
- **Rate limit** (requests per minute, default: 60)
- **Burst limit** (concurrent requests, default: 10)

Quotas are:

- Configurable per key at creation time
- Adjustable by admins after creation
- Enforced at the API key level (not user level)
- Return HTTP 429 (Too Many Requests) when exceeded
- Include `Retry-After` header in 429 responses

### Monitoring & Alerting

- Azure Monitor dashboards for usage trends
- Alerts when users approach 80% of quota
- Daily usage reports for admins
- Anomaly detection for unusual usage patterns

## Tool Catalog

All tools are **read-only**. No write operations are exposed through the MCP server.

### Core Query Tools

#### Bands (`BandTools`)

| Tool Name | Description | Parameters |
|-----------|-------------|------------|
| `bbr_search_bands` | Search for bands by name prefix | `prefix` (string, required) |
| `bbr_get_band` | Get band details by slug | `bandSlug` (string, required) |
| `bbr_get_band_winners` | Get all contest-winning bands | (none) |
| `bbr_compare_bands` | Compare statistics between two bands | `leftBandSlug`, `rightBandSlug` |
| `bbr_count_bands_in_year` | Count bands that competed in a year | `year` (int, required) |
| `bbr_find_bands_with_location` | Find bands with map locations | `regionSlug` (optional) |

#### Contests (`ContestTools`)

| Tool Name | Description | Parameters |
|-----------|-------------|------------|
| `bbr_search_contests` | Search contests by name prefix | `letter` (string, required) |
| `bbr_get_contest` | Get contest details by slug | `contestSlug` (string, required) |
| `bbr_get_contest_by_name` | Get contest by exact name | `contestName` (string, required) |
| `bbr_get_contest_aliases` | Get all aliases for a contest | `contestSlug` |
| `bbr_list_unused_contests` | List contests with no events | (none) |

#### Events (`EventTools`)

| Tool Name | Description | Parameters |
|-----------|-------------|------------|
| `bbr_get_event` | Get event details | `contestSlug`, `eventDate` |
| `bbr_get_past_events` | Get past events for a contest | `contestSlug` |
| `bbr_get_future_events` | Get upcoming events | `contestSlug` |
| `bbr_get_events_this_weekend` | Get events this weekend | (none) |
| `bbr_get_events_next_weekend` | Get events next weekend | (none) |
| `bbr_get_events_last_weekend` | Get events from last weekend | (none) |
| `bbr_get_events_by_month` | Get events for a specific month | `year`, `month` |
| `bbr_get_events_by_date` | Get events for a specific date | `eventDate` (string, YYYY-MM-DD) |
| `bbr_get_today_in_history` | Get results from today in history | (none) |
| `bbr_get_this_week_in_history` | Get results from this week in history | (none) |
| `bbr_get_event_adjudicators` | Get adjudicators for an event | `contestSlug`, `eventDate` |
| `bbr_get_event_test_pieces` | Get test pieces for an event | `contestSlug`, `eventDate` |

#### Results (`ResultTools`)

| Tool Name | Description | Parameters |
|-----------|-------------|------------|
| `bbr_get_event_results` | Get all results for an event | `contestSlug`, `eventDate` |
| `bbr_get_band_results_for_event` | Get a band's result in an event | `contestSlug`, `eventDate`, `bandSlug` |
| `bbr_get_contest_wins` | Get win counts for a contest | `contestSlug` |
| `bbr_get_contest_streaks` | Get current winning streaks | `contestSlug` |
| `bbr_get_band_form_guide` | Get a band's recent form | `contestSlug`, `eventDate`, `bandSlug` |
| `bbr_get_conductor_form_guide` | Get a conductor's recent form | `contestSlug`, `eventDate`, `personSlug` |
| `bbr_get_band_conductors` | Get all conductors for a band | `bandSlug` |
| `bbr_get_result_pieces` | Get pieces played in a result | `resultId` |
| `bbr_get_results_by_position` | Get results for a position in a contest | `contestSlug`, `position` |
| `bbr_get_results_by_draw` | Get results for a draw number | `contestSlug`, `draw` |
| `bbr_count_own_choice_pieces` | Count own-choice pieces in a contest | `contestSlug` |

#### People (`PersonTools`)

| Tool Name | Description | Parameters |
|-----------|-------------|------------|
| `bbr_search_people` | Search for people by name | `namePrefix` |
| `bbr_get_person` | Get person details by slug | `personSlug` |
| `bbr_get_person_bands` | Get bands a person has been in | `personSlug` |
| `bbr_get_person_winners` | Get winning results for a person | `personSlug` |
| `bbr_compare_conductors` | Compare two conductors | `leftPersonSlug`, `rightPersonSlug` |
| `bbr_get_person_aliases` | Get aliases for a person | `personSlug` |

#### Pieces (`PieceTools`)

| Tool Name | Description | Parameters |
|-----------|-------------|------------|
| `bbr_search_pieces` | Search for pieces by title | `titlePrefix` |
| `bbr_get_piece` | Get piece details by slug | `pieceSlug` |
| `bbr_get_piece_aliases` | Get aliases for a piece | `pieceSlug` |
| `bbr_get_own_choice_pieces` | Get own-choice pieces used in a contest | `contestSlug` |

#### Statistics (`StatisticsTools`)

| Tool Name | Description | Parameters |
|-----------|-------------|------------|
| `bbr_get_site_statistics` | Get overall site statistics | (none) |

#### Venues (`VenueTools`)

| Tool Name | Description | Parameters |
|-----------|-------------|------------|
| `bbr_search_venues` | Search venues by name | `namePrefix` |
| `bbr_get_venue` | Get venue details by slug | `venueSlug` |

#### Regions (`RegionTools`)

| Tool Name | Description | Parameters |
|-----------|-------------|------------|
| `bbr_list_regions` | List all regions | (none) |
| `bbr_get_region` | Get region details | `regionSlug` |

### Advanced Query Tools

| Tool Name | Description | Parameters |
|-----------|-------------|------------|
| `bbr_search_results` | Search results across all contests | `bandName`, `contestName`, `year`, `position` |
| `bbr_get_band_history` | Get complete competition history for a band | `bandSlug`, `yearFrom`, `yearTo` |
| `bbr_get_head_to_head` | Get head-to-head results between two bands | `bandSlug1`, `bandSlug2` |
| `bbr_get_piece_usage` | Get usage statistics for a piece | `pieceSlug` |
| `bbr_get_contest_calendar` | Get contest calendar for a year | `year` |
| `bbr_find_test_pieces` | Find test pieces used across contests | `contestSlug`, `yearFrom`, `yearTo` |

## Implementation Phases

### Phase 1: Azure Function Infrastructure

1. **Create Azure Functions project**
   - New C# project using Azure Functions isolated worker model
   - Configure HTTP trigger for MCP protocol endpoint
   - Set up connection to bbr5 Azure SQL database
   - Configure Azure AI Foundation endpoint access

2. **Implement API key management**
   - Create `mcp_api_keys` table in bbr5 database (Flyway migration)
   - Implement `ApiKeyService` with key creation, validation, and revocation
   - Add admin API endpoint in main Spring Boot app for key creation
   - Implement key validation middleware for all MCP requests

3. **Implement usage tracking**
   - Create `mcp_usage_records` table in bbr5 database (Flyway migration)
   - Implement `UsageTrackingService` with per-key counters
   - Add quota enforcement (daily/monthly limits)
   - Configure Azure Monitor integration for usage metrics

4. **Implement MCP protocol handling**
   - Create `McpToolExecutor` for request parsing and tool dispatch
   - Implement tool discovery endpoint (`tools/list`)
   - Implement tool invocation endpoint (`tools/call`)
   - Add standard error handling and response formatting

5. **Write unit tests**
   - Test API key creation and validation
   - Test usage tracking and quota enforcement
   - Test MCP protocol handling

### Phase 2: Core Data Tools

1. **Implement data access layer**
   - Create `BbrDataAccess` service with connection pooling
   - Implement SQL queries for band, contest, event, and result data
   - Use Dapper for efficient data mapping
   - Add Redis caching for frequently accessed data

2. **Implement core tool classes**
   - `BandTools.cs` — 6 tools
   - `ContestTools.cs` — 5 tools
   - `EventTools.cs` — 12 tools
   - `ResultTools.cs` — 11 tools

3. **Deploy to Azure**
   - Create Azure Functions app via Terraform
   - Configure VNet integration for database access
   - Set up Azure AI Foundation endpoint
   - Configure scaling and monitoring

4. **Integration testing**
   - End-to-end tests using MCP protocol
   - Verify tool discovery and invocation
   - Test API key validation and quota enforcement

### Phase 3: Additional Tools & Azure AI Chat

1. **Implement remaining tools**
   - `PersonTools.cs` — 6 tools
   - `PieceTools.cs` — 4 tools
   - `StatisticsTools.cs` — 1 tool
   - `VenueTools.cs` — 2 tools
   - `RegionTools.cs` — 2 tools

2. **Implement Azure AI chat orchestration**
   - Create `AzureAiService` using Azure AI Foundation
   - Implement tool-calling with Azure AI models
   - Create `ChatSessionManager` for conversation state
   - Add chat endpoint that orchestrates MCP tools through Azure AI

3. **Implement advanced query tools**
   - `AdvancedQueryTools.cs` — 6 complex cross-entity queries
   - Optimize SQL for performance
   - Add result pagination for large datasets

4. **Performance optimization**
   - Profile tool execution times
   - Add caching strategies
   - Tune Azure Functions scaling settings
   - Monitor Azure AI token usage and costs

### Phase 4: Polish & Production Readiness

1. **Security hardening**
   - API key rotation procedures
   - Input validation and sanitization
   - Rate limiting and DDoS protection
   - Audit logging and alerting

2. **Monitoring & alerting**
   - Azure Monitor dashboards for all metrics
   - Alerts for quota breaches, errors, and anomalies
   - Log analytics queries for usage patterns

3. **Documentation**
   - API reference for MCP tools
   - Admin guide for API key management
   - Usage examples for AI clients
   - Runbook for operations

4. **Production deployment**
   - Staging environment validation
   - Load testing with realistic workloads
   - Gradual rollout with feature flags
   - Training for admins on key management

## Security Considerations

1. **API Key Security**
   - Keys stored as SHA-256 hashes, never in plaintext
   - Time-limited with automatic expiry
   - Scope-based access control
   - Immediate revocation capability
   - Secure generation using cryptographic random number generator

2. **Transport Security**
   - HTTPS required for all endpoints
   - API key passed via `X-API-Key` header (not query string in production)
   - TLS 1.2 minimum
   - HSTS enabled

3. **Access Control**
   - All tools require a valid API key
   - Key creation restricted to `BBR_ADMIN` and `BBR_SUPERUSER`
   - Key scopes limit which tools can be accessed
   - Quotas prevent excessive usage

4. **Data Protection**
   - Never expose sensitive data (passwords, email addresses) through MCP tools
   - Validate and sanitize all input parameters
   - SQL injection prevention through parameterized queries
   - Rate limiting to prevent abuse

5. **Audit Logging**
   - Log all key creation, revocation, and expiry events
   - Log all tool invocations with key ID, tool name, and result
   - Retain logs for 90 days
   - Alert on suspicious patterns (brute force, unusual volumes)

## Testing Strategy

### Unit Tests
- Each tool class gets dedicated test class
- Mock database and Azure AI services
- Verify parameter handling, error cases, and return types
- Test API key validation and quota enforcement
- Use xUnit with Moq for mocking

### Integration Tests
- Test Azure Function deployment and HTTP triggers
- Verify MCP protocol handling end-to-end
- Test API key lifecycle (create, use, expire, revoke)
- Test quota enforcement with realistic loads
- Use Azure Functions test extensions

### Load Testing
- Simulate concurrent API key holders
- Test quota enforcement under load
- Measure Azure Function cold start times
- Validate Azure AI token usage and costs
- Use k6 or Azure Load Testing

## Azure Deployment

### Azure Functions Configuration

- **Runtime:** .NET 8 isolated worker
- **Plan:** Premium (for VNet integration and faster cold starts)
- **Region:** Same region as bbr5 Azure SQL database
- **VNet integration:** Private endpoint to bbr5 database
- **Scaling:** Auto-scale based on CPU and request queue depth
- **Timeout:** 30 seconds for tool calls, 120 seconds for chat

### Resource Requirements

| Resource | Purpose |
|----------|---------|
| Azure Functions app | MCP server hosting |
| Azure SQL Database | Shared with main app (mcp_api_keys, mcp_usage_records tables) |
| Azure AI Services | LLM orchestration (Foundation models) |
| Azure Cache for Redis | Response caching |
| Azure Monitor | Metrics, logs, and alerting |
| Azure Key Vault | Store Azure AI credentials and secrets |

### Terraform Changes

- Add `mcp-server.tf` for Azure Functions app
- Add VNet integration configuration
- Add Azure AI Services resource
- Add Redis cache resource
- Add Monitor workspace configuration
- Add Key Vault secrets for credentials

### Cost Considerations

- Azure Functions: Pay-per-execution (Premium plan for VNet)
- Azure AI: Pay-per-token for LLM usage
- Redis: Small instance for caching
- Estimated monthly cost depends on usage volume
- Quotas help control Azure AI costs

## Client Integration Examples

### Claude Desktop / AI Clients (HTTP)

```json
{
  "mcpServers": {
    "bbr5": {
      "url": "https://bbr5-mcp.azurewebsites.net/mcp",
      "headers": {
        "X-API-Key": "{{your_api_key}}"
      }
    }
  }
}
```

### Web Application (JavaScript)

```javascript
// Connect to MCP server with API key
const API_KEY = 'your-api-key-here';
const MCP_URL = 'https://bbr5-mcp.azurewebsites.net/mcp';

// Discover available tools
const toolsResponse = await fetch(`${MCP_URL}/tools/list`, {
  headers: { 'X-API-Key': API_KEY }
});
const tools = await toolsResponse.json();

// Call a tool
const result = await fetch(`${MCP_URL}/tools/call`, {
  method: 'POST',
  headers: {
    'X-API-Key': API_KEY,
    'Content-Type': 'application/json'
  },
  body: JSON.stringify({
    name: 'bbr_get_band',
    arguments: { bandSlug: 'bradfield-brass-band' }
  })
});
const data = await result.json();
```

### Chat Interface (JavaScript)

```javascript
// Send a chat message (Azure AI orchestrates tool calls)
const response = await fetch('https://bbr5-mcp.azurewebsites.net/chat', {
  method: 'POST',
  headers: {
    'X-API-Key': API_KEY,
    'Content-Type': 'application/json'
  },
  body: JSON.stringify({
    sessionId: 'session-123',
    message: 'Which band won the 2024 British Open First Section?'
  })
});
const chatResponse = await response.json();
```

## Chat Interface

The MCP server includes a **chat endpoint** that uses **Azure AI Foundation** to orchestrate tool calls. Users can ask natural language questions, and Azure AI determines which MCP tools to invoke.

### Architecture

```
User (Browser / API Client)
    ↓ HTTP POST /chat with X-API-Key
Azure Function (Chat Trigger)
    ↓ Validate API key + quota
AzureAiOrchestrator
    ↓ Send user message + tool definitions to Azure AI
Azure AI Foundation (GPT-4o / Claude via Azure)
    ↓ Return tool calls or direct answer
    ↓ Execute requested MCP tools
BbrDataAccess (Azure SQL)
    ↓ Return tool results
AzureAiOrchestrator
    ↓ Send tool results back to Azure AI
    ↓ Generate final natural language response
User
```

### Azure AI Integration

- **Model:** GPT-4o (or other Azure AI Foundation models)
- **Tool calling:** Use Azure AI's native function calling capability
- **Context:** Send conversation history + tool definitions
- **Streaming:** Support streaming responses for long answers
- **Cost tracking:** Track token usage per conversation for quota management

### Session Management

- **Session storage:** Azure Redis Cache for conversation history
- **Session timeout:** Expire after 30 minutes of inactivity
- **Message limit:** Keep last 20 messages per session
- **Session ID:** Client-generated UUID passed in requests

### Implementation

```csharp
[Function("Chat")]
public async Task<IActionResult> Chat(
    [HttpTrigger(AuthorizationLevel.Anonymous, "post", Route = "chat")] HttpRequest req,
    AzureAiOrchestrator aiOrchestrator,
    ApiKeyService apiKeyService,
    UsageTrackingService usageTracker)
{
    // Validate API key
    var apiKey = req.Headers["X-API-Key"].ToString();
    var validation = await apiKeyService.ValidateAsync(apiKey);
    if (!validation.IsValid) return validation.CreateResponse();

    // Parse request
    var request = await req.ReadFromJsonAsync<ChatRequest>();

    // Check quota
    var quotaCheck = await usageTracker.CheckQuotaAsync(validation.KeyId);
    if (!quotaCheck.IsWithinQuota) return quotaCheck.CreateResponse();

    // Orchestrate with Azure AI
    var response = await aiOrchestrator.ChatAsync(request.SessionId, request.Message);

    // Track usage
    await usageTracker.RecordUsageAsync(validation.KeyId, "chat", response.TokenCount);

    return new OkObjectResult(response);
}
```

### Example Conversations

**User:** "Which band won the 2024 British Open First Section?"
**Assistant:** "The 2024 British Open First Section was won by Bradfield Band conducted by Matt Priestman. They scored 118.5 points, finishing ahead of Black Rock Band by 2.3 points."
*(Azure AI calls: bbr_get_event, bbr_get_event_results)*

**User:** "How has the Cory Band been performing recently?"
**Assistant:** "The Cory Band has been in excellent form, winning their last 3 contests:
- 1st at the National Brass Band Championship (2024-12-15)
- 1st at the British Open (2024-09-08)
- 1st at the European Championship (2024-06-02)"
*(Azure AI calls: bbr_get_band, bbr_get_band_form_guide)*

## Success Metrics

1. **Functionality**
   - All tools working and returning correct data
   - Tool discovery working for AI clients
   - API key authentication correctly enforced for all tools
   - Azure AI chat orchestration working with tool calling

2. **Performance**
   - Tool invocation latency < 500ms (excluding Azure AI latency)
   - Cold start time < 2 seconds (Premium plan)
   - No impact on main bbr5 application performance

3. **Reliability**
   - 99.9% uptime for MCP endpoints
   - Graceful error handling for all edge cases
   - Proper rejection of invalid/expired/over-quota API keys

4. **Cost Control**
   - Azure AI token usage within budget
   - Quota enforcement preventing runaway costs
   - Caching reducing redundant database queries

5. **Adoption**
   - Successfully connected to AI clients (Claude Desktop, etc.)
   - AI can answer natural language questions about brass band results
   - Admins can manage API keys effectively

## Risks and Mitigations

| Risk | Mitigation |
|------|------------|
| Azure Function cold starts impact latency | Use Premium plan with always-on instances, implement instance warmers |
| Azure AI token costs exceed budget | Implement quotas, cache frequent responses, monitor usage daily |
| Database connection limits from Functions | Use connection pooling, Redis caching, limit concurrent executions |
| API key leakage or abuse | Short expiry times, rate limiting, anomaly detection alerts, easy revocation |
| Azure AI model changes break tool calling | Pin model versions, test with multiple models, abstract AI service interface |
| VNet complexity for database access | Use private endpoints, document networking setup, test thoroughly in staging |
| C# team knowledge gap | Provide documentation, pair with experienced developers, use templates |

## Database Schema Changes

New tables required in bbr5 Azure SQL database:

### `mcp_api_keys`

| Column | Type | Description |
|--------|------|-------------|
| `id` | UNIQUEIDENTIFIER (PK) | Key identifier |
| `key_hash` | NVARCHAR(64) | SHA-256 hash of the API key |
| `owner_id` | UNIQUEIDENTIFIER (FK → users.id) | User who owns the key |
| `description` | NVARCHAR(255) | Human-readable description |
| `scopes` | NVARCHAR(MAX) | JSON array of allowed tool categories |
| `daily_limit` | INT | Daily request limit (NULL = use default) |
| `monthly_limit` | INT | Monthly request limit (NULL = use default) |
| `created_at` | DATETIME2 | Creation timestamp |
| `expires_at` | DATETIME2 | Expiry timestamp |
| `last_used_at` | DATETIME2 | Last usage timestamp |
| `status` | NVARCHAR(20) | active / revoked / expired |

### `mcp_usage_records`

| Column | Type | Description |
|--------|------|-------------|
| `id` | BIGINT (PK, identity) | Record identifier |
| `api_key_id` | UNIQUEIDENTIFIER (FK → mcp_api_keys.id) | API key used |
| `user_id` | UNIQUEIDENTIFIER (FK → users.id) | User who made the request |
| `tool_name` | NVARCHAR(100) | Tool that was called |
| `timestamp` | DATETIME2 | Request timestamp |
| `duration_ms` | INT | Request duration in milliseconds |
| `status` | NVARCHAR(20) | success / error / quota_exceeded |
| `token_count` | INT | Azure AI tokens used (for chat) |

## Next Steps

1. Confirm this plan with stakeholders
2. Set up Azure Functions project and CI/CD pipeline
3. Create Flyway migrations for `mcp_api_keys` and `mcp_usage_records` tables
4. Implement API key management in main Spring Boot app (admin endpoint)
5. Build Azure Functions infrastructure (data access, MCP protocol, API key validation)
6. Implement core tool classes (bands, contests, events, results)
7. Configure Azure AI Foundation endpoint and implement chat orchestration
8. Deploy to staging environment for validation
9. Load test and tune performance
10. Deploy to production with monitoring and alerting
