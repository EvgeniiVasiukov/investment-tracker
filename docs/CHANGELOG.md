# Changelog

All notable changes to Investment Tracker will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.9.0] - 2026-11-30

### Read-only Frontend MVP

This release introduces the first functional web interface for Investment Tracker, connecting the frontend to the existing backend microservices through the API Gateway.

### Added

- React and TypeScript frontend application powered by Vite.
- UI foundation based on Tailwind CSS and shadcn/ui.
- Application layout and navigation.
- Centralized HTTP client with JWT authentication and API error handling.
- Login and logout functionality.
- Authentication state management and protected routes.
- Read-only Portfolio Overview page.
- Investment Dashboard displaying financial and portfolio performance metrics.
- Credit Overview page displaying loan details, outstanding balance and repayment progress.
- Credit payment history, including regular and early repayments.
- Loading, empty and error states.
- Retry functionality for failed data requests.
- Local frontend development configuration and API Gateway proxy integration.

### Changed

- Extended Investment Tracker from a backend-only system to a full-stack application.
- Updated project documentation to reflect the frontend architecture and local development workflow.

### Validation

- Verified authentication and protected route behavior.
- Verified portfolio, dashboard and credit data retrieval through the API Gateway.
- Verified credit payment history using regular and early repayments.
- Verified loading, empty and error states within the supported scenarios.
- Successfully completed ESLint validation and production build.

### Known Limitations

- Portfolio and credit management operations are not yet available through the UI.
- User registration is currently available only through the backend API.
- Credit Service supports only one credit per user.
- Dashboard aggregation does not yet support currency conversion.
- Dashboard requests may fail when a user has no credit.
- Dashboard empty state handling requires further backend improvements.
- Refresh tokens and persistent session management are not yet implemented.
- Automated frontend end-to-end tests are not yet implemented.

### Previous Releases

Detailed changelog entries for versions prior to 0.9.0 have not been maintained in this file.
