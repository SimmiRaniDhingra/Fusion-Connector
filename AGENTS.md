AGENTS.md – Fusion Connector

Essential guidance for AI agents to be immediately productive in this DDD & Hexagonal Architecture microservice.
Architecture Overview

Hexagonal Structure (src/main/java/com/foxit/fusion/files/):


domain/ – Framework-free business logic: repositories (interfaces), models, ports, events

application/ – Use cases: Command/Query handlers, DTOs, event listeners, exception handling

infrastructure/ – Adapters: Controllers, JPA entities, mappers, AWS configs, external integrations

Key Principle: Domain layer is pure Java—no Spring annotations. Infrastructure adapts external concerns.
Command/Query Pattern (CQRS)

Commands (state-mutating):

Class: *Command with builder pattern (immutable)
Handler: *CommandHandler as @Service, single handle(Command) method
Response: *Response record (DTO)
Example: UploadFileCommand → UploadFileCommandHandler → UploadFileResponse


Queries (read-only):

Class: *Query with builder pattern (immutable)
Handler: *QueryHandler as @Service, single handle(Query) method
Response: *Response record (DTO)
Example: FetchTemplatesQuery → FetchTemplatesQueryHandler → FetchTemplatesResponse


Test Pattern: Builders are tested for immutability; handlers are mocked with port/service dependencies.
Repository Pattern (Domain vs Infrastructure)

Domain Layer (domain/repository/ & domain/port/):

Interfaces only (no implementation)
Example: TagsRepository, UserFoldersRepository

Used by handlers via dependency injection

Infrastructure Layer (infrastructure/repository/):

Implements domain repositories using Spring Data JPA
Maps JPA entities ↔️ domain models via mappers
Example: PostgresFileUploadDetailsRepository implements FileUploadDetailsRepository


Event-Driven Architecture

EventBridge Integration:

Events received via AWS SQS (LocalStack in dev)

EventBridgeEnvelope<T> validated by EventEnvelopeValidator (poison pill detection)
Separate SQS client factories for "default", "retention", "account" groups (isolation)

SQS Listener Pattern:

Extend BaseSqsListener for safe exception handling
Implement handle(EventBridgeEnvelope<YourEvent>) method
Failures tracked via SqsMessageIdempotencyRepository

Configs: SqsListenerConfig (multi-factory setup)

External Integrations (Ports & Adapters)

Port (domain interface):


domain/port/folderit/, domain/port/cloud/, domain/port/wopi/, etc.
Examples: FileUploadPort, FoxitCloudApiClientService, WOPIAccessTokenService


Adapter (implementation in infrastructure):


infrastructure/adapter/ mirrors port structure
Handles HTTP calls, AWS Secrets Manager, JWT tokens
Throws domain exceptions (not HttpClientException)

Build & Execution

Build: ./gradlew build (Gradle Wrapper, Java 17+, Spring Boot 4.0.1)


Test: ./gradlew test – Unit & integration tests; JaCoCo coverage

Run: ./gradlew bootRun (local profile with LocalStack for SQS/S3)

Profile-Specific: application-{dev|local|qa|uat|prod}.yml


LocalStack Setup:

Docker: Run services from localstack/docker-compose.yaml

Configure: Execute localstack/configure_local.sh or commands from localhost/ folder
Database: PostgreSQL, migrations via Liquibase (infrastructure/liquibase/)

Security & Authentication

Fusion Security Module (shared-common-events library):

Headers passed by API Gateway: x-account-id, x-organization-id


@PreAuthorize("hasAuthority('PERM_*')") for endpoint protection
Auth service URL fetched from AWS Secrets Manager
Config in application.yaml:

fusion:
  security:
    enabled: true
    authorization:
      secret:
        name: local/fusion/connection_secret
        key: fusionAuthorizationServiceUrl
    cache:
      enabled: true
      ttl-minutes: 10



Access via: FusionAuthentication auth = (FusionAuthentication) SecurityContextHolder.getContext().getAuthentication()


Exception Handling

Domain Exceptions: No framework coupling

Example: ResourceNotFoundException (thrown by handlers)

Global Handler (application/exceptionhandler/):


@ControllerAdvice catches exceptions, maps to HTTP status codes
Poison pills (malformed EventBridge events): IllegalArgumentException → no retry

Testing Conventions

Unit Tests:

Located in src/test/java mirroring source structure
Use Mockito for ports/services: mock(), when(), verify()

Test Query/Command builders for immutability and defaults
Test handler logic in isolation

Integration Tests:

Use @DataJpaTest for repository tests
Use @SpringBootTest for full context
LocalStack for local SQS/S3 testing (profile: local)

Naming: *Test suffix; @DisplayName() for clarity
Key Patterns to Follow



No Generic Services: Use intent-revealing handler names (UploadFileCommandHandler, not FileService)

Immutable Commands/Queries: Builder pattern required; test for immutability

Account/Organization Context: Extracted by controller from headers, passed in command (not fetched inside handler)

Port Naming: Match external system (FolderIT, FusionCloud, WOPI)

Logging: SLF4J with Logback; log business events at INFO level

Special Notes



OTEL Agent: Disabled by default (OTEL_JAVAAGENT_ENABLED=false) due to platform bug; documented in README.md

WOPI Integration: JWT token generation for Office Online; secret managed by AWS Secrets Manager (see WOPI_INTEGRATION.md)

Shared Common Library: Provides security filters, event models, authentication helpers; check .github/using-shared-common-library.instructions.md for usage

Files to Read First



README.md – Setup, build, known issues

.github/global-copilot-instructions.md – DDD/Hexagonal principles

build.gradle – Dependencies (Spring Boot 4.0.1, PostgreSQL, AWS SDKs, SQS)

src/main/java/com/foxit/fusion/files/FilesMgmtServiceApplication.java – Entry point & base packages

src/main/java/com/foxit/fusion/files/infrastructure/config/aws/SqsListenerConfig.java – Event listener setup

Commands Reference


# Build
./gradlew build

# Test with coverage
./gradlew test

# Run locally
./gradlew bootRun --args='--spring.profiles.active=local'

# Check dependencies for vulnerabilities
./gradlew dependencyCheck

