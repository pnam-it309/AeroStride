# Contributing to AeroStride

Thank you for your interest in contributing to **AeroStride**! This document outlines the workflow, coding standards, and verification steps for contributing to the repository.

## Project Structure

- `BE/` — Spring Boot 3 (Java 17, Gradle) REST API, WebSocket chat, VNPay integration, and AI advisor
- `FE/` — Vue 3 + Vuetify + Vite storefront and admin POS dashboard
- `mobile/` — Expo / React Native mobile application
- `mcp-server/` — Model Context Protocol server utilities

## Getting Started

1. Fork the repository and create a feature branch from `main`:
   ```bash
   git checkout -b feat/your-feature-name
   ```
2. Install dependencies for the workspace you are modifying:
   - **Frontend (`FE/`):** `cd FE && npm install && npm run dev`
   - **Backend (`BE/`):** `cd BE && ./gradlew bootRun`
   - **Mobile (`mobile/`):** `cd mobile && npm install && npm start`

## Coding & Commit Guidelines

- Follow [Conventional Commits](https://www.conventionalcommits.org/) for commit messages (e.g., `feat(fe): ...`, `fix(be): ...`, `docs: ...`).
- Keep changes focused and avoid breaking existing business logic or API contracts.
- Never commit secrets, `.env` files, or local build artifacts.

## Testing & Verification

Before opening a Pull Request, make sure all relevant checks pass locally:

- **Frontend:**
  ```bash
  cd FE && npm run test -- --run && npm run build
  ```
- **Backend:**
  ```bash
  cd BE && ./gradlew test
  ```

## Pull Request Process

1. Ensure your branch is up to date with `main`.
2. Fill out the Pull Request template with a clear summary, linked issue(s), and testing evidence.
3. Wait for CI checks (GitHub Actions, CodeQL, Qodana, SonarCloud) to pass before requesting review.

## Code of Conduct

All contributors are expected to follow our [Code of Conduct](CODE_OF_CONDUCT.md).
