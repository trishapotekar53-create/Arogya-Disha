# Arogya Disha — Project Progress & Architecture Tracker

**Project Root:** `D:\Arogya Disha`  
**Last Updated:** 2026-12-03  
**Current Development Phase:** Priority 1 (Frontend GIS/GPS Map & Admin Facility Location Management) Implemented & Built — Awaiting approval for isolated dev DB & additive schema columns before backend changes and Priority 2.

---

## 1. Existing Architecture

Arogya Disha uses a 3-tier service architecture preserved across all enhancements:

```text
React 19 Frontend (port 3000)
   │  REST (Axios + JWT Bearer) & WebSocket/STOMP (SockJS /ws/screening)
   ▼
Spring Boot 3.5.16 Backend (Java 17, port 9000, package com.innovation.lombokprg)
   ├──► MySQL 8 Database (Spring Data JPA / Hibernate)
   └──► Python FastAPI AI Service (port 8000, RestClient)
```

### Frontend (`D:\Arogya Disha\frontend`)
- **Framework & Libraries:** React `^19.2.7` (`react-scripts 5.0.1`), `react-router-dom ^7.18.1`, `axios ^1.18.1`, `@stomp/stompjs ^7.3.0`, `sockjs-client ^1.6.1`, `chart.js ^4.5.1`, `react-icons ^5.7.0`, `sweetalert2`, `react-toastify`, Bootstrap 5.3.8 CDN in `public/index.html`.
- **i18n:** `LanguageContext.js` + `translations.js` + `LanguageSwitcher.jsx`.
- **API Client:** `src/api/api.js` (Axios instance with `baseURL: "http://localhost:9000/api"` and JWT `Authorization: Bearer <token>` request interceptor).
- **Route Guards:** `src/components/ProtectedRoute.jsx` (used in `App.js`) and unused duplicate `src/auth/ProtectedRoute.js`.
- **Layouts:**
  - `GuestLayout.js` (`/`, `/login`, `/register`, `/reg` -> `/register`)
  - `UserLayout.js` (`/user/*` — `CITIZEN` role)
  - `AshaLayout.js` (`/asha/*` — `ASHA` role)
  - `AdminLayout.js` (`/admin/*` — `ADMIN` role)
  - Standalone shell inside `FacilityStaffDashboard.jsx` (`/facility-staff/dashboard` — `FACILITY_STAFF` role)

### Backend (`D:\Arogya Disha\backend`)
- **Stack:** Spring Boot `3.5.16`, Java 17, Spring Security (JWT via `jjwt 0.11.5`, `BCryptPasswordEncoder`), Spring Data JPA, Spring Validation, Spring WebSocket (STOMP + SockJS), Lombok.
- **Security (`SecurityConfig.java`, `JwtAuthenticationFilter.java`, `JwtUtil.java`):**
  - Public endpoints: `POST /api/login`, `POST /api/users` (always forces role `CITIZEN`), `/ws/screening/**`, `OPTIONS /**`.
  - Role-gated endpoints for `ADMIN`, `ASHA`, `FACILITY_STAFF`, `CITIZEN` (and legacy `USER`).
- **Controllers (18):**
  - `UserController`, `MeController`, `HospitalController`, `HospitalResourceController`, `PatientController`, `AppintmentController`, `ScreeningRequestController`, `CareController`, `FacilityWorkflowController`, `FacilityStaffController`, `FacilityStaffAdminController`, `FacilityAvailabilityController`, `AshaController`, `AshaAdminController`, `BottleneckController`, `AnalyticsController`, `NotificationController`, `VideoSignalingController` (plus `service/AiTestController`).
- **Entities (12):**
  - `User` (with optional `assignedHospital` for `FACILITY_STAFF`), `Patient`, `Hospital` (already has `latitude` and `longitude`), `HospitalResource`, `FacilityServiceAvailability`, `ScreeningRequest`, `HealthScreening`, `Referral`, `Appointment`, `FollowUp`, `AppNotification`, plus `CareStatus` constants.

### Python FastAPI AI Service (`D:\Arogya Disha\ai-service`)
- **Stack:** FastAPI `0.115.12`, Uvicorn `0.34.2`, scikit-learn `1.6.1`, joblib `1.4.2`, numpy `2.2.4`, pydantic `2.11.3`.
- **Endpoints:** `GET /`, `GET /health`, `POST /predict` (dual-mode: `RandomForestClassifier` for operational bottleneck detection and `DecisionTreeClassifier` for preliminary patient screening risk), `GET /model-metrics`, `GET /feature-importance`.
- **Spring Boot Integration:** `MlClientConfig.java` (`mahacare.ml.url=http://localhost:8000`) used by `RiskPredictionService` (with local explainable fallback) and `BottleneckService`, plus `AiPredictionClient` (`ai.service.url`).

---

