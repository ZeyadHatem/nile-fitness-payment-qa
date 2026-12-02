# Nile Fitness – Payment QA · Test Automation

![Payment tests](https://github.com/ZeyadHatem/nile-fitness-payment-qa/actions/workflows/tests.yml/badge.svg)
![Java](https://img.shields.io/badge/Java_21-ED8B00?logo=openjdk&logoColor=white)
![REST Assured](https://img.shields.io/badge/REST_Assured-5A9E3B)
![Selenium](https://img.shields.io/badge/Selenium-43B02A?logo=selenium&logoColor=white)
![TestNG](https://img.shields.io/badge/TestNG-FF6F00)
![Allure](https://img.shields.io/badge/Allure_Report-7B42BC)
![GitHub Actions](https://img.shields.io/badge/GitHub_Actions-2088FF?logo=githubactions&logoColor=white)

End-to-end quality assurance of a **Paymob Egypt** payment integration for **Nile Fitness**, a fictional gym.
Before the gym goes live, this project checks that every way it takes money works correctly and safely:
API tests, UI tests on the 3D Secure page, callback signature (HMAC) checks and security tests,
running automatically on GitHub Actions every day.

> This is merchant-side **integration acceptance testing** in Paymob's public **Test mode** (sandbox),
> based only on the public docs at [developers.paymob.com](https://developers.paymob.com).
> No real money and no real cards are used. Not affiliated with Paymob.

---

## Walkthrough video

https://github.com/user-attachments/assets/b51095fa-82fb-4ec7-9900-40ad6777b7c5

*Click the image to watch how the project works: journeys, HMAC verification, API and UI tests, security tests, CI and results.*

## Latest results

**96 automated test cases, all passing** on the daily GitHub Actions run (API and UI jobs in parallel, about 6 minutes).
Details, the four test cycles and observed behaviours are in the [test summary report](docs/test-summary-report.md).

## The six payment journeys

| ID | Story | Paymob product | How it is tested |
|----|-------|----------------|------------------|
| J1 | A member buys a supplement in the app | Intention API + Unified Checkout (card, wallet, kiosk) | API + UI |
| J2 | A trainer sends an invoice on WhatsApp | Payment Links (QuickLinks) | API |
| J3 | Monthly gym membership | Subscriptions | API + UI (first payment needs 3DS) |
| J4 | A returning member buys again in one click | Saved card token + MOTO | API |
| J5 | Deposit held on a rented smart watch | Auth / Capture | API + UI (3DS) |
| J6 | A member cancels and wants the money back | Refund / Void | API |

Every journey ends in the **shared verification layer**:
1. Is the callback really from Paymob and unchanged? → recalculate the **HMAC-SHA512** signature.
2. Does the callback agree with the **Transaction Inquiry API**? → second source of truth.

## How a test run works

```
 GitHub Actions ──► Paymob Test mode APIs ──► callback ──► webhook.site inbox
       │                    ▲                                    │
       │                    │ checkout + 3DS (Selenium, Chrome)  │
       │                    │                                    ▼
       └──────────── read callback + Inquiry API ◄── verify HMAC and status
```

- Each run creates **one webhook.site inbox** and passes it as `notification_url`, so callbacks can be checked from CI.
- Refund, void and saved-card tests create their own **fresh MOTO payment** in seconds, so tests never depend on each other.
- Card payments go through the real **Unified Checkout** page and the **3D Secure** step in Chrome (on a virtual screen in CI).
- At the start of every run, a one-time setup **saves a test card** through the checkout page, so MOTO, refund and security tests never depend on old data.

## Tech stack

| Area | Tool |
|------|------|
| Language / build | Java 21, Maven |
| Test runner | TestNG (data providers, priorities, suites) |
| API testing | REST Assured |
| UI testing | Selenium WebDriver 4, Page Object Model (Checkout page, 3DS page) |
| Reporting | Allure (every request and response attached, secrets masked) |
| CI | GitHub Actions: on push, on demand, and daily |
| Security in CI | Gitleaks secret scan + a check that blocks any report containing a key |

## Test design techniques used

| Technique | Example |
|-----------|---------|
| Equivalence Partitioning | Zero / negative amounts, invalid subscription frequencies |
| Boundary Value Analysis | Intention expiration `3110400` (max) vs `3110401`; refund `50001` on a `50000` payment |
| Decision Table | Each mandatory billing field removed one at a time |
| State Transition | Paid → partly refunded → fully refunded; Auth → captured / voided; Subscription active → suspended → cancelled |
| Error Guessing | Duplicate references, reused payment key, token with one changed character |
| Security | Tampered callbacks (amount, success, refund flag), copied HMAC, wrong secret, auth matrix of 14 bad credentials |

## Project structure

```
src/test/java/com/nilefitness/
├── config/      Config.java          → reads keys from env vars or local.properties
├── api/         one class per Paymob API (Intention, Payment, Refund/Void/Capture, Inquiry, Links, Subscriptions)
├── flows/       reusable recipes, e.g. "new paid MOTO transaction", "pay with test card and pass 3DS"
├── ui/          Browser helper + page objects (CheckoutPage, ThreeDsPage)
├── utils/       HmacUtil (signature rules from the docs), Checks (common assertions)
├── data/        test data: gym member, items, public test cards
└── tests/       setup/  shared/  j1_checkout/  j2_payment_links/  j3_subscriptions/
                 j4_saved_card/  j5_auth_capture/  j6_refund_void/  security/
docs/            test strategy, requirements & traceability, test summary report
```

## Run it locally

1. Copy `local.properties.example` to `local.properties` and fill in your **Test mode** values
   (dashboard → Settings → Account info, and Payment integrations). This file is git-ignored.
2. Run:

```bash
mvn test -Dsuite=unit   # offline checks of the HMAC helper, no keys needed
mvn test -Dsuite=api -Dheadless=false  # API tests (setup saves a test card in Chrome first)
mvn test -Dsuite=ui -Dheadless=false   # browser tests (the 3DS page refuses headless Chrome)
```

3. Open the report: `allure serve target/allure-results`

## Keeping secrets safe

- Keys live only in **GitHub Secrets** (CI) or a git-ignored `local.properties` (local).
- The Allure report masks every key and token before writing (`ReportFilter`).
- Before any report is uploaded, `scripts/check-no-secrets.sh` searches it for the real key values and fails the job if one is found.
- Gitleaks scans the code and the full git history on every run.

## Documents

- [Walkthrough video (5:37)](https://github.com/user-attachments/assets/b51095fa-82fb-4ec7-9900-40ad6777b7c5)

- [Test strategy](docs/test-strategy.md)
- [Requirements and traceability](docs/requirements.md)
- [Test summary report](docs/test-summary-report.md)
