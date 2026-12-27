# Requirements and Traceability

Every requirement comes from the public Paymob docs. The "Covered by" column links it to the automated tests.
Docs base: `https://developers.paymob.com/paymob-docs/`

## Shared

| Req ID | Requirement | Source (docs page) | Covered by |
|--------|-------------|--------------------|------------|
| REQ-SH-01 | A transaction callback is trusted only if its HMAC-SHA512 over the 20 documented fields matches the `hmac` sent | webhook-callbacks-and-hmac/hmac/hmac-transaction-callback | TC-SH-00a, TC-SH-01, TC-SH-02 |
| REQ-SH-02 | The callback status must match the Transaction Inquiry API | transaction-inquiry-apis/transaction-inquiry/by-transaction-id | TC-SH-05, TC-SH-05b |
| REQ-SH-03 | Inquiry by order ID returns the last transaction of the order | transaction-inquiry-apis/transaction-inquiry/by-order-id-or-reference | TC-SH-06 |
| REQ-SH-04 | Subscription callback HMAC = SHA-512 of `{trigger_type}for{subscription id}` | subscription/hmac-calculation-for-subscription-callback | TC-SH-00b, TC-SH-04 |

## J1 – Intention and checkout

| Req ID | Requirement | Source | Covered by |
|--------|-------------|--------|------------|
| REQ-J1-01 | A valid intention returns a test `client_secret`, and the member can pay it on Unified Checkout with 3DS | intention-apis/create-intention, checkout-experiences/unified-checkout-redirection | TC-J1-00, TC-J1-01 |
| REQ-J1-02 | `amount` must equal the sum of `items[].amount` | intention-apis/create-intention | TC-J1-05 |
| REQ-J1-03 | `special_reference` must be unique per transaction | intention-apis/create-intention | TC-J1-06 |
| REQ-J1-04 | `expiration` maximum is 3110400 seconds (36 days) | intention-apis/create-intention | TC-J1-07, TC-J1-08 |
| REQ-J1-05 | first_name, last_name, email and phone_number are mandatory | intention-apis/create-intention | TC-J1-10a..d (10c, 10d: known deviation) |
| REQ-J1-06 | Integration IDs must belong to the account and mode of the key | intention-apis/create-intention | TC-J1-11 |
| REQ-J1-07 | An intention amount can be updated before payment | intention-apis/update-intention | TC-J1-12 |
| REQ-J1-08 | Amount must be a positive value (assumption: a payment cannot be zero or negative) | intention-apis/create-intention | TC-J1-13 |
| REQ-J1-09 | Wallet payments wait for the customer's OTP | payments-and-features/payment-methods/mobile-wallets-egy-ksa | TC-J1-03a |
| REQ-J1-10 | Kiosk payments return a reference and stay pending until paid | payments-and-features/payment-methods/kiosk-egy | TC-J1-04 |

## J2 – Payment links

| Req ID | Requirement | Source | Covered by |
|--------|-------------|--------|------------|
| REQ-J2-01 | A link is created with a `client_url` and state `created` | quicklink-apis/create-quicklink | TC-J2-01 |
| REQ-J2-02 | `expires_at` cannot be in the past | quicklink-apis/create-quicklink | TC-J2-03 |
| REQ-J2-03 | `reference_id` must be unique | quicklink-apis/create-quicklink | TC-J2-04 |
| REQ-J2-04 | Integration status must match `is_live` | quicklink-apis/create-quicklink | TC-J2-05 |
| REQ-J2-05 | `allowed_countries` is a comma-separated list returned as an array | quicklink-apis/create-quicklink | TC-J2-07 |
| REQ-J2-06 | A link can be cancelled; a cancelled link cannot be cancelled again (assumption) | quicklink-apis/cancel-quicklink | TC-J2-08, TC-J2-09 |
| REQ-J2-07 | Amount must be positive (assumption) | quicklink-apis/create-quicklink | TC-J2-12 |

## J3 – Subscriptions