## 2. Existing Features & Role Permissions

| Role | Responsibilities & Existing Screens |
| :--- | :--- |
| **Guest (Public)** | Landing page (`Home.js`), Registration (`Register.js` -> creates `CITIZEN` only), Login (`Login.js` -> JWT auth + role redirect). |
| **CITIZEN (Patient)** | Dashboard (`UserDashboard.js`), Request ASHA Screening (`HealthScreening.jsx`), Video Screening (`VideoScreening.jsx` + `VideoCall.jsx`), View Hospitals (`ViewHospitals.js`), Care Info (`Booking.js`), My Appointments (`Mybooking.js`), My Referrals (`ViewReferral.js`), Profile (`UserProfile.js`), `NotificationBell.jsx`. |
| **ASHA** | Screening Dashboard (`AshaDashboard.js`), Screening Requests (`AshaScreeningRequests.jsx`), Assisted Video Screening & Referral Creation (`AshaVideoScreening.jsx`), Patient Management (`AshaPatientManagement.jsx`), Appointments & Facility Requests (`AshaAppointments.jsx`), Track Referrals (`ViewReferral.js`), AI Bottleneck Detection + Request Appointment (`BottleneckDetection.jsx` + `FacilityAppointmentRequest.jsx`). |
| **FACILITY_STAFF** | Dedicated workspace (`FacilityStaffDashboard.jsx`) scoped to `user.assignedHospital`: Overview, Service Availability (`FacilityServiceAvailability`), Pending Appointment Requests (Approve/Decline via `FacilityWorkflowController`), Facility Appointments, Incoming/Outgoing Referrals, Notifications. |
| **ADMIN** | Admin Dashboard (`Dashboard.js` — note: `AdminOverview.jsx` exists unrouted), Healthcare Facilities (`ViewHospitals.js`, `AddHospital.js`), Operational Resources (`AdminResources.jsx`), Facility Staff Management (`FacilityStaffManagement.jsx`), AI Bottleneck Detection (`BottleneckDetection.jsx`). |

---

## 3. Important API Endpoints

- **Auth & Profile:** `POST /api/login`, `POST /api/users`, `POST /api/logout`, `GET /api/me/patient`, `GET /api/me/dashboard`, `PUT /api/me/profile`, `GET /api/profile/{id}`, `PUT /api/profile/{id}`.
- **Hospitals & Resources:** `GET/POST /api/hospitals`, `GET/PUT/DELETE /api/hospitals/{id}`, `GET/POST/PUT/DELETE /api/resources/**`.
- **Screening Requests & Video:** `POST /api/screening-requests`, `GET /api/screening-requests/my`, `GET /api/screening-requests/pending`, `GET /api/screening-requests/assigned`, `POST /api/screening-requests/{id}/{accept|start|complete|cancel}`, STOMP `/app/video.signal` -> `/topic/video`.
- **Care Coordination:** `POST /api/care/screenings`, `GET /api/care/screenings/me`, `GET /api/care/screenings/{id}`, `GET /api/care/recommendations/{patientId}`, `POST/GET /api/care/referrals`, `PUT /api/care/referrals/{id}/status`, `POST/GET /api/care/appointments`, `POST/GET /api/care/followups`, `PUT /api/care/followups/{id}/status`, `GET /api/care/journey/{patientId}`, `GET /api/care/gaps`.
- **Facility Staff & Workflow:** `GET /api/facility-staff/me`, `GET/PUT /api/facility-staff/availability`, `GET /api/facilities/{hospitalId}/availability`, `POST/GET /api/facility-workflow/requests`, `PUT /api/facility-workflow/requests/{referralId}/decision`, `GET /api/facility-workflow/appointments`, `GET/POST /api/facility-workflow/referrals`, `GET /api/facility-workflow/patients`.
- **Admin Staff/ASHA:** `GET/POST /api/admin/facility-staff`, `GET/POST /api/admin/asha-workers`.
- **Notifications:** `GET /api/notifications`, `GET /api/notifications/unread-count`, `PUT /api/notifications/{id}/read` (also `/api/me/notifications`).
- **Bottleneck AI:** `POST /api/bottleneck/predict`, `GET /api/bottleneck/metrics`, `GET /api/bottleneck/features`, `GET /api/bottleneck/facilities`.

---

## 4. Database Configuration & Safety Status

- **Current Setting (`backend/src/main/resources/application.properties`):**
  - `spring.datasource.url=jdbc:mysql://localhost:3306/lombok`
  - `spring.jpa.hibernate.ddl-auto=update`
  - `server.port=9000`
  - `mahacare.ml.url=http://localhost:8000`
