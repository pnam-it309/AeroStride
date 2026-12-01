# Security Policy

## Supported Versions

Security updates are applied to the latest `main` branch of **AeroStride**.

| Branch / Version | Supported |
| ---------------- | --------- |
| `main` (latest)  | :white_check_mark: |
| Older commits    | :x: |

## Reporting a Vulnerability

If you discover a security vulnerability in AeroStride, please **do not** disclose it in a public GitHub issue.

Instead, report it privately using one of the following methods:

1. **GitHub Security Advisories:** Navigate to the **Security** tab of this repository and click **Report a vulnerability**.
2. **Direct Contact:** Reach out to the repository maintainer (`@pnam-it309`) with:
   - A clear description of the vulnerability and affected component (`BE/`, `FE/`, `mobile/`, or CI/CD).
   - Steps to reproduce or a minimal proof of concept.
   - Potential impact and any suggested remediation.

## Response Timeline

- **Acknowledgment:** Within 48 hours of receiving your report.
- **Triage & Fix:** Critical and high-severity vulnerabilities are prioritized for immediate patching on `main`.
- **Disclosure:** Once a fix is verified and released, we will coordinate responsible disclosure and credit the reporter if desired.

## Automated Security Scanning

This repository continuously monitors code and dependencies using:
- **GitHub CodeQL** (Java & JavaScript/TypeScript static analysis)
- **Dependabot** (automated dependency security alerts & updates)
- **Secret Scanning** (credential leak prevention)