| Req ID | Requirement | Source | Covered by |
|--------|-------------|--------|------------|
| REQ-J3-01 | A plan needs name, frequency and a MOTO integration | subscription/create-subscription-plan | TC-J3-01 |
| REQ-J3-02 | Frequency is one of 7, 15, 30, 60, 90, 180, 360 days | subscription/create-subscription-plan | TC-J3-02a, TC-J3-02b, TC-J3-02c (known deviation) |
| REQ-J3-03 | A plan can be suspended and resumed | subscription/plan-actions | TC-J3-03, TC-J3-04 |
| REQ-J3-04 | A subscription is created by one 3DS payment on an intention with `subscription_plan_id` | subscription/create-subscription | TC-J3-05 |
| REQ-J3-05 | A subscription can be suspended, resumed, updated and cancelled | subscription/subscription-actions | TC-J3-06..09 |
| REQ-J3-06 | `next_billing` accepts future dates only | subscription/subscription-actions/update-subscription | TC-J3-10 |
| REQ-J3-07 | Subscription transactions can be listed | subscription/subscription-actions/list-subscription-transactions | TC-J3-16 |

## J4 – Saved card

| Req ID | Requirement | Source | Covered by |
|--------|-------------|--------|------------|
| REQ-J4-00 | A card token is saved only when the member ticks "save card", and only the masked number is stored | pay-with-saved-cards/create-card-token, transaction-inquiry-apis/card-token-inquiry | TC-J4-01, TC-J4-07 |
| REQ-J4-01 | A MOTO payment with a saved token succeeds without customer action | pay-with-saved-cards/mit | TC-J4-02, TC-J4-03 |
| REQ-J4-02 | An invalid or changed token must not charge (assumption) | pay-with-saved-cards/mit | TC-J4-04, TC-J4-05 |
| REQ-J4-03 | A payment key cannot be used twice (assumption) | pay-with-saved-cards/mit | TC-J4-06 |

## J5 – Auth / Capture

| Req ID | Requirement | Source | Covered by |
|--------|-------------|--------|------------|
| REQ-J5-01 | An auth transaction holds the amount without capturing | payments-and-features/core-features/auth-cap | TC-J5-01 |
| REQ-J5-02 | Capture can be partial and cannot exceed the held amount | manage-payment-apis/capture | TC-J5-02..05, TC-J5-08 |
| REQ-J5-03 | An uncaptured auth can be voided, and then cannot be captured | manage-payment-apis/void | TC-J5-06, TC-J5-07 |

## J6 – Refund / Void

| Req ID | Requirement | Source | Covered by |
|--------|-------------|--------|------------|
| REQ-J6-01 | Total refunds cannot exceed the paid amount | manage-payment-apis/refund | TC-J6-01..05 |
| REQ-J6-02 | A same-day transaction can be voided | manage-payment-apis/void | TC-J6-06 |
| REQ-J6-03 | A voided transaction cannot be refunded, and a partly refunded one cannot be voided (assumption) | manage-payment-apis/refund, /void | TC-J6-07, TC-J6-08 |
| REQ-J6-04 | Refund callbacks carry `has_parent_transaction: true` | manage-payment-apis/refund | TC-J6-10 (manual check) |

## Security

| Req ID | Requirement | Source | Covered by |
|--------|-------------|--------|------------|
| REQ-SEC-01 | Any change to a callback must break its HMAC | webhook-callbacks-and-hmac/hmac | TC-SEC-01..03, TC-SEC-05, TC-SEC-06 |
| REQ-SEC-02 | APIs refuse missing or wrong credentials without leaking data | authentication-request-generate-auth-token-1 | TC-SEC-A (14 cases) |
| REQ-SEC-03 | The full card number never appears in callbacks or inquiry | need-help/security-and-privacy | TC-SEC-07 |

Requirements marked **(assumption)** are not written explicitly in the docs. They describe what any
correct payment system should do, and are confirmed or corrected by the actual test results.

**Known deviation**: the sandbox behaved differently from the docs. Kept out of the main suite until the vendor confirms.
**Manual check**: cannot be verified from CI, checked by hand.