- **WARNING — DATABASE ISOLATION REQUIRED:** The copied project is still configured to connect to the `lombok` MySQL schema (the original project database) with `ddl-auto=update` and `DemoDataSeeder` enabled on startup. **Do not start the backend** until an isolated development database (e.g., `arogya_disha_dev`) is created and configured via an externalized/local profile or environment variables.
- **Credential Hygiene Note:** Plaintext database credentials are currently stored in `application.properties`, and `JwtUtil.java` contains a hardcoded signing secret. Never commit or expose secrets in documentation or logs.

---

## 5. Errors, Gaps & Incomplete Integrations Found (Phase 0)

1. **Database Isolation Risk:** Points to `jdbc:mysql://localhost:3306/lombok` instead of an isolated dev schema.
2. **Broken Asset Path in `AshaLayout.js`:** Line 285 uses `<img src="arogyadisha_asha_banner_illustration.png" ... />` without a leading `/`, causing broken image loading on nested `/asha/*` routes.
3. **`ProtectedRoute.jsx` Redirect Bug for `FACILITY_STAFF`:** `src/components/ProtectedRoute.jsx` handles `ADMIN` and `ASHA` redirects when unauthorized, but falls through to `/user/udash` for `FACILITY_STAFF` instead of `/facility-staff/dashboard`. Duplicate unused `src/auth/ProtectedRoute.js` also exists.
4. **No Interactive Map / Tap-to-Select / Reverse Geocoding:**
   - `AddHospital.js` only accepts manual latitude/longitude text inputs; no edit-facility location UI exists in `ViewHospitals.js`.
   - `FacilityWorkflowController` / `FacilityStaffDashboard.jsx` do not support interactive map location selection/confirmation on appointment approval.
   - `Mybooking.js`, `ViewReferral.js`, `AshaAppointments.jsx` only link out to external Google Maps URLs — no embedded interactive Leaflet/Google map, no distinction between unconfirmed vs confirmed appointment locations, and `Mybooking.js` exposes hospital address/GPS even when `status === "PENDING"`.
   - `DemoDataSeeder.java` seeds 5 facilities without `latitude` / `longitude` coordinates.
5. **Validation & Error-Handling Gaps:**
   - `UserController.insert(@RequestBody UserDto)` lacks `@Valid`; `UserServiceImpl.insert` only checks duplicate `username` (not email/phone) and throws generic `RuntimeException` (HTTP 500 instead of 409/400).
   - `HospitalController` lacks `@Valid` on `@RequestBody Hospital` and coordinate range checks; `HospitalServiceImpl` throws `RuntimeException` instead of `ResourceNotFoundException` (HTTP 404).
   - `SecurityConfig.java` does not explicitly set stateless session management, and `CorsConfig.java` only allows `http://localhost:3000` (while `WebSocketConfig` allows `3000`/`3001` and `BottleneckController` allows `3000`/`3001`/`5173`).
   - `Login.js` and `Register.js` and `AddHospital.js` still use browser `alert()` dialogs and `AshaDashboard.js` bypasses `src/api/api.js` with hardcoded `axios` calls to `http://localhost:9000/api`.
   - `api.js` hardcodes `baseURL` without `REACT_APP_API_URL` fallback and has no 401 response interceptor.
6. **UI & Routing Inconsistencies:**
   - Mixed branding ("MahaCare" in `Booking.js`, `HealthScreening.jsx`, `ViewReferral.js`, `Dashboard.js`, `GuestLayout.js` vs "Arogya Disha") and placeholder marketing stats on `Home.js`.
   - Mixed visual styles (custom CSS files vs Bootstrap utility classes; inconsistent color palettes; no shared design tokens for the target Purple `#6C4AB6` / Deep Purple `#50358C` / Soft Teal `#2E9C91` / `#F7F5FC` theme).
   - Unused/unrouted pages present (`AdminOverview.jsx`, `AshaWorkerManagement.jsx`, `AshaWorkersManagement.jsx`, `AshaCareWorkspace.jsx`, `CareJourney.js`, `ManageAppointment.js`, `Viewusers.js`, `Hospital/Patient/AddPatient.js`, `referral/AddReferral.js`).
7. **Git Repository State:**
   - No root `.git` repository in `D:\Arogya Disha`.
   - `D:\Arogya Disha\frontend\.git` exists with only the initial CRA commit (`8cc750c`) and untracked/modified application files.
8. **No Home-Page Chatbot:** Floating FAQ/guidance chatbot is not yet implemented.

---

## 6. Tracking Ledger

- **Files Modified:**
  - `PROJECT_PROGRESS.md`
  - `frontend/package.json` & `frontend/package-lock.json` (`leaflet@^1.9.4`, `react-leaflet@^5.0.0`)
  - `frontend/src/pages/Hospital/AddHospital.js` (replaced manual lat/lng inputs with `InteractiveLocationMap`, inline validation & loading states)
  - `frontend/src/pages/Hospital/ViewHospitals.js` (added `FacilityLocationsMap`, role-gated Admin `Edit Location` modal via `<dialog>`, preserved existing hospital details)
