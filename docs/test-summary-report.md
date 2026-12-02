# Test Summary Report

## 1. Overview
Automated acceptance testing of the Nile Fitness payment integration on Paymob Egypt **Test mode**.
Four test cycles were run on GitHub Actions on 2 December 2026. Each cycle fixed the problems
found in the one before. Cycle 4 is the baseline that now runs every day.

## 2. Execution summary (cycle 4)

| Metric | Value |
|--------|-------|
| Test cases executed | 96 |
| Passed | 96 |
| Failed | 0 |
| Blocked / skipped | 0 |
| Kept out of the daily run | 4 (see section 5) |
| Run time | about 6 minutes (API and UI jobs run in parallel) |

## 3. Results by journey

| Journey | Test cases | Pass | Fail | How |
|---------|-----------:|-----:|-----:|-----|
| Shared layer (HMAC + Inquiry) | 8 | 8 | 0 | API |
| J1 Supplement checkout (card, wallet, kiosk) | 14 | 14 | 0 | API + UI |
| J2 Payment links | 8 | 8 | 0 | API |
| J3 Subscriptions | 22 | 22 | 0 | API + UI |
| J4 Saved card / MOTO | 7 | 7 | 0 | API + UI |
| J5 Auth / Capture | 8 | 8 | 0 | UI (3DS) + API |
| J6 Refund / Void | 8 | 8 | 0 | API |
| Security (tampering + auth matrix) | 21 | 21 | 0 | API |

## 4. How the cycles went

| Cycle | Result | What was learned and changed |
|-------|--------|------------------------------|
| 1 | API 3 failed, 26 skipped; UI 9 failed | Three docs-vs-sandbox differences found. The 3DS page answered 403 to headless Chrome, and MOTO tests had no saved card. |
| 2 | API all passed (26 skipped); UI 9 failed | UI moved to a real Chrome on a virtual screen: the 3DS page now loads. The test account approves 3DS automatically (frictionless), so the page object was changed to handle both frictionless and challenge flows. |
| 3 | 3 failed, 0 skipped | A one-time setup now saves a test card through the real checkout page, so all MOTO, refund and security tests run. Fixed reading the order ID from the flat Pay response. |
| 4 | **All passed** | Shared webhook.site inbox per run; clearer handling of "no card token" (404). |

## 5. Not in the daily run

| Group | Count | Reason |
|-------|------:|--------|
| known-deviation | 3 | The sandbox behaved differently from the public docs. Reported privately to the vendor; excluded until the expected behaviour is confirmed. |
| manual-check | 1 | TC-J6-10: the refund callback goes to the URL configured on the integration, not to the intention's `notification_url`, so CI cannot read it. Checked by hand. |

## 6. Observed behaviours worth knowing (not defects)
- In this Test mode account, 3DS with the public test card is **frictionless**: approved automatically, no challenge page.
- The Pay response for a pending card payment is "flat" (like the redirect callback) and carries its own `hmac`, which verifies with the redirect HMAC rule.
- The Card Token Inquiry answers `404 "No card tokens found for this order"` when the member did not tick "save card".
- The 3DS page refuses headless Chrome (403) but works in a normal Chrome window.
- Right after 3DS, the Transaction Inquiry API can answer HTTP 500 for a few seconds. This made one run flaky when two runs overlapped; the polling helper now treats it as "not ready yet", and runs no longer overlap.
- Inquiry by order ID can answer 404 "Order Not Found" for a short time after a payment. The tests now ask again for up to 30 seconds before failing.

## 7. Recommendations for the merchant (Nile Fitness)
1. Never trust a callback or a redirect before verifying its HMAC. The tampering tests show a single changed field breaks it.
2. If a callback does not arrive, ask the Transaction Inquiry API before marking an order as failed.
3. Send a unique `special_reference` with every intention, to link each payment to its order.
4. Only save a member's card when they tick "save card", and only ever store the token, never the card number.

## 8. Conclusion
All six payment journeys behave as the gym needs in Test mode, and the integration is ready for
go-live from a functional and security point of view, once the vendor confirms the expected
behaviour for the 3 open deviations.
