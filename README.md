# Crop Disease Reporting & Advisory Network

CSE470 Software Engineering · Group 7 · Section 09 · Fall 2026

## Group Members

| # | Name | Student ID | Features | Contribution |
|---|---|---|---|---|
| 1 | Farhan Sadik | 24101406 | Disease Case Submission, Case Tracking, Disease and Treatment Knowledge Base, Field Officer Verification and Moderation, Interactive AI Chatbot | 25% |
| 2 | Safayat Rahman | 24101587 | Low-Confidence Escalation, Farm and Crop Profile Management, Expert Review Queue, Diagnosis Feedback Loop, Community Discussion Board | 25% |
| 3 | Samia Rahman | 23201064 | Treatment Prescription, Follow-up and Recovery Check, Outbreak Detection, Seasonal Risk Forecast, Multilingual Support | 25% |
| 4 | S. M. Siam Rahman | 23201653 | Expert Workload Balancing, Regional Outbreak Map, Location-Based Alerts, Analytics Dashboard, Preventive Advisory Engine | 25% |

Feature numbers match the [Proposed Features](#proposed-features) list below. The class diagram is in
the [Class Diagram](#class-diagram) section.

## Project Overview

The Crop Disease Reporting & Advisory Network is a proposed system for reporting
crop disease cases and coordinating diagnosis, expert review, treatment advice,
follow-up, and regional disease awareness.

The system is intended to connect farmers with disease-reporting and advisory
workflows. A farmer will be able to submit a crop case with relevant crop
information, symptoms, photographs, and location. The proposed workflow can use
an AI-assisted analysis to identify a likely disease, while cases with
insufficient confidence can be escalated to an expert. The system will also
support knowledge sharing, preventive advisories, outbreak monitoring, and
follow-up reporting.

The project is being designed as a substantial software engineering system rather
than a collection of independent CRUD screens. Each proposed feature represents a
meaningful workflow or system capability and will require requirements,
acceptance criteria, validation, and testing before implementation.

## Target Users and Roles

The planned system includes the following user groups:

- **Farmers:** Submit and track crop disease cases, manage farm information,
  receive advisories and alerts and report treatment outcomes.
- **Agricultural experts:** Review escalated cases, confirm or correct diagnoses,
  prescribe treatments and maintain knowledge-base content.
- **Field officers:** Verify on-ground reports and support moderation in
  high-risk areas.
- **Administrators:** Manage expert approval, flagged content, duplicate or fake
  reports and other administrative workflows.

The final roles, permissions, and approval rules will be documented in the SRS
before implementation.

## Proposed Features

The following 20 features are planned for the project.

1. **Disease Case Submission:** Submit crop photographs, crop type, growth stage,
   symptoms, and GPS location; validate image quality and store the case.
2. **Low-Confidence Escalation:** Route cases below a defined confidence
   threshold to the expert queue instead of presenting an unreliable result.
3. **Case Tracking:** Show case status, history, and notifications through stages
   such as submitted, AI-analyzed, under review, and resolved.
4. **Farm and Crop Profile Management:** Manage multiple fields, crops, planting
   dates, and soil type, with each case linked to a field.
5. **Expert Review Queue:** Prioritize cases using severity, confidence, and
   waiting time; allow an expert to claim, confirm, or correct a diagnosis.
6. **Treatment Prescription:** Attach a treatment plan containing product or
   organic options, dosage, schedule, and precautions.
7. **Diagnosis Feedback Loop:** Store expert corrections as labeled data for
   later AI accuracy measurement and model retraining.
8. **Expert Workload Balancing:** Assign cases by crop specialty and current
   workload, with reassignment when an expert does not respond in time.
9. **Follow-up and Recovery Check:** Let farmers submit recovery updates after
    an expert prescribes treatment; experts review each update and can confirm
    recovery when the farmer reports that the crop has recovered.
10. **Outbreak Detection:** Flag a possible outbreak when confirmed cases of the
    same disease in an area exceed a threshold within a time window.
11. **Regional Outbreak Map:** Display disease clusters, severity, and spread over
    time, with crop and disease filters.
12. **Location-Based Alerts:** Alert farmers growing an affected crop within a
    defined radius and provide preventive steps.
13. **Seasonal Risk Forecast:** Calculate a rule-based or basic statistical risk
    score for a region and crop using outbreak history and season.
14. **Analytics Dashboard:** Present trends by disease, region, crop, and month,
    together with AI accuracy and expert response time.
15. **Disease and Treatment Knowledge Base:** Provide a searchable library of
    symptoms, causes, prevention, and treatments managed by experts.
16. **Preventive Advisory Engine:** Generate crop-specific tips using a farmer's
    crops, growth stage, and current regional risk.
17. **Community Discussion Board:** Allow farmers to ask questions and experts
    to provide answers that may be marked as verified.
18. **Multilingual Support:** Plan the interface and advisories for Bangla and
    English, with content stored per language.
19. **Field Officer Verification and Moderation:** Support on-ground report
    verification and administrative handling of expert approval, flagged
    content, and duplicate or fake reports.
20. **Farmer Advisory Chatbot:** Answer farmers' questions in Bangla or English
    using their crops, their case and the knowledge base as context.

## MVC Architecture

Spring MVC with server-rendered Thymeleaf views:

- **Model:** JPA entities (`model/entity`), repositories (`repository`) and
  services holding the business rules (`service`).
- **View:** Thymeleaf templates (`src/main/resources/templates`), display only.
- **Controller:** `@Controller` classes (`controller`) that validate input, call a
  service and choose the view.

Details, request trace and conventions: [docs/roadmap.md](docs/roadmap.md).

### AI Service Boundary

Instead of training a CNN, the application calls an external LLM API (vision
model for diagnosis, chat model for the chatbot) directly from Java through the
`DiseaseClassifier` interface. There is no Python service. Low-confidence or
failed AI results are escalated to an expert.

## Class Diagram

Domain model of the application: every JPA entity and its relationships, as built in
`src/main/java/com/cdran/model/entity`. The service layer, controllers and enumerations are drawn in
[docs/class-diagram.md](docs/class-diagram.md).

```mermaid
classDiagram
    direction TB

    class BaseEntity {
        <<abstract>>
        -Long id
        -LocalDateTime createdAt
        -LocalDateTime updatedAt
    }
    class User {
        <<abstract>>
        -String fullName
        -String phone
        -String email
        -String passwordHash
        -Language preferredLanguage
        -AccountStatus status
        +getRole()* Role
        +isActive() boolean
    }
    class Farmer {
        -String village
    }
    class Expert {
        -String qualification
        -String institution
        -int maxActiveCases
        -LocalDateTime approvedAt
        +approve(LocalDateTime when) void
    }
    class FieldOfficer {
        -String employeeId
    }
    class Admin {
        -String designation
    }
    class Crop {
        -String nameEn
        -String nameBn
        +name(String lang) String
    }
    class Symptom {
        -String nameEn
        -String nameBn
        +name(String lang) String
    }
    class Farm {
        -String farmName
        -String location
        -Double totalAreaInAcres
    }
    class DiseaseCase {
        -GrowthStage growthStage
        -String description
        -double latitude
        -double longitude
        -CaseStatus status
        +transitionTo(CaseStatus next, String note) void
        +addImage(CaseImage image) void
        +hasReached(CaseStatus s) boolean
    }
    class CaseImage {
        -String filePath
        -int width
        -int height
        -double sharpnessScore
    }
    class CaseStatusHistory {
        -CaseStatus fromStatus
        -CaseStatus toStatus
        -String note
    }
    class CaseEscalation {
        -String predictedLabel
        -double confidence
        -double threshold
        -String reason
        -boolean resolved
        +markResolved() void
    }
    class TreatmentPrescription {
        -String diseaseName
        -TreatmentType treatmentType
        -String productOrMethod
        -String dosage
        -String schedule
        -String precautions
        -LocalDateTime confirmedAt
    }
    class CaseFollowUp {
        -RecoveryOutcome recoveryOutcome
        -String farmerNotes
        -String expertNotes
        -boolean recoveryConfirmed
        -LocalDateTime reviewedAt
        +review(Expert e, boolean confirm, String notes, LocalDateTime at) void
        +isReviewed() boolean
    }
    class DiagnosisFeedback {
        -ReviewDecision decision
        -RecoveryOutcome recoveryOutcome
        -FollowUpStatus followUpStatus
        -String aiLabel
        -String expertLabel
        -double aiConfidence
        -boolean aiWasCorrect
        -String notes
    }
    class FieldVerification {
        -VerificationResult result
        -String notes
        -LocalDateTime verifiedAt
        +needsAdminReview() boolean
    }
    class KnowledgeArticle {
        -String diseaseNameEn
        -String diseaseNameBn
        -String symptomsEn
        -String symptomsBn
        -String causesEn
        -String causesBn
        -String preventionEn
        -String preventionBn
        -String treatmentEn
        -String treatmentBn
        -ArticleStatus status
        -LocalDateTime publishedAt
        +changeStatus(ArticleStatus s) void
        +diseaseName(String lang) String
        +isPublished() boolean
    }
    class ForumPost {
        -String title
        -String body
        -PostStatus status
        +addAnswer(ForumAnswer a) void
        +hasVerifiedAnswer() boolean
        +hide() void
    }
    class ForumAnswer {
        -String body
        -boolean verified
        -LocalDateTime verifiedAt
        +verify(User by, LocalDateTime when) void
    }
    class ContentFlag {
        -FlagTarget targetType
        -Long targetId
        -String reason
        -FlagStatus status
        -String actionTaken
        -LocalDateTime resolvedAt
        +resolve(User by, String action) void
        +dismiss(User by) void
    }
    class AdminActionLog {
        -AdminActionType action
        -FlagTarget targetType
        -Long targetId
        -String details
    }
    class ChatSession {
        -Language language
        -String title
        -LocalDateTime lastMessageAt
        +addMessage(SenderType s, String text, String imagePath, int tokens) ChatMessage
        +isOwnedBy(String phone) boolean
    }
    class ChatMessage {
        -SenderType sender
        -String content
        -String imagePath
        -int tokensUsed
        +isFromBot() boolean
    }
    class Notification {
        -NotificationType type
        -String messageKey
        -String messageArg
        -String link
        -LocalDateTime readAt
        +markRead() void
        +isRead() boolean
    }
    class Outbreak {
        -String diseaseName
        -double centerLatitude
        -double centerLongitude
        -int confirmedCaseCount
        -OutbreakStatus status
        +updateConfirmedCaseCount(int n) void
    }
    class AdvisoryRule {
        -String cropType
        -String growthStage
        -String season
        -String region
        -String adviceEn
        -String adviceBn
        -Severity severity
        -Integer priority
    }
    class SeasonalRisk {
        -Long id
        -String region
        -String crop
        -Season season
        -int riskScore
        -RiskLevel riskLevel
        -LocalDateTime lastCalculatedAt
    }

    BaseEntity <|-- User
    User <|-- Farmer
    User <|-- Expert
    User <|-- FieldOfficer
    User <|-- Admin

    Farm "0..*" --> "1" Farmer : farmer
    Farm "0..*" --> "0..*" Crop : currentCrops

    DiseaseCase "0..*" --> "1" Farmer : farmer
    DiseaseCase "0..*" --> "1" Crop : crop
    DiseaseCase "0..*" --> "0..1" Expert : assignedExpert
    DiseaseCase "0..*" --> "0..*" Symptom : symptoms
    DiseaseCase "1" *-- "1..5" CaseImage : images
    DiseaseCase "1" *-- "1..*" CaseStatusHistory : history

    CaseEscalation "0..*" --> "1" DiseaseCase
    CaseEscalation "0..*" --> "0..1" User : escalatedBy
    TreatmentPrescription "0..1" --> "1" DiseaseCase
    TreatmentPrescription "0..*" --> "1" Expert : prescribedBy
    CaseFollowUp "0..*" --> "1" DiseaseCase
    CaseFollowUp "0..*" --> "0..1" Expert : reviewedBy
    DiagnosisFeedback "0..1" --> "1" DiseaseCase
    DiagnosisFeedback "0..*" --> "1" User : submittedBy
    FieldVerification "0..1" --> "1" DiseaseCase
    FieldVerification "0..*" --> "1" FieldOfficer : officer

    KnowledgeArticle "0..*" --> "1" Crop
    KnowledgeArticle "0..*" --> "1" Expert : author
    ForumPost "0..*" --> "1" User : author
    ForumPost "0..*" --> "0..1" Crop : cropTag
    ForumPost "1" *-- "0..*" ForumAnswer : answers
    ForumAnswer "0..*" --> "1" User : author
    ForumAnswer "0..*" --> "0..1" User : verifiedBy
    ContentFlag "0..*" --> "1" User : reporter
    ContentFlag "0..*" --> "0..1" User : resolvedBy
    AdminActionLog "0..*" --> "1" User : admin

    ChatSession "0..*" --> "1" User : user
    ChatMessage "0..*" --> "1" ChatSession : session
    Notification "0..*" --> "1" User : user

    note for DiseaseCase "Status changes only through transitionTo(),\nwhich checks CaseStatus.canMoveTo() and\nappends a CaseStatusHistory row."
    note for Outbreak "Outbreak, AdvisoryRule and SeasonalRisk have no\nforeign keys: they match cases and crops by\ndisease name, crop name and region text."
```

All entities except `SeasonalRisk` extend `BaseEntity` (`id`, `createdAt`, `updatedAt`); `User` uses
JPA `JOINED` inheritance and the login id is the phone number.

## Technology Stack

| Concern | Choice |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1 (Spring MVC, Spring Security, Spring Data JPA) |
| Views | Thymeleaf, Bootstrap 5, Leaflet.js, Chart.js |
| Database | MySQL 8, Flyway migrations (H2: file database for quick start, in-memory for tests) |
| AI | External LLM API via Spring `RestClient` |
| Build / tests | Maven wrapper, JUnit 5, Mockito, MockMvc |

## Getting Started

Requires JDK 21+. Maven is not needed (wrapper included).

```bash
# Quick start without MySQL (H2 file database, saved in ./data)
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2 -Dspring-boot.run.arguments=--app.h2.demo-data.enabled=true
# Windows:
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=h2' '-Dspring-boot.run.arguments=--app.h2.demo-data.enabled=true'

# With MySQL: copy .env.example to .env, fill in values, then
./mvnw spring-boot:run

# Quick start WITH demo data (Bangladesh farmers, experts, cases with photos, notifications)
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2,demo

# Run tests
./mvnw test
```

Open http://localhost:8080. The optional H2 demo data includes an Expert account
(`01755550001` / `TestOnly2026!`), Farmer accounts (`01755550002`–`01755550004` /
`FarmerTest2026!`), three nearby sample cases, and a test-only outbreak alert.
The sample prescriptions are placeholders, not real agricultural advice. H2 data
is saved in `data/cdran.mv.db` on your own computer, so accounts survive a restart; stop the app and delete
that file to start fresh. This quick start does not publish a public website, and accounts are not shared
between teammates' computers (use the shared Railway MySQL for that).

New expert accounts cannot log in until an admin approves them: log in as admin
(h2 profile: `01700000000` / `admin12345`), then Dashboard -> **Expert approvals** -> **Approve**.

Open http://localhost:8080.

> Windows: `mvnw.cmd` fails when the folder path contains `[` or `]` (e.g. `CSE [Code]`).
> Use Git Bash and `./mvnw` instead.

## Demo Accounts

Ready-made logins for every teammate. Start the app with the `h2` profile and they are created automatically
in your local database (never duplicated on restart):

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

| Log in as | Phone | Password |
|---|---|---|
| **Admin** | `01700000000` | `admin12345` |
| **Expert** | `01900000021` | `Demo@2026` |
| **Farmer** | `01900000011` | `Demo@2026` |
| **Field officer** | `01900000031` | `Demo@2026` |

These passwords are for local use only. With MySQL or Railway, set `DEMO_DATA_ENABLED=true` to create the demo
accounts, and `ADMIN_PHONE` / `ADMIN_PASSWORD` for the admin. On Railway always set your own `DEMO_PASSWORD`;
it replaces `Demo@2026`.

All demo accounts (every one except the admin uses the same demo password):

| Role | Name | Phone (login) |
|---|---|---|
| Farmer | Abdul Karim (Trishal, Mymensingh) | `01900000011` |
| Farmer | Rahima Begum (Shibganj, Bogura) | `01900000012` |
| Farmer | Mohammad Hasan (Jhikargachha, Jashore) | `01900000013` |
| Farmer | Shefali Khatun (Pirgachha, Rangpur) | `01900000014` |
| Farmer | Jamal Uddin (Chauddagram, Cumilla) | `01900000015` |
| Farmer | Nasima Akter (Boalmari, Faridpur) | `01900000016` |
| Expert (approved) | Dr. Nusrat Jahan, BARI | `01900000021` |
| Expert (approved) | Dr. Md. Rafiqul Islam, BRRI | `01900000022` |
| Expert (pending approval, cannot log in) | Tanvir Ahmed, BAU | `01900000023` |
| Field officer | Sumon Chandra Das | `01900000031` |
| Admin | System Admin | `ADMIN_PHONE` / `ADMIN_PASSWORD` (h2 profile: `01700000000` / `admin12345`) |

Demo data uses the reserved phone range `019000000xx`; `scripts/remove-demo-data.sql` deletes it.

## Deployment (Railway)

The app is deployed as a Docker image (`Dockerfile`, `railway.json`) with a Railway MySQL database and a
Railway Volume for uploaded photos. Step-by-step guide in Bengali: [DEPLOYMENT_BN.md](DEPLOYMENT_BN.md).