- **Files Created:**
  - `frontend/src/components/map/leafletFix.js`
  - `frontend/src/components/map/geocoding.js`
  - `frontend/src/components/map/InteractiveLocationMap.jsx`
  - `frontend/src/components/map/FacilityLocationsMap.jsx`
  - `frontend/src/components/map/MapComponents.css`
- **New Dependencies:**
  - `leaflet@^1.9.4`
  - `react-leaflet@^5.0.0`
- **Database Changes:** None yet (awaiting isolated dev DB setup & additive schema approval).
- **Features Completed:**
  - **Priority 1 (Frontend):** Interactive Leaflet + OpenStreetMap location picker (click/tap, draggable marker, place search, "Use My Current Location" GPS + permission/timeout/unavailable fallbacks, Nominatim reverse geocoding with non-blocking fallback, Confirm/Change Location) + Admin Add Facility & View/Edit Facility Location UI.
- **Tests Performed:**
  - `npm run build` in `D:\Arogya Disha\frontend`: Passed cleanly (0 errors, 0 ESLint warnings in new/modified Priority 1 files).
  - End-to-end backend/runtime tests: Not yet run (pending isolated MySQL database configuration).
- **Remaining Tasks (Implementation Plan by Priority):**
  1. **Priority 1 — Interactive GIS/GPS Map & Admin Facility Location Management:**
     - Install `leaflet` + `react-leaflet@^5.0.0`.
     - Build reusable `InteractiveLocationMap` (tap-to-select, draggable marker, "Use My Current Location" GPS + permission/error fallback, Nominatim reverse geocoding + search with non-blocking fallback, Confirm/Change Location) and `FacilityLocationsMap` (multi-marker facility viewer).
     - Integrate into Admin `AddHospital.js` (replace manual lat/lng typing) and `ViewHospitals.js` (show all facilities on map + edit/update existing facility location via `PUT /api/hospitals/{id}`).
     - Add backend coordinate validation & `Hospital` additive location metadata (upon user DB approval).
  2. **Priority 2 — ASHA Facility Map & Appointment Location Confirmation:**
     - Add `FacilityLocationsMap` view in ASHA workspace (`AshaAppointments.jsx` / facility directory) showing real registered facilities by level/type.
     - Add additive location confirmation columns on `Appointment` (`confirmedLatitude`, `confirmedLongitude`, `confirmedAddress`, `locationConfirmed`, `locationUpdatedAt`) and update `FacilityWorkflowController` + `CareCoordinationService` + `FacilityStaffDashboard.jsx` so Facility Staff select/confirm location on the map during approval.
     - Update `Mybooking.js` so patients see the confirmed location map + marker + GPS directions ONLY when `locationConfirmed` / approved (never exposing unconfirmed destinations as confirmed).
  3. **Priority 3 — Floating Chatbot:**
     - Build reusable rule-based `ArogyaChatbot` widget (bottom-right floating icon, modern chat panel, welcome + quick-reply suggestions, role guidance, clear history, fallback, medical safety guardrails) mounted in `GuestLayout` and authenticated layouts.
  4. **Priority 4 — Professional UI/UX Redesign:**
     - Create `src/styles/tokens.css` & shared UI components (`#6C4AB6`, `#50358C`, `#EEE8FA`, `#FFFFFF`, `#DDF4F0`, `#2E9C91`, `#F7F5FC`, `#28243A`, `#777387`), unify branding to Arogya Disha, remove fake marketing stats on `Home.js`, fix `AshaLayout.js` relative image path, and apply consistent styling across all dashboards/modals/forms.
  5. **Priority 5 — Authentication, Validation & Integration Fixes:**
     - Add `@Valid` & email/phone/password/coordinate validation in backend DTOs/controllers + proper 400/404/409 responses.
     - Fix `ProtectedRoute.jsx` redirect for `FACILITY_STAFF`, enforce `SessionCreationPolicy.STATELESS`, replace raw `axios` in `AshaDashboard.js` with `api.js`, add 401 token-expiry interceptor + env-aware `REACT_APP_API_URL`, and route `AshaWorkerManagement` / `AdminOverview` cleanly if needed.
  6. **Priority 6 — AI Integration Verification & Complete System Testing:**
     - Verify FastAPI (`:8000`) <-> Spring Boot (`:9000`) <-> MySQL (`arogya_disha_dev`) <-> React (`:3000`) end-to-end across all 4 roles, GIS/GPS, appointment confirmation, chatbot, notifications, validation, and responsive viewports.
- **Exact Next Step:**
  Build Priority 1 frontend GIS/GPS map components & Admin facility location integration, and obtain user confirmation for isolated dev DB (`arogya_disha_dev`) + additive schema columns before running/modifying backend database entities.
