# Crop Disease Reporting & Advisory Network

## Project Status

This repository contains the code & documentation for a CSE470 Software Engineering project.
Sprint 0 (foundation) is complete: project skeleton, MVC layout, role-based login, registration
and Bangla/English switching. Implemented so far: **F1 Disease Case Submission**, **F4 Case Tracking**
(status history, dashboard, notifications), **F7 Treatment Prescription**, **F10 Follow-up and
Recovery Check**, **F11 Outbreak Detection**, and **F21 Advisory Chatbot**.
The chatbot (`/chat`, farmers and field officers) first asks for English or Bangla, then answers questions
and crop photos through the OpenAI Chat Completions API, grounded in published knowledge-base articles.
Set `AI_API_KEY` and `AI_CHAT_MODEL` (a vision-capable model) in `.env` or Railway Variables, never in code.
Experts can attach or update a diagnosis and treatment instructions on a case. Outbreaks are flagged
when at least three expert-prescribed cases with the same disease are within 10 km and diagnosed within
30 days; the threshold, distance, and window are configurable with `app.outbreak.*` settings.
After a treatment is prescribed, farmers can submit repeat recovery updates for expert review; experts
can confirm recovery when the farmer reports the crop recovered.
Case photos are saved as files in `uploads/` (git-ignored);
the database stores only their paths. See [docs/roadmap.md](docs/roadmap.md) for the full plan and
[docs/class-diagram.md](docs/class-diagram.md) for the domain model.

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
2. **AI Disease Detection:** Analyze a leaf image through a planned AI/ML service
   and return a likely disease with a confidence score.
3. **Low-Confidence Escalation:** Route cases below a defined confidence
   threshold to the expert queue instead of presenting an unreliable result.
4. **Case Tracking:** Show case status, history, and notifications through stages
   such as submitted, AI-analyzed, under review, and resolved.
5. **Farm and Crop Profile Management:** Manage multiple fields, crops, planting
   dates, and soil type, with each case linked to a field.
6. **Expert Review Queue:** Prioritize cases using severity, confidence, and
   waiting time; allow an expert to claim, confirm, or correct a diagnosis.
7. **Treatment Prescription:** Attach a treatment plan containing product or
   organic options, dosage, schedule, and precautions.
8. **Diagnosis Feedback Loop:** Store expert corrections as labeled data for
   later AI accuracy measurement and model retraining.
9. **Expert Workload Balancing:** Assign cases by crop specialty and current
   workload, with reassignment when an expert does not respond in time.
10. **Follow-up and Recovery Check:** Let farmers submit recovery updates after
    an expert prescribes treatment; experts review each update and can confirm
    recovery when the farmer reports that the crop has recovered.
11. **Outbreak Detection:** Flag a possible outbreak when confirmed cases of the
    same disease in an area exceed a threshold within a time window.
12. **Regional Outbreak Map:** Display disease clusters, severity, and spread over
    time, with crop and disease filters.
13. **Location-Based Alerts:** Alert farmers growing an affected crop within a
    defined radius and provide preventive steps.
14. **Seasonal Risk Forecast:** Calculate a rule-based or basic statistical risk
    score for a region and crop using outbreak history and season.
15. **Analytics Dashboard:** Present trends by disease, region, crop, and month,
    together with AI accuracy and expert response time.
16. **Disease and Treatment Knowledge Base:** Provide a searchable library of
    symptoms, causes, prevention, and treatments managed by experts.
17. **Preventive Advisory Engine:** Generate crop-specific tips using a farmer's
    crops, growth stage, and current regional risk.
18. **Community Discussion Board:** Allow farmers to ask questions and experts
    to provide answers that may be marked as verified.
19. **Multilingual Support:** Plan the interface and advisories for Bangla and
    English, with content stored per language.
20. **Field Officer Verification and Moderation:** Support on-ground report
    verification and administrative handling of expert approval, flagged
    content, and duplicate or fake reports.

21. **Farmer Advisory Chatbot:** Answer farmers' questions in Bangla or English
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

## Technology Stack

| Concern | Choice |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1 (Spring MVC, Spring Security, Spring Data JPA) |
| Views | Thymeleaf, Bootstrap 5, Leaflet.js, Chart.js |
| Database | MySQL 8, Flyway migrations (H2 in-memory for tests / quick start) |
| AI | External LLM API via Spring `RestClient` |
| Build / tests | Maven wrapper, JUnit 5, Mockito, MockMvc |

## Getting Started

Requires JDK 21+. Maven is not needed (wrapper included).

```bash
# Quick start without MySQL (in-memory H2 database)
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
is local and in-memory; this quick start does not publish a public website.
Open http://localhost:8080.

> Windows: `mvnw.cmd` fails when the folder path contains `[` or `]` (e.g. `CSE [Code]`).
> Use Git Bash and `./mvnw` instead.

## Demo Accounts

Created by `DemoDataSeeder` when `DEMO_DATA_ENABLED=true` (or the `demo` profile). It never duplicates
data on restart. All demo accounts share one password: the value of `DEMO_PASSWORD`, or `Demo@2026`
if it is not set (local runs only - always set `DEMO_PASSWORD` on Railway).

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
