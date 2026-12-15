## [2.1.3](https://github.com/pnam-it309/AeroStride/compare/v2.1.2...v2.1.3) (2026-12-15)


### Bug Fixes

* **all:** close remaining security, checkout, doi-tra, crm chat, mcp, i18n, and test gaps ([710f27f](https://github.com/pnam-it309/AeroStride/commit/710f27f1bb931165cedd40fa7a6ff8fdc06c341b))

## [2.1.2](https://github.com/pnam-it309/AeroStride/compare/v2.1.1...v2.1.2) (2026-12-15)


### Bug Fixes

* **be:** sync missing entity columns in Flyway V7 migration for MySQL validate ([757ac4b](https://github.com/pnam-it309/AeroStride/commit/757ac4be8e05d1d5259053afb83edc1bca3befef))

## [2.1.1](https://github.com/pnam-it309/AeroStride/compare/v2.1.0...v2.1.1) (2026-12-15)


### Bug Fixes

* **all:** harden commerce reliability, security, mobile/web sync, i18n, and CI verification ([c1b2eca](https://github.com/pnam-it309/AeroStride/commit/c1b2eca228bee080641babfe411dea22319e7e82))

# [2.1.0](https://github.com/pnam-it309/AeroStride/compare/v2.0.0...v2.1.0) (2026-12-14)


### Features

* **v2.0.1:** wire self-hosted media gallery, checkout idempotency, and mobile vi/en switcher ([8507ca2](https://github.com/pnam-it309/AeroStride/commit/8507ca27f35b49b13b10e01fd282052e7455f568))

# [2.0.0](https://github.com/pnam-it309/AeroStride/compare/v1.55.3...v2.0.0) (2026-12-14)


* feat!: release AeroStride v2.0.0 (self-hosted media storage, inventory reservation, VNPay IPN, idempotency, Mobile i18n, MCP v2) ([f17d3c3](https://github.com/pnam-it309/AeroStride/commit/f17d3c3ee1cb30f7944d378675ab5d51860003fa))


### BREAKING CHANGES

* AeroStride v2.0.0 introduces Flyway V5 schema (media_asset, inventory_reservation, idempotency_record), enforces server-side checkout shipping & inventory reservation semantics, restricts Swagger/Prometheus endpoints to ADMIN by default, and adds principal-scoped Idempotency-Key and VNPay IPN endpoints.

## [1.55.3](https://github.com/pnam-it309/AeroStride/compare/v1.55.2...v1.55.3) (2026-12-14)


### Bug Fixes

* **security:** harden pagination sortBy/size bounds and escape JSON-LD script output ([f5560b6](https://github.com/pnam-it309/AeroStride/commit/f5560b6bd94288f7e92c75139850fd4be7676a70))

## [1.55.2](https://github.com/pnam-it309/AeroStride/compare/v1.55.1...v1.55.2) (2026-12-14)


### Bug Fixes

* replace hardcoded about/store data with real BE logic and unify shipping constants ([d8e5f3a](https://github.com/pnam-it309/AeroStride/commit/d8e5f3a8fafe1b86a0d406406cf853bdc7f5ce19))

## [1.55.1](https://github.com/pnam-it309/AeroStride/compare/v1.55.0...v1.55.1) (2026-12-14)


### Bug Fixes

* **security:** harden social auth, disabled accounts, chat IDOR, logout blacklist, shipping & token refresh ([7a21df0](https://github.com/pnam-it309/AeroStride/commit/7a21df045febd124d91be69b4138972fb45ad792))

# [1.55.0](https://github.com/pnam-it309/AeroStride/compare/v1.54.1...v1.55.0) (2026-12-14)


### Features

* **i18n,ui:** split pure VI/EN locales with header language switcher and unify 38px admin filter pixel alignment ([f2a527d](https://github.com/pnam-it309/AeroStride/commit/f2a527d6d649d53b98dce50a926b50ca0e7cec98))

## [1.54.1](https://github.com/pnam-it309/AeroStride/compare/v1.54.0...v1.54.1) (2026-12-14)


### Bug Fixes

* **sonar:** eliminate remaining security findings (S2245, S6504) and deduplicate security error writer ([ce7201d](https://github.com/pnam-it309/AeroStride/commit/ce7201d1c1e194a97667548f1da1d846a7884836))

# [1.54.0](https://github.com/pnam-it309/AeroStride/compare/v1.53.2...v1.54.0) (2026-12-14)


### Features

* add BE/FE i18n, SOLID error handling & structured logging, and fix SonarCloud security issues ([c520542](https://github.com/pnam-it309/AeroStride/commit/c5205421d01691a778cf110a72628b11d84a20ea))

## [1.53.2](https://github.com/pnam-it309/AeroStride/compare/v1.53.1...v1.53.2) (2026-12-14)


### Bug Fixes

* resolve POS QR import, nginx camera policy, test compose, and repo hygiene ([ea32c45](https://github.com/pnam-it309/AeroStride/commit/ea32c4563a812c4b77a7436291f2a73de826b59e))

## [1.53.1](https://github.com/pnam-it309/AeroStride/compare/v1.53.0...v1.53.1) (2026-12-14)


### Bug Fixes

* **ci:** retry Gradle downloads on 429 and enable Buildx GHA cache in CD ([dee8062](https://github.com/pnam-it309/AeroStride/commit/dee80629b94b9878e36a7403fbd1d860c85423c6))

# [1.53.0](https://github.com/pnam-it309/AeroStride/compare/v1.52.2...v1.53.0) (2026-12-14)


### Features

* harden security, unify Admin UI, add Playwright admin suite, and fix all dependencies ([0e38754](https://github.com/pnam-it309/AeroStride/commit/0e38754ebca1d227313605263981f5c1791dc105))

## [1.52.2](https://github.com/pnam-it309/AeroStride/compare/v1.52.1...v1.52.2) (2026-12-01)


### Bug Fixes

* **seo:** proxy product sitemap on Vercel, unblock sitemap in robots.txt, and include CMS articles & accurate Product JSON-LD ([f7c0fd8](https://github.com/pnam-it309/AeroStride/commit/f7c0fd8d4ac32a45c78c1b9f463466b66100ddd4))

## [1.52.1](https://github.com/pnam-it309/AeroStride/compare/v1.52.0...v1.52.1) (2026-12-01)


### Bug Fixes

* **sonar:** resolve all 48 Reliability issues (th scope, input labels, void promise, linear sanitization/email checks) ([6ffd786](https://github.com/pnam-it309/AeroStride/commit/6ffd786d0a7223daa7f94d9e8838b9d29c3dc1bf))

# [1.52.0](https://github.com/pnam-it309/AeroStride/compare/v1.51.0...v1.52.0) (2026-12-01)


### Features

* implement complete P0, P1, P2 roadmap features (OTP reset, address CRUD, contact inbox, VNPay auto-cancel, RMA, stock log, compare, wishlist sync, review reply, loyalty, back-in-stock, CMS) ([0916c90](https://github.com/pnam-it309/AeroStride/commit/0916c90c96540286ea9bb6cfc99c842d32c1a249))

# [1.51.0](https://github.com/pnam-it309/AeroStride/compare/v1.50.0...v1.51.0) (2026-12-01)


### Features

* **fe:** upgrade lively admin login, add admin command palette & header tools, and add customer size guide & recently viewed ([a1c2038](https://github.com/pnam-it309/AeroStride/commit/a1c203898308f2bdf6542a6104c930fa95fb11be))

# [1.50.0](https://github.com/pnam-it309/AeroStride/compare/v1.49.0...v1.50.0) (2026-12-01)


### Features

* **fe:** complete review photo upload, help search, store locator map, promo links, and toast notifications ([29f3de1](https://github.com/pnam-it309/AeroStride/commit/29f3de1f5186742cc1e47b9552ca6c15370a807a))

# [1.49.0](https://github.com/pnam-it309/AeroStride/compare/v1.48.0...v1.49.0) (2026-12-01)


### Features

* **be:** add database keepalive ping job and /api/v1/cron/ping-db endpoint ([2646447](https://github.com/pnam-it309/AeroStride/commit/2646447cf531f976adc063b3b3e3fb1d6881376f))

# [1.48.0](https://github.com/pnam-it309/AeroStride/compare/v1.47.0...v1.48.0) (2026-12-01)


### Features

* **fe:** unify customer storefront in Warm Alabaster and Sage palette ([f513807](https://github.com/pnam-it309/AeroStride/commit/f513807f8e6e7773155bdcac065c6eb546a79442))

# [1.47.0](https://github.com/pnam-it309/AeroStride/compare/v1.46.10...v1.47.0) (2026-12-01)


### Features

* **fe:** redesign customer storefront in Swiss Modernism 2.0 and unify admin theme ([2b21487](https://github.com/pnam-it309/AeroStride/commit/2b21487be847810745b6d6813296a203e007b0b5))

## [1.46.10](https://github.com/pnam-it309/AeroStride/compare/v1.46.9...v1.46.10) (2026-12-01)


### Bug Fixes

* **quality:** resolve all SonarCloud issues across FE and mobile ([3fd241a](https://github.com/pnam-it309/AeroStride/commit/3fd241a797dc74a0075a76666602e9136c0c5cb2))

## [1.46.9](https://github.com/pnam-it309/AeroStride/compare/v1.46.8...v1.46.9) (2026-11-02)


### Bug Fixes

* **quality:** resolve remaining SonarCloud issues across FE, BE, and mobile ([c8f7ab3](https://github.com/pnam-it309/AeroStride/commit/c8f7ab3298f03e882e7ba648d04ea82cddff1ccf))

## [1.46.8](https://github.com/pnam-it309/AeroStride/compare/v1.46.7...v1.46.8) (2026-11-02)


### Bug Fixes

* **quality:** resolve 274 SonarCloud issues across FE, BE, mobile, and configs ([744de7c](https://github.com/pnam-it309/AeroStride/commit/744de7ce088f688d73bbe7bddfec05fd6ae468dc))

## [1.46.7](https://github.com/pnam-it309/AeroStride/compare/v1.46.6...v1.46.7) (2026-11-02)


### Bug Fixes

* **ci:** restore official actions/ tags in sonar.yml ([cf2efd4](https://github.com/pnam-it309/AeroStride/commit/cf2efd4cee17366d014834750e42dd7185af0e36))

## [1.46.6](https://github.com/pnam-it309/AeroStride/compare/v1.46.5...v1.46.6) (2026-11-02)


### Bug Fixes

* **mcp:** resolve TypeScript type declarations and SonarQube lint rules ([43e02c8](https://github.com/pnam-it309/AeroStride/commit/43e02c8c2550296eeac95d355babe92b099a137b))

## [1.46.5](https://github.com/pnam-it309/AeroStride/compare/v1.46.4...v1.46.5) (2026-11-02)


### Bug Fixes

* **mcp:** harden CORS origin filtering and set request body limit ([f71c911](https://github.com/pnam-it309/AeroStride/commit/f71c91143241f9b612e5f8459481cfc87bab03a8))

## [1.46.4](https://github.com/pnam-it309/AeroStride/compare/v1.46.3...v1.46.4) (2026-11-02)


### Bug Fixes

* **security:** resolve SonarCloud rating E by defusing bcrypt literals and hardening configs ([8fa818b](https://github.com/pnam-it309/AeroStride/commit/8fa818bd51fc0cbf8d279fdafc1804c964d2e0c4))

## [1.46.3](https://github.com/pnam-it309/AeroStride/compare/v1.46.2...v1.46.3) (2026-11-02)


### Bug Fixes

* **security:** resolve SonarCloud pinned SHA, secret expansion, path traversal, and PRNG issues ([30f5e59](https://github.com/pnam-it309/AeroStride/commit/30f5e593e11c5a817e087f1a8fed792de4d06ea0))

## [1.46.2](https://github.com/pnam-it309/AeroStride/compare/v1.46.1...v1.46.2) (2026-11-02)


### Bug Fixes

* **ci:** fix AdminBanHangServiceImpl syntax, SonarCloud Action, Node 22 for EAS, and tsconfig resolution ([89be816](https://github.com/pnam-it309/AeroStride/commit/89be81628e1ac9a4aa43f0f28c7820d23e884f97))

## [1.46.1](https://github.com/pnam-it309/AeroStride/compare/v1.46.0...v1.46.1) (2026-11-02)


### Bug Fixes

* **security:** resolve SonarCloud blockers, secret scans, random generators, and log disclosures ([2b172a3](https://github.com/pnam-it309/AeroStride/commit/2b172a34f7d860d77c6b8409b3b22994011672dd))

# [1.46.0](https://github.com/pnam-it309/AeroStride/compare/v1.45.7...v1.46.0) (2026-11-02)


### Features

* **infra:** integrate Prometheus, Grafana, cAdvisor monitoring and Sonar analysis ([5d12eb5](https://github.com/pnam-it309/AeroStride/commit/5d12eb53cbc185153be6e5ce3376f34ad4c5deb3))

## [1.45.7](https://github.com/pnam-it309/AeroStride/compare/v1.45.6...v1.45.7) (2026-10-26)


### Bug Fixes

* **core:** resolve Qodana warnings - NullableProblems, StreamAPI, imports, type safety ([b902e4c](https://github.com/pnam-it309/AeroStride/commit/b902e4c619b2dc57a639f219b161c525d7dedfce))

## [1.45.6](https://github.com/pnam-it309/AeroStride/compare/v1.45.5...v1.45.6) (2026-10-26)


### Bug Fixes

* **ci:** sync package-lock.json with axios 1.20.0 in FE and mobile ([7929604](https://github.com/pnam-it309/AeroStride/commit/7929604887af0681f07165b6fa08354a9a1daa31))

## [1.45.5](https://github.com/pnam-it309/AeroStride/compare/v1.45.4...v1.45.5) (2026-10-26)


### Bug Fixes

* **ci:** switch Qodana to community linter to eliminate mandatory cloud token failure ([da9b63c](https://github.com/pnam-it309/AeroStride/commit/da9b63c10c9a5bbfbcb6e70d1c507c728d54e783))

## [1.45.4](https://github.com/pnam-it309/AeroStride/compare/v1.45.3...v1.45.4) (2026-10-26)


### Bug Fixes

* **sec:** bump axios to 1.20.0 and resolve regex duplicate characters in phone validations ([07537e9](https://github.com/pnam-it309/AeroStride/commit/07537e9b1ceddec3d3b9394243a54a06c643d71d))

## [1.45.3](https://github.com/pnam-it309/AeroStride/compare/v1.45.2...v1.45.3) (2026-10-26)


### Bug Fixes

* **quality:** resolve Qodana code smells and fix duplicate artifact in CI ([2260e8f](https://github.com/pnam-it309/AeroStride/commit/2260e8f196a3dbd3c207028b6cf10f7f397cddca))

## [1.45.2](https://github.com/pnam-it309/AeroStride/compare/v1.45.1...v1.45.2) (2026-10-20)


### Bug Fixes

* **ci:** resolve Qodana code quality issues and add auto-heal workflow ([0faebc9](https://github.com/pnam-it309/AeroStride/commit/0faebc9e183d393d8b7974819fec38d9d2b52495))

## [1.45.1](https://github.com/pnam-it309/AeroStride/compare/v1.45.0...v1.45.1) (2026-08-21)


### Bug Fixes

* **ci:** serialize mobile builds and make release-info commit race-safe ([3a5e1ee](https://github.com/pnam-it309/AeroStride/commit/3a5e1ee99ef9b64d537c0a041c9f52908eba6a55))

# [1.45.0](https://github.com/pnam-it309/AeroStride/compare/v1.44.0...v1.45.0) (2026-08-21)


### Features

* **mobile:** configure EAS Update (OTA) with preview/production channels ([a406bdc](https://github.com/pnam-it309/AeroStride/commit/a406bdca084cc59855026bc9300ad42b32a9f7f0))

# [1.44.0](https://github.com/pnam-it309/AeroStride/compare/v1.43.0...v1.44.0) (2026-08-21)


### Features

* **mobile:** add EAS workflow for manual Android builds ([68ee82e](https://github.com/pnam-it309/AeroStride/commit/68ee82ede80a727ebc9be54484b173d9c9a0d06a))

# [1.43.0](https://github.com/pnam-it309/AeroStride/compare/v1.42.7...v1.43.0) (2026-08-21)


### Features

* **mobile:** in-app update modal + auto-updating APK link in README ([85d9d00](https://github.com/pnam-it309/AeroStride/commit/85d9d009bcefd936149f094df87c1992612d2449))

## [1.42.7](https://github.com/pnam-it309/AeroStride/compare/v1.42.6...v1.42.7) (2026-08-20)


### Bug Fixes

* **ci:** pass EXPO_TOKEN env to eas build step ([20d42c5](https://github.com/pnam-it309/AeroStride/commit/20d42c5384e2b4add745185b04374bd6cdacb885))

## [1.42.6](https://github.com/pnam-it309/AeroStride/compare/v1.42.5...v1.42.6) (2026-08-20)


### Bug Fixes

* **mobile:** configure backend API URL to https://aerostride.onrender.com ([cde18b5](https://github.com/pnam-it309/AeroStride/commit/cde18b52c0793206175e99ab32fe798934318c9a))

## [1.42.4](https://github.com/pnam-it309/AeroStride/compare/v1.42.3...v1.42.4) (2026-08-19)


### Bug Fixes

* update chat management, customer chat, sales services and order pages on DUC_FIX ([9fd91be](https://github.com/pnam-it309/AeroStride/commit/9fd91be594254dd4722da2c0f7c82d872b17114b))

## [1.42.3](https://github.com/pnam-it309/AeroStride/compare/v1.42.2...v1.42.3) (2026-08-17)


### Bug Fixes

* isolate product filter state per order tab in POS ([3e9563c](https://github.com/pnam-it309/AeroStride/commit/3e9563c88831aefed8f738e73164f405f650142b))

## [1.42.2](https://github.com/pnam-it309/AeroStride/compare/v1.42.1...v1.42.2) (2026-08-17)


### Bug Fixes

* remove returned orders tab, fix quick add customer in POS, and fix AI quiz step jumping ([c611280](https://github.com/pnam-it309/AeroStride/commit/c6112801489b896295ca6c446a13e62216d4ba27))

## [1.42.1](https://github.com/pnam-it309/AeroStride/compare/v1.42.0...v1.42.1) (2026-08-17)


### Bug Fixes

* **auth:** assign QUAN_LY role to 5 admin accounts and ensure manager redirect on login ([c632c90](https://github.com/pnam-it309/AeroStride/commit/c632c90fae3c6b3631d37433074f83efd9494376))

# [1.42.0](https://github.com/pnam-it309/AeroStride/compare/v1.41.0...v1.42.0) (2026-08-17)


### Features

* standardize edit icons, fix statistics and schedule pagination, synchronize typography across admin modules, and optimize websocket messaging ([9ba2d4b](https://github.com/pnam-it309/AeroStride/commit/9ba2d4ba73d265e2e8c575ae81c4803fd8871fe2))

# [1.41.0](https://github.com/pnam-it309/AeroStride/compare/v1.40.0...v1.41.0) (2026-08-17)


### Features

* enhance customer chat draggable FAB and fix staff schedule view ([c68f85a](https://github.com/pnam-it309/AeroStride/commit/c68f85a80ed8449f37f621bec96192ca6b5e491a))

# [1.40.0](https://github.com/pnam-it309/AeroStride/compare/v1.39.0...v1.40.0) (2026-08-15)


### Features

* enhance QR scanning and export for product variants in POS sales ([d8a8b78](https://github.com/pnam-it309/AeroStride/commit/d8a8b78430cffc9dea068a93ee71a8fad421e89a))

# [1.39.0](https://github.com/pnam-it309/AeroStride/compare/v1.38.0...v1.39.0) (2026-08-15)


### Features

* Bổ sung tính năng xếp ca tự động ([99b5424](https://github.com/pnam-it309/AeroStride/commit/99b54242b5efc1edf1634a3385f812e35f6761c6))

# [1.38.0](https://github.com/pnam-it309/AeroStride/compare/v1.37.5...v1.38.0) (2026-08-15)


### Features

* optimize admin management, unify history views, and enhance customer chat ([9c447ba](https://github.com/pnam-it309/AeroStride/commit/9c447ba83cb4d424852b1dd240d4314750477aa4))

## [1.37.5](https://github.com/pnam-it309/AeroStride/compare/v1.37.4...v1.37.5) (2026-08-12)


### Bug Fixes

* resolve 6 customer-facing bugs ([d1325b3](https://github.com/pnam-it309/AeroStride/commit/d1325b395b751da296b9eec92a1fb9bdb05365c3))

## [1.37.4](https://github.com/pnam-it309/AeroStride/compare/v1.37.3...v1.37.4) (2026-08-12)


### Bug Fixes

* **websocket:** remove duplicate addEndpoint calls causing 405 Method Not Allowed on SockJS POST requests ([9a97a35](https://github.com/pnam-it309/AeroStride/commit/9a97a359f19abada4f9e363309c7f7656bcb12b7))

## [1.37.3](https://github.com/pnam-it309/AeroStride/compare/v1.37.2...v1.37.3) (2026-08-12)


### Bug Fixes

* **be:** resolve Java compilation error in VaiTro.java for Docker gradle build ([38151a2](https://github.com/pnam-it309/AeroStride/commit/38151a221907f40deb0bdf67bb229b2ef02f324e))

## [1.37.2](https://github.com/pnam-it309/AeroStride/compare/v1.37.1...v1.37.2) (2026-08-12)


### Bug Fixes

* **websocket:** sanitize SockJS URL scheme to prevent SyntaxError wss is not allowed ([a749cc7](https://github.com/pnam-it309/AeroStride/commit/a749cc70e59f5efa209cddc3fcdc99ab138ad19f))

## [1.37.1](https://github.com/pnam-it309/AeroStride/compare/v1.37.0...v1.37.1) (2026-08-12)


### Bug Fixes

* **websocket:** update Nginx connection_upgrade proxy and STOMP brokerURL ([0245b7c](https://github.com/pnam-it309/AeroStride/commit/0245b7cc6ee70ddaafa987c73484201fde5e9f52))

# [1.37.0](https://github.com/pnam-it309/AeroStride/compare/v1.36.2...v1.37.0) (2026-08-12)


### Features

* **auth/seo:** standardize 3 core roles (QUAN_LY, NHAN_VIEN, KHACH_HANG) and optimize SEO sitemap ([97b571c](https://github.com/pnam-it309/AeroStride/commit/97b571cdeaa86a6f4a2f70bc5bd365c878e79451))

## [1.36.2](https://github.com/pnam-it309/AeroStride/compare/v1.36.1...v1.36.2) (2026-08-10)


### Bug Fixes

* update product variants, schema seeds, cart drawer and order details on DUC_FIX ([bdbfa50](https://github.com/pnam-it309/AeroStride/commit/bdbfa506ca6dade3a942736145409271a9b50add))

## [1.36.1](https://github.com/pnam-it309/AeroStride/compare/v1.36.0...v1.36.1) (2026-08-08)


### Bug Fixes

* update validation, customer/employee requests, and UI assets on DUC_FIX ([1fd54bd](https://github.com/pnam-it309/AeroStride/commit/1fd54bdcdd7b3fd9a5220fe851493c2a2597bf48))

# [1.36.0](https://github.com/pnam-it309/AeroStride/compare/v1.35.0...v1.36.0) (2026-08-08)


### Features

* **system:** remove api keys, fix sorting and quick-add customer flows, add AI recommendation quiz, optimize order states and shift handover ([50325ec](https://github.com/pnam-it309/AeroStride/commit/50325ec7c5e4b56e32cf82d3e18927b31356d7f5))

# [1.35.0](https://github.com/pnam-it309/AeroStride/compare/v1.34.0...v1.35.0) (2026-08-05)


### Bug Fixes

* **fe:** resolve product image display issue and unsplash URLs ([6b47365](https://github.com/pnam-it309/AeroStride/commit/6b47365fc9f443f7706a615bc825b3b9f9741df3))


### Features

* complete order statuses, chat image upload, product reviews, checkout address picker, and fix module MIME type issue ([08330be](https://github.com/pnam-it309/AeroStride/commit/08330bef03dbd4cf2ed074fa19ae395dc4f785ea))

# [1.34.0](https://github.com/pnam-it309/AeroStride/compare/v1.33.0...v1.34.0) (2026-08-05)


### Features

* **fe:** add vercel.json for SPA route rewrites ([bd17dea](https://github.com/pnam-it309/AeroStride/commit/bd17dea4389cbcf45dd67c11465ab2370caa57ee))

# [1.33.0](https://github.com/pnam-it309/AeroStride/compare/v1.32.1...v1.33.0) (2026-08-05)


### Features

* **be:** add 14-min keep-alive cron job and public ping API endpoint ([e000cad](https://github.com/pnam-it309/AeroStride/commit/e000cad3f1153e86571065cf1b0fa873071bb374))

## [1.32.1](https://github.com/pnam-it309/AeroStride/compare/v1.32.0...v1.32.1) (2026-08-05)


### Bug Fixes

* update BE/FE modules, statistics date range and documentation on DUC_FIX ([8ebc891](https://github.com/pnam-it309/AeroStride/commit/8ebc8914955ef3a08106f6cee9339632ee18917e))
* update invoice details mapper, response and product form on DUC_FIX ([18fdab0](https://github.com/pnam-it309/AeroStride/commit/18fdab0b2dec98a9c675d00cf3bfba01b623953a))

# [1.32.0](https://github.com/pnam-it309/AeroStride/compare/v1.31.2...v1.32.0) (2026-08-04)


### Features

* **fe:** add client registration UI and route ([1ae0e51](https://github.com/pnam-it309/AeroStride/commit/1ae0e51b61d67e5894f866c7cc16ddfbc5c7ace8))

## [1.31.2](https://github.com/pnam-it309/AeroStride/compare/v1.31.1...v1.31.2) (2026-08-04)


### Performance Improvements

* **be:** optimize background jobs schedule to off-peak daily maintenance and allow root health check ([f8cbb61](https://github.com/pnam-it309/AeroStride/commit/f8cbb61afc3d6d7bdb09a1bf2ca6236cefa4b619))

## [1.31.1](https://github.com/pnam-it309/AeroStride/compare/v1.31.0...v1.31.1) (2026-08-04)


### Bug Fixes

* **be:** add env.dev and env to dotenv search list to fix SERVER_PORT placeholder resolution ([dbb5258](https://github.com/pnam-it309/AeroStride/commit/dbb525810a1d04c78bab257656876d92d6875848))

# [1.31.0](https://github.com/pnam-it309/AeroStride/compare/v1.30.6...v1.31.0) (2026-08-04)


### Features

* **lich-lam-viec:** add staff shift handover view, filter staff work schedule, and fix gradle build error ([88c7422](https://github.com/pnam-it309/AeroStride/commit/88c7422fe6653e5dea289deda877134f3a0c65f8))

## [1.30.6](https://github.com/pnam-it309/AeroStride/compare/v1.30.5...v1.30.6) (2026-08-02)


### Bug Fixes

* update address service, customer dialogs and product form styles on DUC_FIX ([37ed7bd](https://github.com/pnam-it309/AeroStride/commit/37ed7bd05c831cea68016e9f007c19c02a8d4651))

## [1.30.5](https://github.com/pnam-it309/AeroStride/compare/v1.30.4...v1.30.5) (2026-08-02)


### Bug Fixes

* update KhachHangForm.vue ([a88b525](https://github.com/pnam-it309/AeroStride/commit/a88b525945bb02af0cec8e2bbea1f79092d0760d))
* update source code and bug fixes on branch DUC_FIX ([ab2c38d](https://github.com/pnam-it309/AeroStride/commit/ab2c38d14eea6324182a563c32cf1f65b31b1289))

## [1.30.4](https://github.com/pnam-it309/AeroStride/compare/v1.30.3...v1.30.4) (2026-08-01)


### Bug Fixes

* update online cart and product data ([98ce14b](https://github.com/pnam-it309/AeroStride/commit/98ce14b536a7e5d4106e0a26702b7908ec254d8c))

## [1.30.3](https://github.com/pnam-it309/AeroStride/compare/v1.30.2...v1.30.3) (2026-07-27)


### Bug Fixes

* **pos:** ensure all pending pos orders in CHO_XAC_NHAN are returned without loaiDon restrictions to preserve cart items on reload ([7278660](https://github.com/pnam-it309/AeroStride/commit/7278660ef4fd15e0ccfb45074ea7a714ecb9add9))
* **pos:** hide zero-stock items in product search dropdown and reset customer form on removal without deleting order ([160ad01](https://github.com/pnam-it309/AeroStride/commit/160ad010a7c940d549a6963b283fced84e437141))
* **pos:** update POS sales service and components to preserve pending orders and filter zero-stock products ([c70bad1](https://github.com/pnam-it309/AeroStride/commit/c70bad170e34f80ec247521090feecc07b3ebe56))

## [1.30.2](https://github.com/pnam-it309/AeroStride/compare/v1.30.1...v1.30.2) (2026-07-27)


### Bug Fixes

* **pos:** ensure all pending pos orders are retrieved on reload and preserve cart/stock on customer removal ([00c475e](https://github.com/pnam-it309/AeroStride/commit/00c475ed5bd129681914e255e2196b342a91b040))

## [1.30.1](https://github.com/pnam-it309/AeroStride/compare/v1.30.0...v1.30.1) (2026-07-27)


### Bug Fixes

* **pos:** resolve missing active state in customer address modal by mapping GHN codes to names and binding default address ID ([c586479](https://github.com/pnam-it309/AeroStride/commit/c5864798f3d8b0a8295f5e27b897a5d5c0dbb00a))

# [1.30.0](https://github.com/pnam-it309/AeroStride/compare/v1.29.1...v1.30.0) (2026-07-27)


### Features

* **pos:** filter out zero stock products from pos search list ([ab0b773](https://github.com/pnam-it309/AeroStride/commit/ab0b77378d008b1267cc87ed429c2b4791004b27))

## [1.29.1](https://github.com/pnam-it309/AeroStride/compare/v1.29.0...v1.29.1) (2026-07-27)


### Bug Fixes

* correct active state logic in address modal ([f2beeb2](https://github.com/pnam-it309/AeroStride/commit/f2beeb2cb720a072001f1f1eaca4f3e46e3b314d))

# [1.29.0](https://github.com/pnam-it309/AeroStride/compare/v1.28.0...v1.29.0) (2026-07-27)


### Bug Fixes

* **pos:** fix cascaded address binding and auto trigger GHN shipping fee calculation ([b562914](https://github.com/pnam-it309/AeroStride/commit/b5629147a39b757cef145ca95817968d13e4ce94))
* **pos:** fix duplicated active address status and remove star default icon in CustomerAddressModal ([2632ac2](https://github.com/pnam-it309/AeroStride/commit/2632ac258aa15be63c3c3622879fe27d753a4638))
* **pos:** include customer primary address in list and highlight currently applied address in modal ([e38f247](https://github.com/pnam-it309/AeroStride/commit/e38f247d045a24c243990813db00788090db458a))
* **pos:** resolve cascaded address dropdown binding and prevent legacy address set-default 404 error ([ae84181](https://github.com/pnam-it309/AeroStride/commit/ae841810c150e56b7a140abb08b356e14b72ac96))


### Features

* **pos:** implement customer address auto-fill and address book modal ([606d234](https://github.com/pnam-it309/AeroStride/commit/606d234951e603277f9d6b43edb7c182dd8419e7))

# [1.28.0](https://github.com/pnam-it309/AeroStride/compare/v1.27.7...v1.28.0) (2026-07-26)


### Features

* **checkout:** enhance POS and online checkout flow with VNPay repay and product image gallery ([91ab4b9](https://github.com/pnam-it309/AeroStride/commit/91ab4b9419bec56169bfeabe15254ad5ee3e15e0))

## [1.27.7](https://github.com/pnam-it309/AeroStride/compare/v1.27.6...v1.27.7) (2026-07-25)


### Bug Fixes

* **be:** automatically select and attach highest discount voucher on recalculateTotalAndDiscount ([4f784e6](https://github.com/pnam-it309/AeroStride/commit/4f784e6d9ad027e6363c12c0f5e7319cd4feeef7))
* **be:** include full phieuGiamGia entity in POS invoice response to display exact minimum order value ([7b82280](https://github.com/pnam-it309/AeroStride/commit/7b82280b0557820375074a8816eadc236d1598f1))
* **pos:** automatically apply highest discount voucher whenever cart total updates without manual click ([a46acf9](https://github.com/pnam-it309/AeroStride/commit/a46acf9377f2207291c1633135309dc461ae9201))
* **pos:** dynamically recalculate and auto-apply best eligible voucher when cart items or quantities change ([6249ed0](https://github.com/pnam-it309/AeroStride/commit/6249ed006cb89d8233752223a9fa4845901e8d82))
* **pos:** format voucher title cleanly without raw UUID string ([79e435e](https://github.com/pnam-it309/AeroStride/commit/79e435e0fcaac8473dff87fc653448612e3398b9))
* **pos:** render voucher ticket card with stub above suggestion banner in OrderSummaryPanel ([1edeb4f](https://github.com/pnam-it309/AeroStride/commit/1edeb4ff8521bb72f7dc2d85506a92f90b4b69bc))
* **pos:** resolve minimum order value display error by looking up donHangToiThieu from voucher list ([4268999](https://github.com/pnam-it309/AeroStride/commit/42689996d71326f7b51f5feb0d6d733ed99fc135))

## [1.27.6](https://github.com/pnam-it309/AeroStride/compare/v1.27.5...v1.27.6) (2026-07-25)


### Bug Fixes

* **ban-hang:** khac phuc loi 400 Bad Request khi tao nhanh khach hang tai quay ([0344614](https://github.com/pnam-it309/AeroStride/commit/03446147729fc85a54180f8fe49cb9ae875754e0))
* **be:** add @Slf4j to AdminKhachHangServiceImpl to fix compilation error ([d119bbe](https://github.com/pnam-it309/AeroStride/commit/d119bbe880670ab6d1035c15e0704648d0a64117))
* **be:** guarantee unique fallback email for quick customer creation to fix 409 Conflict ([8dff1d1](https://github.com/pnam-it309/AeroStride/commit/8dff1d1690de98f244e024e082ddc0324ca286e5))
* **be:** handle IllegalArgumentException in GlobalExceptionHandler and clarify VNPay max amount limit error ([141b612](https://github.com/pnam-it309/AeroStride/commit/141b6129478c141cfa560e17e533406e5e18c44e))
* **be:** resolve getAnhSanPhams compilation error in AdminHoaDonMapper ([fbe95dc](https://github.com/pnam-it309/AeroStride/commit/fbe95dc84759d3f2bf210a9261f6bc091d4ff294))
* **bienthe:** update local variant status reactively upon switch toggle without requiring page refresh ([bf7f7ff](https://github.com/pnam-it309/AeroStride/commit/bf7f7ff6ba16b55b35e0338f44f3e31d6e13131e))
* **fe:** convert address select inputs to autocomplete to allow search typing ([77b9300](https://github.com/pnam-it309/AeroStride/commit/77b9300d0211afb574d3b75c7938869c12f97ad4))
* **fe:** extend error toast duration to 8s and display detailed server error messages for VNPay ([adee898](https://github.com/pnam-it309/AeroStride/commit/adee898116e05ac9d138b91f743442504b596d5f))
* **hoadon:** resolve product thumbnail image mapping fallback and render with SafeProductImage ([ae113eb](https://github.com/pnam-it309/AeroStride/commit/ae113eb2be551a3cfbcb1fec81ed84105e9a4724))
* **hoadon:** use v-img for product thumbnail rendering matching counter sales cart table ([e7c53cc](https://github.com/pnam-it309/AeroStride/commit/e7c53ccdb89291625bf69eb3e700afc1e992bbc8))
* **pos:** auto pass shipping receiver info and set default address for customer upon checkout ([5b8cdaf](https://github.com/pnam-it309/AeroStride/commit/5b8cdaf4570e1159cc84b9e84959be29f6585e71))
* **pos:** auto sync customer name and phone from shipping receiver when customer is not explicitly selected ([f92e893](https://github.com/pnam-it309/AeroStride/commit/f92e893bf2b2ff44166ca60db2461f7f97029962))
* **pos:** handle fallback customer phone and auto reset VNPay modal on checkout error ([1f00c38](https://github.com/pnam-it309/AeroStride/commit/1f00c389f632360c3ad9df650b894db77bd2a88f))
* **san-pham:** cap nhat logic validation trung ten, cau truc ma SKU va them quet QR camera ([77c5841](https://github.com/pnam-it309/AeroStride/commit/77c58416e6804b93c1c33ea5ea2b5a0ed37eac0e))

## [1.27.5](https://github.com/pnam-it309/AeroStride/compare/v1.27.4...v1.27.5) (2026-07-21)


### Bug Fixes

* bo sung bieu do, sua gg thong ke, ban hang online ([af6ce7d](https://github.com/pnam-it309/AeroStride/commit/af6ce7d234b52dd2c633f104a0eba74b37c986ba))

## [1.27.4](https://github.com/pnam-it309/AeroStride/compare/v1.27.3...v1.27.4) (2026-07-15)


### Bug Fixes

* sua giao dien lich lam viec ([55c8e4a](https://github.com/pnam-it309/AeroStride/commit/55c8e4afc4699dccae9327e86dc9b18c6fa365ae))

## [1.27.3](https://github.com/pnam-it309/AeroStride/compare/v1.27.2...v1.27.3) (2026-07-14)


### Bug Fixes

* expand product image columns ([b857d98](https://github.com/pnam-it309/AeroStride/commit/b857d985eddf5e4be9f96bfc31d1de863b8ab1ca))

## [1.27.2](https://github.com/pnam-it309/AeroStride/compare/v1.27.1...v1.27.2) (2026-07-14)


### Bug Fixes

* design UI bán hàng ([35172e8](https://github.com/pnam-it309/AeroStride/commit/35172e81d10c663c5bd80c52a8535da07821ad11))
* hien thi o input, button, khung ([ad0bd08](https://github.com/pnam-it309/AeroStride/commit/ad0bd08792680a7a0f262d6e921c3b0cd2747f61))

## [1.27.1](https://github.com/pnam-it309/AeroStride/compare/v1.27.0...v1.27.1) (2026-07-11)


### Bug Fixes

* ban hang qr and product attribute flows ([7d3e571](https://github.com/pnam-it309/AeroStride/commit/7d3e5711499f8df8fc8c260faab3e16b7f1caf5f))
* open sales qr camera directly ([09bc2d3](https://github.com/pnam-it309/AeroStride/commit/09bc2d33689c75be9e1a10ac1ec14203ef0bdd3c))
* use active order for sales qr scan ([37f78a9](https://github.com/pnam-it309/AeroStride/commit/37f78a99f00c15d3c74e96d3fd5d8d16d604c245))

# [1.27.0](https://github.com/pnam-it309/AeroStride/compare/v1.26.5...v1.27.0) (2026-07-09)


### Features

* Integrate GHN shipping fee and return fee ([7119843](https://github.com/pnam-it309/AeroStride/commit/7119843edcd181f6be3a5d3cf65774a24267a41a))

## [1.26.5](https://github.com/pnam-it309/AeroStride/compare/v1.26.4...v1.26.5) (2026-07-07)


### Bug Fixes

* Tìm kiếm , lọc, pgg màn bán hàng ([9421da1](https://github.com/pnam-it309/AeroStride/commit/9421da1d3f1e0b6343af30b96a3a652b9b272be9))

## [1.26.4](https://github.com/pnam-it309/AeroStride/compare/v1.26.3...v1.26.4) (2026-07-04)


### Bug Fixes

* update giao dien ban hang 3/7 ([9c2329e](https://github.com/pnam-it309/AeroStride/commit/9c2329ee8abe111514a1a10c9a20fec4022adff4))

## [1.26.3](https://github.com/pnam-it309/AeroStride/compare/v1.26.2...v1.26.3) (2026-07-03)


### Bug Fixes

* update stock using Modifying native query and fix UI voucher alignment ([3649374](https://github.com/pnam-it309/AeroStride/commit/3649374ae0de2c58fa80a51f1e714b71d067d0bc))

## [1.26.2](https://github.com/pnam-it309/AeroStride/compare/v1.26.1...v1.26.2) (2026-07-03)


### Bug Fixes

* logic san pham, ban hang va them cot so luong ([60b8ace](https://github.com/pnam-it309/AeroStride/commit/60b8ace80c2ce84311a920cc15b3349c3e45e6a1))

## [1.26.1](https://github.com/pnam-it309/AeroStride/compare/v1.26.0...v1.26.1) (2026-06-29)


### Bug Fixes

* **BE:** resolve POS checkout status issue, list sorting, and missing customer code ([0aa4c8a](https://github.com/pnam-it309/AeroStride/commit/0aa4c8a6aaa99761f8412cb89a904e5531066949))

# [1.26.0](https://github.com/pnam-it309/AeroStride/compare/v1.25.3...v1.26.0) (2026-06-27)


### Features

* fix lỗi lịch ([8913830](https://github.com/pnam-it309/AeroStride/commit/891383031d23f669048a5cca3a4468e711299d72))

## [1.25.3](https://github.com/pnam-it309/AeroStride/compare/v1.25.2...v1.25.3) (2026-06-26)


### Bug Fixes

* cap nhat luong ban hang tai quay ngay 2026-06-26 ([4740bee](https://github.com/pnam-it309/AeroStride/commit/4740bee4b1939feb6a3b35a632cdf05d535dd471))

## [1.25.2](https://github.com/pnam-it309/AeroStride/compare/v1.25.1...v1.25.2) (2026-06-20)


### Bug Fixes

* **fe:** fix voucher display format, auto-apply best voucher on cart changes, clear shipping address on customer remove, reset receivedAmount on order switch, and auto-save shipping address as default for newly created customers ([f4db965](https://github.com/pnam-it309/AeroStride/commit/f4db965f5734422f294197f32beff5b330a30932))

## [1.25.1](https://github.com/pnam-it309/AeroStride/compare/v1.25.0...v1.25.1) (2026-06-17)


### Bug Fixes

* resolve Vue UI warnings, fix flyway migrations, and remove generated files from tracking ([c010776](https://github.com/pnam-it309/AeroStride/commit/c010776d43b9314c8e8cdc74d565c6c03b48627a))

# [1.25.0](https://github.com/pnam-it309/AeroStride/compare/v1.24.0...v1.25.0) (2026-06-17)


### Features

* implement normalized master-variant architecture to prevent duplicate product names ([b6ba4b0](https://github.com/pnam-it309/AeroStride/commit/b6ba4b078affa63b24565fc2867adffcfb569c2c))

# [1.24.0](https://github.com/pnam-it309/AeroStride/compare/v1.23.3...v1.24.0) (2026-06-17)


### Features

* Quản lý lịch ([f2ad41c](https://github.com/pnam-it309/AeroStride/commit/f2ad41ce63c90629e5c7d3c07eb089e765200e0c))

## [1.23.3](https://github.com/pnam-it309/AeroStride/compare/v1.23.2...v1.23.3) (2026-06-15)


### Bug Fixes

* **sanpham:** optimize APIs and fix duplicate validation check ([cbd0f94](https://github.com/pnam-it309/AeroStride/commit/cbd0f9428df38bae5278bcefd03165e04f4635f0))

## [1.23.2](https://github.com/pnam-it309/AeroStride/compare/v1.23.1...v1.23.2) (2026-06-12)


### Bug Fixes

* resolve ui latency issues, fix image caching and url extraction ([990b4ff](https://github.com/pnam-it309/AeroStride/commit/990b4ffdc5ef70c74d42b0abefea665f28735156))

## [1.23.1](https://github.com/pnam-it309/AeroStride/compare/v1.23.0...v1.23.1) (2026-06-11)


### Bug Fixes

* **fe:** fix KhachHang syntax error and add validation for KhachHangForm ([301fbc6](https://github.com/pnam-it309/AeroStride/commit/301fbc6810a871876cfe86f35caf03dfe71512e8))

# [1.23.0](https://github.com/pnam-it309/AeroStride/compare/v1.22.0...v1.23.0) (2026-06-08)


### Bug Fixes

* Update toast notification message when adding product to cart ([046b415](https://github.com/pnam-it309/AeroStride/commit/046b415f172b1ec3d7df87d0ddee82e460e71c64))


### Features

* Fix barcode scanner NaN width bug, fix duplicate customer UI, upgrade auto voucher best-fit logic ([d843c21](https://github.com/pnam-it309/AeroStride/commit/d843c21b889c485cb67eaa26f48fb314e32d024f))

# [1.22.0](https://github.com/pnam-it309/AeroStride/compare/v1.21.0...v1.22.0) (2026-06-08)


### Features

* **ui:** update status reason label and notification color ([a7fa1aa](https://github.com/pnam-it309/AeroStride/commit/a7fa1aa587984834563fe293d427520ffda5c495))

# [1.21.0](https://github.com/pnam-it309/AeroStride/compare/v1.20.0...v1.21.0) (2026-06-06)


### Features

* add mobile application ([fd4853e](https://github.com/pnam-it309/AeroStride/commit/fd4853eb61b7a925ba8905a6c4829519f858f998))

# [1.20.0](https://github.com/pnam-it309/AeroStride/compare/v1.19.0...v1.20.0) (2026-06-03)


### Features

* **product:** update SanPhamForm and configuration files ([8d558a0](https://github.com/pnam-it309/AeroStride/commit/8d558a020d30a2952e83fe306cc930435a85174e))

# [1.19.0](https://github.com/pnam-it309/AeroStride/compare/v1.18.0...v1.19.0) (2026-06-03)


### Features

* hoàn thiện tính  năng ADD sản phẩm ([c69c9f4](https://github.com/pnam-it309/AeroStride/commit/c69c9f4c062aaf4c97f1df688bdcd142ae508462))

# [1.18.0](https://github.com/pnam-it309/AeroStride/compare/v1.17.4...v1.18.0) (2026-06-03)


### Features

* **fullstack:** update KhachHang, PhieuGiamGia, SanPham, and Docker configurations ([ae5abce](https://github.com/pnam-it309/AeroStride/commit/ae5abceb30ded1ac3d7d188f4957c2a6b175da04))

## [1.17.4](https://github.com/pnam-it309/AeroStride/compare/v1.17.3...v1.17.4) (2026-05-30)


### Bug Fixes

* **BE:** provide default values for AI properties to prevent PlaceholderResolutionException on startup ([93c920b](https://github.com/pnam-it309/AeroStride/commit/93c920b1ebd9f677c88609393f4537c70df9d4c2))

## [1.17.3](https://github.com/pnam-it309/AeroStride/compare/v1.17.2...v1.17.3) (2026-05-30)


### Bug Fixes

* **BE:** add BOM to developmentOnly configuration ([758db51](https://github.com/pnam-it309/AeroStride/commit/758db517d2ad613c85340a788d5eb38bb4767e1f))

## [1.17.2](https://github.com/pnam-it309/AeroStride/compare/v1.17.1...v1.17.2) (2026-05-30)


### Bug Fixes

* **BE:** add BOM platform to all configurations to fix lombok resolution ([9c9c26f](https://github.com/pnam-it309/AeroStride/commit/9c9c26f629bfbcd6e1b81e689b0a46ed14f4c29e))

## [1.17.1](https://github.com/pnam-it309/AeroStride/compare/v1.17.0...v1.17.1) (2026-05-30)


### Bug Fixes

* **BE:** migrate from dependency-management plugin to gradle native BOM to fix CI build on gradle 9.3.1 ([bf040c9](https://github.com/pnam-it309/AeroStride/commit/bf040c91e84a17ee95eff13f366995c3427ed44a))

# [1.17.0](https://github.com/pnam-it309/AeroStride/compare/v1.16.0...v1.17.0) (2026-05-30)


### Features

* **BE:** add dynamic sitemap generator for products ([170814e](https://github.com/pnam-it309/AeroStride/commit/170814e2094649e59627e67a334bd0fbd997509d))

# [1.16.0](https://github.com/pnam-it309/AeroStride/compare/v1.15.1...v1.16.0) (2026-05-30)


### Features

* **SEO:** implement basic SEO with meta tags, robots.txt and sitemap ([5aeb316](https://github.com/pnam-it309/AeroStride/commit/5aeb31645710d3112b7be3594b61445e88fc45ef))

## [1.15.1](https://github.com/pnam-it309/AeroStride/compare/v1.15.0...v1.15.1) (2026-05-29)


### Bug Fixes

* update UI and fix bugs ([2e1031b](https://github.com/pnam-it309/AeroStride/commit/2e1031bb4759ceead521ebe5c232fecc32bfdb89))

# [1.15.0](https://github.com/pnam-it309/AeroStride/compare/v1.14.0...v1.15.0) (2026-05-27)


### Features

* update invoice UI, payment history, and discount rules ([cdf12ab](https://github.com/pnam-it309/AeroStride/commit/cdf12abda15d19c3fb11a714a05105beea21c443))

# [1.14.0](https://github.com/pnam-it309/AeroStride/compare/v1.13.1...v1.14.0) (2026-05-25)


### Features

* Add MongoDB configuration ([8044891](https://github.com/pnam-it309/AeroStride/commit/804489151304ce2d8bbcf85ea4a1cfce317ff327))

## [1.13.1](https://github.com/pnam-it309/AeroStride/compare/v1.13.0...v1.13.1) (2026-05-21)


### Bug Fixes

* **repo:** remove invalid HQL inline comments in AdminThongKeRepository ([7642457](https://github.com/pnam-it309/AeroStride/commit/76424577b70b80c5310ecfb765b90042d90fa6a3))

# [1.13.0](https://github.com/pnam-it309/AeroStride/compare/v1.12.2...v1.13.0) (2026-05-21)


### Features

* integrate AI chat/search, add new frontend pages and update tests ([d37e6a0](https://github.com/pnam-it309/AeroStride/commit/d37e6a099c16a5ebd356df127435d74f4a31164c))

## [1.12.2](https://github.com/pnam-it309/AeroStride/compare/v1.12.1...v1.12.2) (2026-05-19)


### Bug Fixes

* **fe:** Khắc phục lỗi định tuyến SPA và loại bỏ hardcode các tiền tố mặc định ([570db06](https://github.com/pnam-it309/AeroStride/commit/570db06c105e5dc8e601364f487bcd9e1dc2c6ba))

## [1.12.1](https://github.com/pnam-it309/AeroStride/compare/v1.12.0...v1.12.1) (2026-05-19)


### Bug Fixes

* **core:** Sửa lỗi job chạy lặp lại liên tục và cải tiến giao diện hiển thị sản phẩm ([f268b71](https://github.com/pnam-it309/AeroStride/commit/f268b718e6354f470b1b53ac389c5ac971cc31c3))

# [1.12.0](https://github.com/pnam-it309/AeroStride/compare/v1.11.0...v1.12.0) (2026-05-19)


### Features

* **schedule-chat:** Trien khai lich lam viec va bo sung components hien thi card ([a2a31ac](https://github.com/pnam-it309/AeroStride/commit/a2a31ac10955a73e9325f31b331c87d3a7af7cd7))

# [1.11.0](https://github.com/pnam-it309/AeroStride/compare/v1.10.2...v1.11.0) (2026-05-19)


### Bug Fixes

* **auth:** Khac phuc loi vong lap redirect vo han tren trang dang nhap Admin ([2d3a0b8](https://github.com/pnam-it309/AeroStride/commit/2d3a0b8c91b99d393c7a9069e7073acf9d47b702))
* **chat:** Cau hinh mui gio Viet Nam va hien thi thong bao tiep nhan cuoc tro chuyen ([a274c07](https://github.com/pnam-it309/AeroStride/commit/a274c07055e65e5c2c694abb98739ab57d6d2577))
* **chat:** Chi tang so thong bao tin nhan khi nhan tin nhan moi tu nguoi khac ([face9fc](https://github.com/pnam-it309/AeroStride/commit/face9fc3942cdf8c4ff80add60a91eb4c68ab7d5))
* **chat:** Khac phuc loi giat lag va vang khoi tin nhan noi bo khi chat ([a93095b](https://github.com/pnam-it309/AeroStride/commit/a93095b0bf52e1036843daa7faa4281e3096966d))
* **chat:** Ngan chan ro ri tin nhan noi bo giua cac Nhan vien den giao dien Khach hang ([4719b9b](https://github.com/pnam-it309/AeroStride/commit/4719b9b53d20cb742436cf4dc7d7d450776cbdf4))
* **chat:** Reset lich su chat va lam sach state xac thuc khi dang xuat ([262028f](https://github.com/pnam-it309/AeroStride/commit/262028f7c0c946f4e42f436f92fc9136c7fb913d))
* **router:** Giai quyet triet de loi truy cap luc duoc luc khong cua /admin/login ([73a329e](https://github.com/pnam-it309/AeroStride/commit/73a329e3ff6a05381232fc83e8c6c1f8c2775e7f))


### Features

* **ai-chat:** Bo sung cac case chat bot cho chat lieu, ton kho va khuyen mai ([a6f6755](https://github.com/pnam-it309/AeroStride/commit/a6f675506459ef282a6766253a19426745a57284))
* **ai-chat:** Them co che Bot quy tac (Rule-based) du phong thong minh khi Gemini gap loi 429 hoac khong cau hinh key ([6eb0b2f](https://github.com/pnam-it309/AeroStride/commit/6eb0b2f89bd04b102bf1e151f16330f009349cab))
* **ai-chat:** Them quy tac tu dong sua loi JSON va bo sung case chao hoi ([3a34e83](https://github.com/pnam-it309/AeroStride/commit/3a34e83e06357c82cac3abf21dcd8330faa69338))
* **auth:** Phan vung router he thong va thiet lap guard ngan Khach hang truy cap Admin ([c68ebc2](https://github.com/pnam-it309/AeroStride/commit/c68ebc24a96b35046c92ebd194fe0143b16e4ec1))
* **auth:** Refactor router guards to utilize APP_ROLES constants ([7c762d2](https://github.com/pnam-it309/AeroStride/commit/7c762d203fe0474098428cb0a515f62240e56de1))
* **chat:** Cap nhat lay anh dai dien nguoi dung hoac default Facebook avatar ([6331c58](https://github.com/pnam-it309/AeroStride/commit/6331c585b667c86ec801c71c500313c2bbef2a37))
* **chat:** Cấu hình phân biệt nhiều Khách vãng lai và đếm số lượng tin nhắn chờ ([11ca8e5](https://github.com/pnam-it309/AeroStride/commit/11ca8e5130e1920ab5c45bd7fa17da90580bf08a)), closes [#A3D5](https://github.com/pnam-it309/AeroStride/issues/A3D5)
* **chat:** Loai bo thanh progress bar tren top bar cho tat ca yeu cau lien quan den chat ([d97380a](https://github.com/pnam-it309/AeroStride/commit/d97380a0e8d22375b0df0f5176bb87455179f0a3))
* **schedule:** Trien khai luong nghiep vu thuc te cho lich lam viec va import Excel ([689a05f](https://github.com/pnam-it309/AeroStride/commit/689a05f99bb3b2847357a1eb117c9b87bc4b0f40))


### Performance Improvements

* **ai-chat:** Them co che loc tu khoa san pham va Xoay tua API Keys de giai quyet triet de loi 429 ([5cfe089](https://github.com/pnam-it309/AeroStride/commit/5cfe089d4ef8cdd3b703181a5ea85cd991d3408f))

## [1.10.2](https://github.com/pnam-it309/AeroStride/compare/v1.10.1...v1.10.2) (2026-05-18)


### Bug Fixes

* **docker:** Di chuyen app.jar ra ngoai thu muc app de tranh bi ghi de boi volume ([ff3845e](https://github.com/pnam-it309/AeroStride/commit/ff3845e61d23998004cddfd225eef484da5af680))

## [1.10.1](https://github.com/pnam-it309/AeroStride/compare/v1.10.0...v1.10.1) (2026-05-18)


### Bug Fixes

* **fe/chat:** Ngan chan ro ri tin nhan noi bo cua nhan vien sang phia khach hang ([ba0edbf](https://github.com/pnam-it309/AeroStride/commit/ba0edbfe450e816074215d3285eb43c5c44e380c))

# [1.10.0](https://github.com/pnam-it309/AeroStride/compare/v1.9.0...v1.10.0) (2026-05-18)


### Bug Fixes

* **fe/dot-giam-gia:** Sửa lỗi 400 Bad Request khi tải thuộc tính lọc sản phẩm ([d112c94](https://github.com/pnam-it309/AeroStride/commit/d112c942f9bc6439281b887387f9c70feb3bbe66))
* **san-pham:** Xử lý trùng lặp biến thể sản phẩm hoạt động ([b0a9ac3](https://github.com/pnam-it309/AeroStride/commit/b0a9ac358b2e913c960632fcec3356ce2f49d102))


### Features

* **core:** Hoàn thiện các tính năng tối ưu hóa hiệu năng, bảo mật và trải nghiệm quản lý biến thể ([3e151ee](https://github.com/pnam-it309/AeroStride/commit/3e151ee722f42a56d0d919661b90ddc759933b41))
* **fe/phieu-giam-gia:** Định dạng số tiền bằng dấu chấm phân tách phần nghìn ([dcf4884](https://github.com/pnam-it309/AeroStride/commit/dcf4884293674ab55a8ac56fd3f0ba7d01f137ce))


### Performance Improvements

* **discount:** Toi uu hoa Eager Fetch cho danh sach bien the dot giam gia ([ba9885a](https://github.com/pnam-it309/AeroStride/commit/ba9885a84c592dac2a7ee9870c9ff06c1a5d91f2))
* **discount:** Toi uu hoa N+1 query va sua loi mui gio cua dot giam gia ([6fcaf1e](https://github.com/pnam-it309/AeroStride/commit/6fcaf1eb816a61f4074350af445185288350e74c))
* **voucher:** Toi uu hoa Eager Fetch va hien dai hoa Date parsing cho Voucher ([be37f11](https://github.com/pnam-it309/AeroStride/commit/be37f11248af640312ee6f1d62b9cfed1eaaae17))

# [1.9.0](https://github.com/pnam-it309/AeroStride/compare/v1.8.4...v1.9.0) (2026-05-13)


### Features

* **docker,proxy,websocket:** Thêm cấu hình Proxy Gateway và hỗ trợ WebSocket ([e35cadb](https://github.com/pnam-it309/AeroStride/commit/e35cadb7daf7f96415453c1b3aff937bd3d63ec0))

## [1.8.4](https://github.com/pnam-it309/AeroStride/compare/v1.8.3...v1.8.4) (2026-05-13)


### Bug Fixes

* **ci,test,docker:** Sửa lỗi build CI và deployment database ([224a042](https://github.com/pnam-it309/AeroStride/commit/224a042fbebecaada69fa4be8a00937557d04a6b))

## [1.8.3](https://github.com/pnam-it309/AeroStride/compare/v1.8.2...v1.8.3) (2026-05-12)


### Bug Fixes

* sử dụng lenient() cho Mockito và đồng bộ cấu hình H2 ([173db31](https://github.com/pnam-it309/AeroStride/commit/173db31f5e212b3064ef3c7a13f6ba04a12e5895))

## [1.8.2](https://github.com/pnam-it309/AeroStride/compare/v1.8.1...v1.8.2) (2026-05-12)


### Bug Fixes

* tối ưu cấu hình H2 cho test và sửa logic verify password ([ad4f4d9](https://github.com/pnam-it309/AeroStride/commit/ad4f4d9c715bdcec8a6f3f229b76633bbc2d892d))

## [1.8.1](https://github.com/pnam-it309/AeroStride/compare/v1.8.0...v1.8.1) (2026-05-12)


### Bug Fixes

* bổ sung import thiếu và sửa tên biến trong AdminKhachHangServiceImplTest ([cec5ac8](https://github.com/pnam-it309/AeroStride/commit/cec5ac8eed39c408f73781fc6bc5cd89e8fcac61))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-12)


### Bug Fixes

* **be:** Cải thiện logic nạp biến môi trường và sửa lỗi parse .env.dev ([8d00992](https://github.com/pnam-it309/AeroStride/commit/8d0099272292c9562c52acc13fe5632f5cf69f93))
* **be:** Sửa lỗi biên dịch và cảnh báo Builder ([a615492](https://github.com/pnam-it309/AeroStride/commit/a61549273247fd519dd6f63c1319a65e9af5ba94))
* **product:** Tinh chỉnh UI thuộc tính và sửa lỗi hiển thị ID trong Thêm nhanh ([672e503](https://github.com/pnam-it309/AeroStride/commit/672e5032437f434b51a5e3b8718c79b42373a6a2))
* **security:** Khac phuc lo hong SSRF va cai thien cau hinh bao mat ([7b9068b](https://github.com/pnam-it309/AeroStride/commit/7b9068bc78ad491d6d4d0412dafb9b6a415342bb)), closes [#3](https://github.com/pnam-it309/AeroStride/issues/3) [#4](https://github.com/pnam-it309/AeroStride/issues/4) [#2](https://github.com/pnam-it309/AeroStride/issues/2)
* sửa lỗi Unit Test, Context Load và workflow documentation ([4c0b2cf](https://github.com/pnam-it309/AeroStride/commit/4c0b2cf3f7a5248d0117e56a12e4cb10e5226d48))


### Features

* **admin:** Dong bo bo loc khoan gia va toi ưu tinh nang them nhanh thuoc tinh ([7be8a0c](https://github.com/pnam-it309/AeroStride/commit/7be8a0cc9cf355d654973858460c46fd31365550))
* Cập nhật giao diện in hóa đơn và hệ thống thông báo toàn cục ([780ec4f](https://github.com/pnam-it309/AeroStride/commit/780ec4f8d71938263317c3324e6591f824e7bf81))
* **customer:** Kết nối dữ liệu thật cho danh sách sản phẩm và cải thiện thông báo chat ([1504964](https://github.com/pnam-it309/AeroStride/commit/150496457bd778fba99c30be222842d0dbbb181f))
* **discount:** Hợp nhất tính năng sửa lỗi Phiếu Giảm Giá và Đợt Giảm Giá ([a66a9fb](https://github.com/pnam-it309/AeroStride/commit/a66a9fb288f05d5f62d5ca58a293c3d5106e7bdf))
* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))
* nâng cấp cơ chế nạp biến môi trường và log debug cho BeApplication ([ea03765](https://github.com/pnam-it309/AeroStride/commit/ea03765accf58d550273bceb898cffea5ab7e1e7))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-12)


### Bug Fixes

* **be:** Cải thiện logic nạp biến môi trường và sửa lỗi parse .env.dev ([8d00992](https://github.com/pnam-it309/AeroStride/commit/8d0099272292c9562c52acc13fe5632f5cf69f93))
* **be:** Sửa lỗi biên dịch và cảnh báo Builder ([a615492](https://github.com/pnam-it309/AeroStride/commit/a61549273247fd519dd6f63c1319a65e9af5ba94))
* **product:** Tinh chỉnh UI thuộc tính và sửa lỗi hiển thị ID trong Thêm nhanh ([672e503](https://github.com/pnam-it309/AeroStride/commit/672e5032437f434b51a5e3b8718c79b42373a6a2))
* **security:** Khac phuc lo hong SSRF va cai thien cau hinh bao mat ([7b9068b](https://github.com/pnam-it309/AeroStride/commit/7b9068bc78ad491d6d4d0412dafb9b6a415342bb)), closes [#3](https://github.com/pnam-it309/AeroStride/issues/3) [#4](https://github.com/pnam-it309/AeroStride/issues/4) [#2](https://github.com/pnam-it309/AeroStride/issues/2)


### Features

* **admin:** Dong bo bo loc khoan gia va toi ưu tinh nang them nhanh thuoc tinh ([7be8a0c](https://github.com/pnam-it309/AeroStride/commit/7be8a0cc9cf355d654973858460c46fd31365550))
* Cập nhật giao diện in hóa đơn và hệ thống thông báo toàn cục ([780ec4f](https://github.com/pnam-it309/AeroStride/commit/780ec4f8d71938263317c3324e6591f824e7bf81))
* **customer:** Kết nối dữ liệu thật cho danh sách sản phẩm và cải thiện thông báo chat ([1504964](https://github.com/pnam-it309/AeroStride/commit/150496457bd778fba99c30be222842d0dbbb181f))
* **discount:** Hợp nhất tính năng sửa lỗi Phiếu Giảm Giá và Đợt Giảm Giá ([a66a9fb](https://github.com/pnam-it309/AeroStride/commit/a66a9fb288f05d5f62d5ca58a293c3d5106e7bdf))
* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))
* nâng cấp cơ chế nạp biến môi trường và log debug cho BeApplication ([ea03765](https://github.com/pnam-it309/AeroStride/commit/ea03765accf58d550273bceb898cffea5ab7e1e7))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-12)


### Bug Fixes

* **be:** Cải thiện logic nạp biến môi trường và sửa lỗi parse .env.dev ([8d00992](https://github.com/pnam-it309/AeroStride/commit/8d0099272292c9562c52acc13fe5632f5cf69f93))
* **be:** Sửa lỗi biên dịch và cảnh báo Builder ([a615492](https://github.com/pnam-it309/AeroStride/commit/a61549273247fd519dd6f63c1319a65e9af5ba94))
* **product:** Tinh chỉnh UI thuộc tính và sửa lỗi hiển thị ID trong Thêm nhanh ([672e503](https://github.com/pnam-it309/AeroStride/commit/672e5032437f434b51a5e3b8718c79b42373a6a2))
* **security:** Khac phuc lo hong SSRF va cai thien cau hinh bao mat ([7b9068b](https://github.com/pnam-it309/AeroStride/commit/7b9068bc78ad491d6d4d0412dafb9b6a415342bb)), closes [#3](https://github.com/pnam-it309/AeroStride/issues/3) [#4](https://github.com/pnam-it309/AeroStride/issues/4) [#2](https://github.com/pnam-it309/AeroStride/issues/2)


### Features

* **admin:** Dong bo bo loc khoan gia va toi ưu tinh nang them nhanh thuoc tinh ([7be8a0c](https://github.com/pnam-it309/AeroStride/commit/7be8a0cc9cf355d654973858460c46fd31365550))
* Cập nhật giao diện in hóa đơn và hệ thống thông báo toàn cục ([780ec4f](https://github.com/pnam-it309/AeroStride/commit/780ec4f8d71938263317c3324e6591f824e7bf81))
* **customer:** Kết nối dữ liệu thật cho danh sách sản phẩm và cải thiện thông báo chat ([1504964](https://github.com/pnam-it309/AeroStride/commit/150496457bd778fba99c30be222842d0dbbb181f))
* **discount:** Hợp nhất tính năng sửa lỗi Phiếu Giảm Giá và Đợt Giảm Giá ([a66a9fb](https://github.com/pnam-it309/AeroStride/commit/a66a9fb288f05d5f62d5ca58a293c3d5106e7bdf))
* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-12)


### Bug Fixes

* **be:** Cải thiện logic nạp biến môi trường và sửa lỗi parse .env.dev ([8d00992](https://github.com/pnam-it309/AeroStride/commit/8d0099272292c9562c52acc13fe5632f5cf69f93))
* **be:** Sửa lỗi biên dịch và cảnh báo Builder ([a615492](https://github.com/pnam-it309/AeroStride/commit/a61549273247fd519dd6f63c1319a65e9af5ba94))
* **product:** Tinh chỉnh UI thuộc tính và sửa lỗi hiển thị ID trong Thêm nhanh ([672e503](https://github.com/pnam-it309/AeroStride/commit/672e5032437f434b51a5e3b8718c79b42373a6a2))
* **security:** Khac phuc lo hong SSRF va cai thien cau hinh bao mat ([7b9068b](https://github.com/pnam-it309/AeroStride/commit/7b9068bc78ad491d6d4d0412dafb9b6a415342bb)), closes [#3](https://github.com/pnam-it309/AeroStride/issues/3) [#4](https://github.com/pnam-it309/AeroStride/issues/4) [#2](https://github.com/pnam-it309/AeroStride/issues/2)


### Features

* **admin:** Dong bo bo loc khoan gia va toi ưu tinh nang them nhanh thuoc tinh ([7be8a0c](https://github.com/pnam-it309/AeroStride/commit/7be8a0cc9cf355d654973858460c46fd31365550))
* Cập nhật giao diện in hóa đơn và hệ thống thông báo toàn cục ([780ec4f](https://github.com/pnam-it309/AeroStride/commit/780ec4f8d71938263317c3324e6591f824e7bf81))
* **customer:** Kết nối dữ liệu thật cho danh sách sản phẩm và cải thiện thông báo chat ([1504964](https://github.com/pnam-it309/AeroStride/commit/150496457bd778fba99c30be222842d0dbbb181f))
* **discount:** Hợp nhất tính năng sửa lỗi Phiếu Giảm Giá và Đợt Giảm Giá ([a66a9fb](https://github.com/pnam-it309/AeroStride/commit/a66a9fb288f05d5f62d5ca58a293c3d5106e7bdf))
* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-12)


### Bug Fixes

* **be:** Cải thiện logic nạp biến môi trường và sửa lỗi parse .env.dev ([8d00992](https://github.com/pnam-it309/AeroStride/commit/8d0099272292c9562c52acc13fe5632f5cf69f93))
* **be:** Sửa lỗi biên dịch và cảnh báo Builder ([a615492](https://github.com/pnam-it309/AeroStride/commit/a61549273247fd519dd6f63c1319a65e9af5ba94))
* **product:** Tinh chỉnh UI thuộc tính và sửa lỗi hiển thị ID trong Thêm nhanh ([672e503](https://github.com/pnam-it309/AeroStride/commit/672e5032437f434b51a5e3b8718c79b42373a6a2))


### Features

* **admin:** Dong bo bo loc khoan gia va toi ưu tinh nang them nhanh thuoc tinh ([7be8a0c](https://github.com/pnam-it309/AeroStride/commit/7be8a0cc9cf355d654973858460c46fd31365550))
* Cập nhật giao diện in hóa đơn và hệ thống thông báo toàn cục ([780ec4f](https://github.com/pnam-it309/AeroStride/commit/780ec4f8d71938263317c3324e6591f824e7bf81))
* **customer:** Kết nối dữ liệu thật cho danh sách sản phẩm và cải thiện thông báo chat ([1504964](https://github.com/pnam-it309/AeroStride/commit/150496457bd778fba99c30be222842d0dbbb181f))
* **discount:** Hợp nhất tính năng sửa lỗi Phiếu Giảm Giá và Đợt Giảm Giá ([a66a9fb](https://github.com/pnam-it309/AeroStride/commit/a66a9fb288f05d5f62d5ca58a293c3d5106e7bdf))
* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-12)


### Bug Fixes

* **be:** Cải thiện logic nạp biến môi trường và sửa lỗi parse .env.dev ([8d00992](https://github.com/pnam-it309/AeroStride/commit/8d0099272292c9562c52acc13fe5632f5cf69f93))
* **be:** Sửa lỗi biên dịch và cảnh báo Builder ([a615492](https://github.com/pnam-it309/AeroStride/commit/a61549273247fd519dd6f63c1319a65e9af5ba94))
* **product:** Tinh chỉnh UI thuộc tính và sửa lỗi hiển thị ID trong Thêm nhanh ([672e503](https://github.com/pnam-it309/AeroStride/commit/672e5032437f434b51a5e3b8718c79b42373a6a2))


### Features

* **admin:** Dong bo bo loc khoan gia va toi ưu tinh nang them nhanh thuoc tinh ([7be8a0c](https://github.com/pnam-it309/AeroStride/commit/7be8a0cc9cf355d654973858460c46fd31365550))
* Cập nhật giao diện in hóa đơn và hệ thống thông báo toàn cục ([780ec4f](https://github.com/pnam-it309/AeroStride/commit/780ec4f8d71938263317c3324e6591f824e7bf81))
* **customer:** Kết nối dữ liệu thật cho danh sách sản phẩm và cải thiện thông báo chat ([1504964](https://github.com/pnam-it309/AeroStride/commit/150496457bd778fba99c30be222842d0dbbb181f))
* **discount:** Hợp nhất tính năng sửa lỗi Phiếu Giảm Giá và Đợt Giảm Giá ([a66a9fb](https://github.com/pnam-it309/AeroStride/commit/a66a9fb288f05d5f62d5ca58a293c3d5106e7bdf))
* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-11)


### Bug Fixes

* **be:** Cải thiện logic nạp biến môi trường và sửa lỗi parse .env.dev ([8d00992](https://github.com/pnam-it309/AeroStride/commit/8d0099272292c9562c52acc13fe5632f5cf69f93))
* **product:** Tinh chỉnh UI thuộc tính và sửa lỗi hiển thị ID trong Thêm nhanh ([672e503](https://github.com/pnam-it309/AeroStride/commit/672e5032437f434b51a5e3b8718c79b42373a6a2))


### Features

* **admin:** Dong bo bo loc khoan gia va toi ưu tinh nang them nhanh thuoc tinh ([7be8a0c](https://github.com/pnam-it309/AeroStride/commit/7be8a0cc9cf355d654973858460c46fd31365550))
* Cập nhật giao diện in hóa đơn và hệ thống thông báo toàn cục ([780ec4f](https://github.com/pnam-it309/AeroStride/commit/780ec4f8d71938263317c3324e6591f824e7bf81))
* **discount:** Hợp nhất tính năng sửa lỗi Phiếu Giảm Giá và Đợt Giảm Giá ([a66a9fb](https://github.com/pnam-it309/AeroStride/commit/a66a9fb288f05d5f62d5ca58a293c3d5106e7bdf))
* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-10)


### Bug Fixes

* **be:** Cải thiện logic nạp biến môi trường và sửa lỗi parse .env.dev ([8d00992](https://github.com/pnam-it309/AeroStride/commit/8d0099272292c9562c52acc13fe5632f5cf69f93))
* **product:** Tinh chỉnh UI thuộc tính và sửa lỗi hiển thị ID trong Thêm nhanh ([672e503](https://github.com/pnam-it309/AeroStride/commit/672e5032437f434b51a5e3b8718c79b42373a6a2))


### Features

* **admin:** Dong bo bo loc khoan gia va toi ưu tinh nang them nhanh thuoc tinh ([7be8a0c](https://github.com/pnam-it309/AeroStride/commit/7be8a0cc9cf355d654973858460c46fd31365550))
* Cập nhật giao diện in hóa đơn và hệ thống thông báo toàn cục ([780ec4f](https://github.com/pnam-it309/AeroStride/commit/780ec4f8d71938263317c3324e6591f824e7bf81))
* **discount:** Hợp nhất tính năng sửa lỗi Phiếu Giảm Giá và Đợt Giảm Giá ([a66a9fb](https://github.com/pnam-it309/AeroStride/commit/a66a9fb288f05d5f62d5ca58a293c3d5106e7bdf))
* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-09)


### Bug Fixes

* **be:** Cải thiện logic nạp biến môi trường và sửa lỗi parse .env.dev ([8d00992](https://github.com/pnam-it309/AeroStride/commit/8d0099272292c9562c52acc13fe5632f5cf69f93))
* **product:** Tinh chỉnh UI thuộc tính và sửa lỗi hiển thị ID trong Thêm nhanh ([672e503](https://github.com/pnam-it309/AeroStride/commit/672e5032437f434b51a5e3b8718c79b42373a6a2))


### Features

* **admin:** Dong bo bo loc khoan gia va toi ưu tinh nang them nhanh thuoc tinh ([7be8a0c](https://github.com/pnam-it309/AeroStride/commit/7be8a0cc9cf355d654973858460c46fd31365550))
* Cập nhật giao diện in hóa đơn và hệ thống thông báo toàn cục ([780ec4f](https://github.com/pnam-it309/AeroStride/commit/780ec4f8d71938263317c3324e6591f824e7bf81))
* **discount:** Hợp nhất tính năng sửa lỗi Phiếu Giảm Giá và Đợt Giảm Giá ([a66a9fb](https://github.com/pnam-it309/AeroStride/commit/a66a9fb288f05d5f62d5ca58a293c3d5106e7bdf))
* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-09)


### Bug Fixes

* **be:** Cải thiện logic nạp biến môi trường và sửa lỗi parse .env.dev ([8d00992](https://github.com/pnam-it309/AeroStride/commit/8d0099272292c9562c52acc13fe5632f5cf69f93))


### Features

* **admin:** Dong bo bo loc khoan gia va toi ưu tinh nang them nhanh thuoc tinh ([7be8a0c](https://github.com/pnam-it309/AeroStride/commit/7be8a0cc9cf355d654973858460c46fd31365550))
* Cập nhật giao diện in hóa đơn và hệ thống thông báo toàn cục ([780ec4f](https://github.com/pnam-it309/AeroStride/commit/780ec4f8d71938263317c3324e6591f824e7bf81))
* **discount:** Hợp nhất tính năng sửa lỗi Phiếu Giảm Giá và Đợt Giảm Giá ([a66a9fb](https://github.com/pnam-it309/AeroStride/commit/a66a9fb288f05d5f62d5ca58a293c3d5106e7bdf))
* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-09)


### Bug Fixes

* **be:** Cải thiện logic nạp biến môi trường và sửa lỗi parse .env.dev ([8d00992](https://github.com/pnam-it309/AeroStride/commit/8d0099272292c9562c52acc13fe5632f5cf69f93))


### Features

* **admin:** Dong bo bo loc khoan gia va toi ưu tinh nang them nhanh thuoc tinh ([7be8a0c](https://github.com/pnam-it309/AeroStride/commit/7be8a0cc9cf355d654973858460c46fd31365550))
* Cập nhật giao diện in hóa đơn và hệ thống thông báo toàn cục ([780ec4f](https://github.com/pnam-it309/AeroStride/commit/780ec4f8d71938263317c3324e6591f824e7bf81))
* **discount:** Hợp nhất tính năng sửa lỗi Phiếu Giảm Giá và Đợt Giảm Giá ([a66a9fb](https://github.com/pnam-it309/AeroStride/commit/a66a9fb288f05d5f62d5ca58a293c3d5106e7bdf))
* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-09)


### Bug Fixes

* **be:** Cải thiện logic nạp biến môi trường và sửa lỗi parse .env.dev ([8d00992](https://github.com/pnam-it309/AeroStride/commit/8d0099272292c9562c52acc13fe5632f5cf69f93))


### Features

* Cập nhật giao diện in hóa đơn và hệ thống thông báo toàn cục ([780ec4f](https://github.com/pnam-it309/AeroStride/commit/780ec4f8d71938263317c3324e6591f824e7bf81))
* **discount:** Hợp nhất tính năng sửa lỗi Phiếu Giảm Giá và Đợt Giảm Giá ([a66a9fb](https://github.com/pnam-it309/AeroStride/commit/a66a9fb288f05d5f62d5ca58a293c3d5106e7bdf))
* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-09)


### Features

* Cập nhật giao diện in hóa đơn và hệ thống thông báo toàn cục ([780ec4f](https://github.com/pnam-it309/AeroStride/commit/780ec4f8d71938263317c3324e6591f824e7bf81))
* **discount:** Hợp nhất tính năng sửa lỗi Phiếu Giảm Giá và Đợt Giảm Giá ([a66a9fb](https://github.com/pnam-it309/AeroStride/commit/a66a9fb288f05d5f62d5ca58a293c3d5106e7bdf))
* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-08)


### Features

* Cập nhật giao diện in hóa đơn và hệ thống thông báo toàn cục ([780ec4f](https://github.com/pnam-it309/AeroStride/commit/780ec4f8d71938263317c3324e6591f824e7bf81))
* **discount:** Hợp nhất tính năng sửa lỗi Phiếu Giảm Giá và Đợt Giảm Giá ([a66a9fb](https://github.com/pnam-it309/AeroStride/commit/a66a9fb288f05d5f62d5ca58a293c3d5106e7bdf))
* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-08)


### Features

* **discount:** Hợp nhất tính năng sửa lỗi Phiếu Giảm Giá và Đợt Giảm Giá ([a66a9fb](https://github.com/pnam-it309/AeroStride/commit/a66a9fb288f05d5f62d5ca58a293c3d5106e7bdf))
* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-08)


### Features

* **discount:** Hợp nhất tính năng sửa lỗi Phiếu Giảm Giá và Đợt Giảm Giá ([a66a9fb](https://github.com/pnam-it309/AeroStride/commit/a66a9fb288f05d5f62d5ca58a293c3d5106e7bdf))
* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-07)


### Features

* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))

# [1.8.0](https://github.com/pnam-it309/AeroStride/compare/v1.7.2...v1.8.0) (2026-05-07)


### Features

* **hoadon:** Tối ưu hóa giao diện chi tiết hóa đơn và hoàn thiện logic in ấn ([74d24f3](https://github.com/pnam-it309/AeroStride/commit/74d24f30e20dc881ca1c9eeafc46f63c181c5fc5))

## [1.7.2](https://github.com/pnam-it309/AeroStride/compare/v1.7.1...v1.7.2) (2026-04-27)


### Bug Fixes

* **hoadon:** Sửa lỗi LazyInitialization và MultipleBagFetch trong chi tiết hóa đơn ([7e3d427](https://github.com/pnam-it309/AeroStride/commit/7e3d4277dee19b92458d81de97223da536b513be))

## [1.7.1](https://github.com/pnam-it309/AeroStride/compare/v1.7.0...v1.7.1) (2026-04-27)


### Bug Fixes

* Khôi phục chính xác code giao diện từ Yen (feature/fix-khuyenmai) ([adb8d4d](https://github.com/pnam-it309/AeroStride/commit/adb8d4df11a21de816a7cc54816b09b29f437733))


### Reverts

* Trả lại cấu hình Dependabot như cũ ([e24412f](https://github.com/pnam-it309/AeroStride/commit/e24412f7a2c0880ed0a140d76fde2a07b905674d))

## [1.6.1](https://github.com/pnam-it309/AeroStride/compare/v1.6.0...v1.6.1) (2026-04-26)


### Performance Improvements

* **docker:** Tối ưu hóa hiệu năng Docker và đồng nhất UI khách hàng ([cd99508](https://github.com/pnam-it309/AeroStride/commit/cd9950833c496e7acc82d167f488945ea5796886))

# [1.6.0](https://github.com/pnam-it309/AeroStride/compare/v1.5.0...v1.6.0) (2026-04-25)


### Features

* **fe:** Tối ưu hiển thị Timeline và thêm hiệu ứng chuyển cảnh trong Chi tiết hóa đơn ([eb0cfb7](https://github.com/pnam-it309/AeroStride/commit/eb0cfb795cb72e293ce798ae9f4cdf01f7111174))

# [1.5.0](https://github.com/pnam-it309/AeroStride/compare/v1.4.0...v1.5.0) (2026-04-22)


### Features

* **hoadon:** Cập nhật quản lý hóa đơn v2 và tối ưu hóa UI/UX ([09e4690](https://github.com/pnam-it309/AeroStride/commit/09e4690c76353a102cdc5d13f7f11602098f13d4))

# [1.4.0](https://github.com/pnam-it309/AeroStride/compare/v1.3.1...v1.4.0) (2026-04-21)


### Features

* **admin:** Hoàn thiện tính năng Thêm nhanh và chuẩn hóa giao diện người dùng ([98b9da1](https://github.com/pnam-it309/AeroStride/commit/98b9da186d8721cb8361279492ca17fb279dc17a))

## [1.3.1](https://github.com/pnam-it309/AeroStride/compare/v1.3.0...v1.3.1) (2026-04-16)


### Bug Fixes

* phiếu giảm giá và đợt giảm giá ([9e1200e](https://github.com/pnam-it309/AeroStride/commit/9e1200eb6efaf39b35c71b4f72b9454955f4f39f))

# [1.3.0](https://github.com/pnam-it309/AeroStride/compare/v1.2.0...v1.3.0) (2026-04-16)


### Features

* add san pham va hoa don updates ([ebf9f11](https://github.com/pnam-it309/AeroStride/commit/ebf9f114257d2ece245ce16f993d314780e33116))

# [1.2.0](https://github.com/pnam-it309/AeroStride/compare/v1.1.3...v1.2.0) (2026-04-13)


### Features

* chuẩn hóa bộ lọc admin, sửa lỗi đồng bộ trạng thái BE và tối ưu hiệu ứng loading ([f536a1c](https://github.com/pnam-it309/AeroStride/commit/f536a1c764826aa406784c0045af7898c01e0fc3))

## [1.1.3](https://github.com/pnam-it309/AeroStride/compare/v1.1.2...v1.1.3) (2026-04-13)


### Bug Fixes

* various backend and frontend updates, cleanup redundant frontend files ([bf20b9b](https://github.com/pnam-it309/AeroStride/commit/bf20b9b448d456fefc1641b51c052e8c9fd4cbba))

## [1.1.2](https://github.com/pnam-it309/AeroStride/compare/v1.1.1...v1.1.2) (2026-04-12)


### Bug Fixes

* **admin:** resolve compilation errors in KhachHang service ([c52553f](https://github.com/pnam-it309/AeroStride/commit/c52553f3f2771ea0e9d6ce948d56285aa7e1e867))

## [1.1.1](https://github.com/pnam-it309/AeroStride/compare/v1.1.0...v1.1.1) (2026-04-12)


### Bug Fixes

* **dot-giam-gia:** fix status deserialization error and form confirmation ([9fe8122](https://github.com/pnam-it309/AeroStride/commit/9fe8122052cdbb09120dc9b6d232708ba689c987))

# [1.1.0](https://github.com/pnam-it309/AeroStride/compare/v1.0.2...v1.1.0) (2026-04-12)


### Features

* update api service with loaders and add testing framework ([ad3ee4a](https://github.com/pnam-it309/AeroStride/commit/ad3ee4a81645b2a6afb6b5d6617d20179767d8d3))

## [1.0.2](https://github.com/pnam-it309/AeroStride/compare/v1.0.1...v1.0.2) (2026-04-11)


### Bug Fixes

* update router import paths for restructured modules ([6d226c3](https://github.com/pnam-it309/AeroStride/commit/6d226c3ea65f05491c0915756ebd7d6dd7c4d021))
