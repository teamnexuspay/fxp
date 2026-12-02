# FX Provider (FXP)

**FX Provider, a direct participant in the NexusPay Scheme.** Submits competing rates per corridor, with tiers and PSP-specific improvements. Receives EUR in the source country and pays out SGD in the destination country. Carries short-lived FX risk and exposure to its SAPs.

> Supplies the exchange rate for each payment: publishes competitive rates to NexusPay, honours accepted quotes and funds the destination leg from its own liquidity.

Part of the **NexusPay** proof of concept: a multilateral instant cross-border payment scheme that implements the BIS Innovation Hub **Project Nexus** specification on **Hyperledger Fabric**. Each participant in a Nexus payment is a separate repository.

**Status:** specification, ready for implementation · **Owner:** NexusPay Technical Operator · **Contact:** teamnexuspay@gmail.com

---

## 1. Where this repo fits

| Repo | Participant |
|---|---|
| [`nexuspay-gateway`](https://github.com/teamnexuspay/nexuspay-gateway) | NexusPay hub: Drunix ledger platform (a Hyperledger Fabric fork), the `nexuspay` chaincode, the Source and Destination Gateways and the network configuration ([`nexuspay-network/`](https://github.com/teamnexuspay/nexuspay-gateway/tree/main/nexuspay-network)) |
| [`source-psp`](https://github.com/teamnexuspay/source-psp) | Source PSP |
| [`source-ips-operator`](https://github.com/teamnexuspay/source-ips-operator) | Source IPS Operator |
| [`fxp`](https://github.com/teamnexuspay/fxp) | FX Provider (FXP) **← this repo** |
| [`source-sap`](https://github.com/teamnexuspay/source-sap) | Source SAP |
| [`destination-ips-operator`](https://github.com/teamnexuspay/destination-ips-operator) | Destination IPS Operator |
| [`destination-sap`](https://github.com/teamnexuspay/destination-sap) | Destination SAP |
| [`destination-psp`](https://github.com/teamnexuspay/destination-psp) | Destination PSP |

**The 13-step payment** (2024 worked example in the spec: EUR → SGD, €100 debited, rate 1.3774, S$135 credited). NexusPay holds no funds: it coordinates two domestic instant payments (steps 3 and 11), and the chaincode confirms within 60 seconds or reverses.

```mermaid
sequenceDiagram
    participant SP as Source PSP
    participant SI as Source IPS
    participant SS as Source SAP (FXP's EUR a/c)
    participant N as NexusPay gateways (Fabric)
    participant FX as FXP
    participant DI as Destination IPS
    participant DS as Destination SAP (FXP's SGD a/c)
    participant DP as Destination PSP
    Note over SP,DP: Before step 1: reference data, quotes, acmt.023/acmt.024 proxy resolution, Sender confirms
    SP->>SP: 1. Debit Sender €100 (keeps €1.50 fee)
    SP->>SI: 2. pacs.008
    SI->>SS: 3. Settle €98.50: Source PSP → FXP's EUR account
    SI->>N: 4. Forward pacs.008 to the Source Gateway
    N->>N: 5. Look up quote, apply 1.3774 → S$135.67, transform agents
    N->>DI: 6. Forward pacs.008 to the Destination IPS
    DI->>DS: 7. Send to the Destination SAP for review
    DS-->>DI: 8. FXP has the funds: approve payout
    DI->>DP: 9. pacs.008 for acceptance
    DP-->>DI: 10. Accept
    DI->>DP: 11. Settle S$135.67: FXP's SGD account → Destination PSP
    DP->>DP: 12. Deduct S$0.67 fee, credit Recipient S$135
    DP-->>SP: 13. pacs.002 back via Destination IPS → NexusPay → Source IPS, Sender told
    N-->>FX: Payment notification (callback)
```

## 2. Role

The FX Provider converts the Source Currency into the Destination Currency (EUR → SGD in the spec's example). Rates from several FXPs **compete** for each corridor. It **publishes rates** to NexusPay, which turns them into quotes for Source PSPs. When a payment uses its quote, the FXP is paid in the source currency into its account at the **Source SAP** and pays out in the destination currency from its account at the **Destination SAP**.

**How it connects:** **directly** to the NexusPay gateway (FXP API, FXP Operations API) and hosts the **FXP Callback API**. It holds accounts at `source-sap` and `destination-sap`.

## 3. Responsibilities

1. Publish and update rates per currency pair (`POST /rates`), within the allowed validity window.
2. Maintain tier-based rate improvements for larger amounts.
3. Maintain FXP–PSP relationships (which PSPs may see its rates, preferential pricing).
4. Honour every quote that a PSP accepted before expiry; never withdraw a rate after it is quoted.
5. Manage liquidity at both SAPs: watch balances, top up the Destination SAP account, sweep the Source SAP account.
6. Receive payment notifications (callback) for each completed payment that used its rate.
7. Use the Operations API: transaction report, transaction summary, Track and Trace, Service Desk.
8. Reconcile notifications and reports against SAP account movements.
9. Manage its risk: short-lived **FX risk** between quoting and settlement, and **exposure to its SAPs** (funds held at the Source SAP, prefunding at the Destination SAP).

## 4. Interfaces

| Direction | Interface | Purpose |
|---|---|---|
| Calls NexusPay | FXP API: `POST/GET/DELETE /v1/rates`, `/v1/rates/count`, `/v1/tiers` (create, list, get, withdraw), `GET/PUT /v1/relationships/fxps/{fxpId}/psps/{pspId}` | Publish and maintain pricing |
| Hosts | FXP Callback API: `POST /v1/nexus/payment-notifications` (`PAYMENT_COMPLETED`, HMAC-SHA256 signed per RFC 9421) | Told when a payment using its rate completes |
| Calls NexusPay | FXP Operations API: `/v1/fxp-transaction-report`, `/v1/fxp-transaction-summary`, `/v1/fxp-track-and-trace/{uetr}`, Service Desk | Reporting and support |
| With SAPs | `source-sap` / `destination-sap` account APIs: balances, statements, sweeps | Liquidity management |

**Swagger** (`/swagger-ui.html`) has two contracts with samples: [`openapi.yaml`](service/src/main/resources/static/openapi.yaml), what fxp hosts (the callback, with a signed sample and how to verify it), and [`nexuspay-fxp-api.yaml`](service/src/main/resources/static/nexuspay-fxp-api.yaml), the NexusPay endpoints fxp calls, with real hub responses.

**Quotes are NexusPay's, not fxp's.** fxp publishes rates; NexusPay applies tiers and PSP improvements and answers `GET /v1/quotes` to Source PSPs. fxp does not host a quotes endpoint.

**Modes** (every profile `local`, `mock`, `demo` uses an in-memory database):

| Mode | Marked by | fxp |
|---|---|---|
| Mock | `X-Test-Mode: true` | Stubs NexusPay itself with the samples in `nexuspay-fxp-api.yaml`; sends nothing. |
| Demo | `X-Demo-Mode: true` | Real calls to NexusPay, marked `X-Demo-Mode: true`; in-memory demo store. |
| Live | no header | Real calls, live store. |

## 5. Data contract

Source of truth: **Nexus Message Specifications** (`2026-10-29-Nexus-Message-Specifications-final.xlsx`, Nexus Message Guidelines, all messages in draft), extracted to [`contracts/`](contracts/): `CONTRACTS.md` (required fields and reject rules per message) and one CSV per message and direction. The guidelines govern **IPSO ↔ Nexus** messages; for this PoC every IPSO also applies them to its own PSPs and SAPs, so all repos share one data model. Status legend (CPMI): **M** mandatory · **RC** recommended · **C** conditional · **O** optional · **N** must not be present (rejected).

The FXP talks to NexusPay over **JSON APIs** (FXP API, Callback API, Operations API), not ISO 20022, so it has no sheet of its own. Its data still has to line up with the `pacs.008` fields Nexus checks against the stored quote:

| pacs.008 field | Must match | Reject code |
|---|---|---|
| `AgrdRate/PreAgrdXchgRate` | The quote's exchange rate, exactly 8 decimals (more decimals pass the XSD but get `admi.002 FF02`) | `AM09` |
| `AgrdRate/QtId` | A live quote in the quote store (not expired) | `FF02` / `DS04` |
| `AgrdRate/FXAgt/FinInstnId` | The quote's FXP institution (`fxpFinInstId`) | `AGNT` |
| `IntrmyAgt1` / `IntrmyAgt1Acct` | Source SAP and the FXP's account there (from the quote) | `RC11` |
| `IntrmyAgt2` / `IntrmyAgt2Acct` | Destination SAP and the FXP's account there (from the quote) | `RC11` |
| `IntrBkSttlmAmt` / currencies | The quote's source amount and currency pair | `AM09` / `CURR` |

So the FXP's published rates, SAP accounts and institution IDs are **reference data with contractual weight**: if they are wrong, payments using its quotes are rejected. The daily `camt.054` and the FXP Operations API transaction report carry the same UETRs for reconciliation.

**Schemas:** none sent by the FXP (JSON APIs). The `AgrdRate`, `FXAgt`, `IntrmyAgt1/2` and `IntrmyAgt1/2Acct` fields it must match are in [`pacs.008.001.13_Nexus_inbound.xsd`](contracts/xsd/pacs.008.001.13_Nexus_inbound.xsd); see the [sample](contracts/samples/pacs.008.001.13_inbound.xml) for FXP account IDs at both SAPs.

**Rules from the XSDs that matter here:**

- **Rounding:** Nexus computes the destination amount as source amount × rate with **ROUND_HALF_UP** (€98.50 × 1.37740000 = S$135.67); use the same rule when pricing and reconciling.
- **Quote expiry:** a `pacs.008` that arrives after the quote expired is rejected (`DS04`); a payment with a quote must carry exactly the quote's rate, FX agent, SAPs and FXP accounts (`AM09`, `AGNT`, `RC11`).
- **Reconciliation keys:** the daily `camt.054` and every `pacs.008` carry the UETR and the original Message ID (`…NXPS081…`).

## 6. Flows to implement

1. **Rate publishing:** scheduled rate push + on-demand updates; expire stale rates.
2. **Quote lifecycle:** quote issued by NexusPay from its rate → accepted by PSP → payment settled → callback.
3. **Liquidity:** threshold alerts, top-up and sweep instructions to SAPs.
4. **Reconciliation:** daily match of callbacks + transaction report vs SAP statements.

### Implemented in the prototype

| Flow | Where | How to try it |
|---|---|---|
| Rate publishing | `pricing.publish.RatePublisher` posts each corridor of the rate book (seeded provider `FXP_PROVIDER_BIC`, default `ATLSGB2LXXX`) to NexusPay `POST /v1/rates`, 8 decimals, on a schedule (`RATE_PUBLISH_INTERVAL`, default 1 min) when `NEXUS_URL` is set | `curl -X POST -H 'X-Test-Mode: true' localhost:8083/api/rates/publish` (stubbed: nothing sent); with `NEXUS_URL` set, `-H 'X-Demo-Mode: true'` sends them for real |
| Payment notifications | `callback.PaymentNotificationController` on `POST /v1/nexus/payment-notifications`: checks `Content-Digest` and the RFC 9421 HMAC signature (`FXP_CALLBACK_KEY_ID`, `FXP_CALLBACK_SECRET`, the same values as `callbackKeyId` / the secret env in the hub's participant config), refuses extra fields, keeps one per UETR | `GET localhost:8083/api/payment-notifications` |
| Quotes stand-in | `GET /v1/quotes` (`pricing.controller.QuoteController`): answers like NexusPay's Quotes API from the seeded providers, for demos without the hub. Quotes are NexusPay's job; switch it off with `FXP_QUOTES_STAND_IN=false` | as NexusPay's `/v1/quotes` |

Modes follow the same headers as the other services: `X-Test-Mode: true` stubs NexusPay inside fxp, `X-Demo-Mode: true` makes real calls marked as demo, no header is live. Everything runs on the in-memory H2 database; its console is off unless `H2_CONSOLE=true` (local only).

## 7. Data it owns

- Rate book per corridor with validity timestamps (UTC).
- Tier tables and PSP relationship lists.
- Positions and balances at each SAP.
- Received payment notifications keyed by UETR and quote ID.

## 8. Errors, exceptions and timeouts

- Destination SAP balance too low → payment cannot settle: alert before it happens; rates for that corridor can be withdrawn for future quotes only.
- Duplicate callback → idempotent by UETR.
- Rate update rejected (validation, scope) → keep last valid rate, alert.

## 9. On NexusPay (Hyperledger Fabric)

- The FXP is a **Fabric organisation**; its published rates are written to the ledger by chaincode, so quotes and the rate used in `pacs.008` can be verified by every party.
- The chaincode checks the `pacs.008` agreed rate against the stored quote before the payment proceeds.
- Callbacks are emitted from chaincode events once the payment reaches `ACCC`.

## Shared rules (apply to every repo)

| Rule | Requirement |
|---|---|
| Message standard | ISO 20022 2025 release: `pacs.008.001.13`, `pacs.002.001.15`, `acmt.023.001.04`, `acmt.024.001.04`, `pacs.028.001.06`, `camt.054.001.13`, `camt.056.001.11`, `camt.029.001.13`, `admi.002.001.01`, `admi.004.001.02` (`pacs.004.001.14` defined for future use only). Validate against the Nexus inbound/outbound XSDs. |
| Message ID | 35 characters: `YYYYMMDD` + `N` + `X` + type (`PS08`, `PS02`, `PS28`, `AC23`, `AC24`, `CA54`, `CA56`, `CA29`) + purpose digit (`1` default / proxy, `2` account verification) + 8-char sender sequence + 11-char sender ID (BIC-11 or Nexus-assigned) + `X`; date today or yesterday (UTC); unique per sender. |
| Payment ID | Every payment carries a **UETR** (UUID v4, RFC 4122), unchanged end to end and repeated in every `pacs.002` and any return. |
| Time | **UTC** in all messages, logs and APIs, millisecond precision `YYYY-MM-DDThh:mm:ss.sssZ`; numeric offsets are rejected. |
| Codes | ISO 20022 External Code Set only, in `<Cd>` (status, reason, proxy type, purpose). `<Prtry>` is rejected. |
| One payment per message | `NbOfTxs` = 1; `ChrgBr` = `DEBT`; two `ChrgsInf` lines (Source PSP fee, Destination PSP fee). |
| Character set | Restricted Latin set (CPMI). Identifiers must not start/end with `/` or contain `//`. |
| Timing | The NexusPay chaincode enforces a **60-second** end-to-end window for a payment. Every hop must respond well inside it. |
| Fees | Fully transparent: debit amount, effective FX rate, Destination PSP deducted fee (computed in advance) and credit amount are known before the Sender confirms. |
| Security (direct connections) | mTLS with OAuth2 client credentials bound to the certificate, per-API scopes, RFC 9421 message signatures (`rsa-pss-sha512`), `Content-Digest: sha-512`. On NexusPay the client certificate maps to a Fabric MSP identity. |
| Async semantics | `202 Accepted` means "received for processing", never "payment succeeded". The business answer arrives later as its own message. An XSD failure is refused with **HTTP 400**. |
| Personal data | Keep it out of logs and reports; operations APIs never return personal data. |

## 10. Technology stack and repository layout

Java 25 service; a direct Fabric participant. Its traffic is mostly JSON (rates, quotes, callbacks), with few ISO 20022 messages. The stack is the same in every NexusPay participant repo, so code and people can move between them.

| Area | Choice |
|---|---|
| Language | **Java 25** (LTS); records, sealed types and virtual threads are fine to use. |
| Build | **Gradle 9.4** through the wrapper (`./gradlew`), Kotlin DSL, versions in `gradle/libs.versions.toml`. No Maven. |
| Framework | **Spring Boot 4** (Spring Framework 7): web, validation, actuator. |
| ISO 20022 | The `iso20022` package in the service (see below): Java classes generated from the 17 Nexus XSDs in `contracts/xsd` with JAXB 4, plus XSD validation and the Nexus rules. |
| Calls to NexusPay | JDK `HttpClient` or Spring `RestClient`. The hub identifies the FXP by its client certificate, so calls to a real hub need **mTLS** (Spring Boot SSL bundle); no OAuth or outgoing message signatures in the prototype. Incoming callbacks **are** verified (HMAC-SHA256, RFC 9421): that is how fxp knows a notification came from NexusPay. |
| Fabric | Hyperledger **Fabric Gateway client for Java** `org.hyperledger.fabric:fabric-gateway` 1.7.x, with an explicit gRPC transport (`io.grpc:grpc-netty-shaded`), which recent releases require. Used with this organisation's MSP identity for ledger reads such as Track and Trace and quotes. Fabric CA issues the identities. |
| Rates | `BigDecimal` throughout; rates are rounded to 8 decimals where they are made and checked with `ExchangeRates.isValidRate` before publishing. |
| Data | Flyway migrations. In-memory H2 in the `local`, `mock` and `demo` profiles; PostgreSQL 18 (`compose.yaml`) only for a later live deployment. |
| Tests | JUnit 5, contract tests that replay `contracts/samples`, and `OpenApiContractTest` (both Swagger files parse and cover the flows; the callback sample's signature verifies). |
| Local run | Docker Compose (`compose.yaml`). |

**Layout**

```text
fxp/
├── settings.gradle.kts        # include("service")
├── build.gradle.kts           # plugin versions and group; no code
├── gradle/libs.versions.toml  # one place for versions
├── gradlew, gradlew.bat, gradle/wrapper/
├── compose.yaml               # local PostgreSQL 18 (started by bootRun)
├── Dockerfile, .dockerignore  # container image of the service for the cloud
├── .gitignore, .gitattributes
├── contracts/                 # contract files only (no code)
│   ├── xsd/                   # the 17 Nexus XSDs
│   ├── samples/               # one valid sample message per XSD
│   ├── CONTRACTS.md, csv/, nexus_message_spec.json   # rules from the Nexus Message Specifications
│   └── tools/                 # Python: validate.py, gen_samples.py (no JDK needed)
├── service/                   # Spring Boot 4 application
│   ├── build.gradle.kts
│   ├── src/main/java/com/nexuspay/fxp/
│   │   ├── FxpApplication.java
│   │   ├── iso20022/       # Nexus ISO 20022 code (same in every repo): XsdValidator, IsoXml, MessageIds, ExchangeRates, ...
│   │   ├── config/         # XsdValidator bean
│   │   ├── nexus/          # GET /api/nexus/messages: wiring check
│   │   ├── pricing/        # rate engine, tiers, PSP relationships
│   │   ├── gatewayclient/  # FXP API + Operations API client (mTLS, OAuth2, RFC 9421)
│   │   ├── callback/       # hosted payment-notification endpoint
│   │   ├── liquidity/      # SAP balances, thresholds, top-up/sweep
│   │   └── recon/          # reconciliation jobs
│   ├── src/main/resources/
│   │   ├── application.yaml
│   │   └── db/migration/V1__message_log.sql   # audit log of every ISO 20022 message
│   └── src/test/java/...       # iso20022 tests over contracts/samples + full start with Testcontainers
└── docs/
```

**Build and run**

```bash
./gradlew build              # generates the classes from contracts/xsd, compiles, runs all tests (Docker needed)
./gradlew :service:bootRun   # starts PostgreSQL (compose.yaml) and the service on http://localhost:8083
curl localhost:8083/api/nexus/messages   # the 17 Nexus profiles, proves the wiring
```

**Run in the cloud.** `compose.yaml` is for local work only. For the cloud, the `Dockerfile` builds the service (JDK 25 + Gradle) into a small JRE 25 image that runs as a non-root user; push it to your registry and deploy it on any container platform (Kubernetes, ECS, Azure Container Apps, Cloud Run, ...) with a managed PostgreSQL.

```bash
docker build -t fxp .
docker run -p 8083:8083 -e DB_URL=jdbc:postgresql://<host>:5432/fxp \
  -e DB_USERNAME=<user> -e DB_PASSWORD=<secret> fxp
```

| Setting | Environment variable | Default (local) |
|---|---|---|
| Database | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (password from a secret) | `compose.yaml` database on port 5435 |
| HTTP port | `PORT` (set by platforms such as Cloud Run) | `8083` |
| Health probes | liveness `/actuator/health/liveness`, readiness `/actuator/health/readiness` | on |
| mTLS / Fabric identity | mount the client certificate, key and NexusPay CA from a secret and set `spring.ssl.bundle.pem.nexuspay.*` (commented in `application.yaml`) | none |

**Contract files and code.** `contracts/` holds only the contract files. The code that uses them is the `iso20022` package inside the service; the build generates Java classes from `contracts/xsd` and copies the XSDs into the jar. The package gives you:

- generated classes per XSD, e.g. `iso20022.pacs008.inbound.Document`, read and written with `IsoXml.read` / `IsoXml.write` (both validate against the XSD);
- `XsdValidator`: picks the XSD from the message namespace and direction (an invalid inbound message means HTTP 400);
- `MessageIds`, `VerificationIds`, `Uetrs`, `NexusTime`: the 35-character IDs, UUID v4 and UTC millisecond timestamps;
- `ExchangeRates`: exactly 8 decimals for `PreAgrdXchgRate`, and destination amount rounded half-up (EUR 98.50 × 1.37740000 = SGD 135.67);
- `PaymentStatus`: the pacs.002 statuses and how Nexus forwards them (ACWP becomes ACCC; PDNG is not forwarded).

The `contracts/` folder and the `iso20022` package are the same in every participant repo (only the package prefix differs). When the shared rules change, update all of them together.

## 11. Milestones

1. Rate engine with demo corridors.
2. Publish rates and tiers to a mock gateway.
3. Callback endpoint + reconciliation.
4. Liquidity monitor with both SAPs.
5. Operations API reports.

## 12. Acceptance criteria (definition of done)

- Rates appear as quotes for an allowed PSP and disappear when expired.
- Every completed payment produces exactly one reconciled callback.
- Liquidity alerts fire before the Destination SAP balance can block a payment.

## 13. References

- NexusPay: Overview and Technical Specification (project document): https://claude.ai/artifact/K7BPGGMjGQBtAJqWFsUkBd
- Spec sections 11.3 (FX provision), 11.10 (Nexus FXP APIs), 11.11 (FXP Callback API), 11.12 (FXP Operations API)
- Nexus Payments Docs: https://docs.nexusglobalpayments.org
- Message guidelines and XSDs: https://docs.nexusglobalpayments.org/messaging-and-translation/message-guidelines-excel
- Data contract extract: [`contracts/CONTRACTS.md`](contracts/CONTRACTS.md), from `2026-10-29-Nexus-Message-Specifications-final.xlsx`
