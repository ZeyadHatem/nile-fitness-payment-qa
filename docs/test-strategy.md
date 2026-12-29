# Test Strategy – Nile Fitness Payment Integration

## 1. Objective
Confirm that the six ways Nile Fitness takes money through Paymob work correctly and safely
before the gym goes live, and that the gym's side can always tell a real payment from a fake one.

## 2. System under test
Paymob Egypt **Test mode** (sandbox): the public APIs on `https://accept.paymob.com`,
the Unified Checkout page and the 3D Secure emulator page.
The "merchant" (gym backend) is played by the test code; the "merchant server" that receives
callbacks is played by a webhook.site inbox.

## 3. In scope
- J1 Intention API + Unified Checkout (card, wallet, kiosk)
- J2 Payment Links (QuickLinks)
- J3 Subscriptions (plans and subscription lifecycle)
- J4 Saved card token + MOTO
- J5 Auth / Capture
- J6 Refund / Void
- Shared layer: callback HMAC verification and Transaction Inquiry cross-check
- Security: callback tampering, credentials matrix, card data masking

## 4. Out of scope
- Apple Pay (needs Apple certificates and an Apple device)
- Performance and load testing (not appropriate against a shared sandbox)
- Live mode and real cards
- Split payments (live only, per the docs)
- Completing a kiosk cash payment (in Test mode the callback is simulated by Paymob, not by the merchant)

## 5. Test types
Functional, negative, API, UI, security, regression (the CI run).

## 6. Test design techniques
Equivalence Partitioning, Boundary Value Analysis, Decision Table, State Transition,
Error Guessing. See the README for one example of each.

## 7. Environment and tools
Paymob Test mode, Java 21, Maven, TestNG, REST Assured, Selenium (Chrome on a virtual screen, because the 3DS page refuses headless mode),
Allure, webhook.site, GitHub Actions, Gitleaks.

## 8. Entry criteria
- Test account works in Test mode and keys are in GitHub Secrets.
- Card, MOTO and Auth integrations are active.
- A saved card token exists for MOTO tests.

## 9. Exit criteria
- All planned test cases executed.
- Every High priority defect is fixed or documented with a workaround.
- The final CI run of the cycle is green.

## 10. Risks

| Risk | Why it matters | Mitigation |
|------|----------------|------------|
| Merchant trusts a fake callback | Customer gets the service without paying | HMAC verification + tampering tests |
| Refund larger than the payment | The gym loses money | State Transition and BVA tests on refund |
| Callback never arrives | Order stays pending although the customer paid | Inquiry API used as a second source of truth |
| Cancelled subscription keeps charging | Complaints and chargebacks | State Transition tests on the subscription |
| An integration is not active in the sandbox | A whole journey is blocked | Marked as Blocked with the reason |
| Sandbox behaviour differs from the docs | False failures | Each difference is recorded as an observed behaviour, not assumed |

## 11. Defect management
Defects are tracked privately. Any real issue found in the payment platform is reported
privately to the vendor and is **not** published in this repository.

## 12. Deliverables
Automated test suite, CI workflow, Allure results, this strategy,
[requirements and traceability](requirements.md), and the [test summary report](test-summary-report.md).
