const { test } = require('node:test');
const assert = require('node:assert/strict');
const crypto = require('crypto');
const {
  verifyPaymentSignature,
  verifyWebhookSignature,
  entitlementFromSubscription
} = require('../razorpay');

const hmac = (secret, data) => crypto.createHmac('sha256', secret).update(data).digest('hex');

test('payment signature: valid passes, tampered or missing fails', () => {
  const secret = 'test_secret';
  const paymentId = 'pay_123';
  const subscriptionId = 'sub_456';
  const signature = hmac(secret, `${paymentId}|${subscriptionId}`);

  assert.equal(verifyPaymentSignature({ paymentId, subscriptionId, signature }, secret), true);
  assert.equal(verifyPaymentSignature({ paymentId, subscriptionId: 'sub_other', signature }, secret), false);
  assert.equal(verifyPaymentSignature({ paymentId, subscriptionId, signature }, 'wrong_secret'), false);
  assert.equal(verifyPaymentSignature({ paymentId, subscriptionId, signature: 'short' }, secret), false);
  assert.equal(verifyPaymentSignature({ paymentId, subscriptionId }, secret), false);
});

test('webhook signature is checked against the raw body', () => {
  const secret = 'whsec';
  const body = Buffer.from('{"event":"subscription.charged"}');
  const signature = hmac(secret, body);

  assert.equal(verifyWebhookSignature(body, signature, secret), true);
  assert.equal(verifyWebhookSignature(Buffer.from('{"event":"subscription.cancelled"}'), signature, secret), false);
  assert.equal(verifyWebhookSignature(body, undefined, secret), false);
});

test('entitlement: active-like statuses grant access', () => {
  const now = Date.UTC(2026, 9, 12);
  for (const status of ['authenticated', 'active', 'pending']) {
    assert.equal(entitlementFromSubscription({ status, current_end: null }, now).hasAccess, true, status);
  }
  assert.equal(entitlementFromSubscription({ status: 'created', current_end: null }, now).hasAccess, false);
  assert.equal(entitlementFromSubscription({ status: 'expired', current_end: null }, now).hasAccess, false);
});

test('entitlement: cancelled keeps access only until the paid period ends', () => {
  const now = Date.UTC(2026, 9, 12);
  const future = Math.floor(now / 1000) + 86400;
  const past = Math.floor(now / 1000) - 86400;

  const stillPaid = entitlementFromSubscription({ status: 'cancelled', current_end: future }, now);
  assert.equal(stillPaid.hasAccess, true);
  assert.equal(stillPaid.currentPeriodEndMs, future * 1000);

  assert.equal(entitlementFromSubscription({ status: 'cancelled', current_end: past }, now).hasAccess, false);
  assert.equal(entitlementFromSubscription({ status: 'halted', current_end: past }, now).hasAccess, false);
});

test('entitlement: a ₹1 trial gives access until the first scheduled charge', () => {
  const now = Date.UTC(2026, 9, 19);
  const firstCharge = Math.floor(now / 1000) + 7 * 86400;
  const trial = entitlementFromSubscription({ status: 'authenticated', current_end: null, start_at: firstCharge }, now);
  assert.equal(trial.hasAccess, true);
  assert.equal(trial.currentPeriodEndMs, firstCharge * 1000);

  // Once billing starts, the real billing period takes over.
  const billed = entitlementFromSubscription({ status: 'active', current_end: firstCharge + 30 * 86400, start_at: firstCharge }, now);
  assert.equal(billed.currentPeriodEndMs, (firstCharge + 30 * 86400) * 1000);

  // An unpaid checkout ("created") never grants access, even with a start date.
  assert.equal(entitlementFromSubscription({ status: 'created', current_end: null, start_at: firstCharge }, now).hasAccess, false);
});

test('entitlement: a trial cancelled early keeps access to the trial end, abandoned checkouts never do', () => {
  const now = Date.UTC(2026, 9, 19);
  const trialEnd = Math.floor(now / 1000) + 5 * 86400;
  const cancelledTrial = { status: 'cancelled', current_end: null, start_at: trialEnd };

  const paidTrial = entitlementFromSubscription(cancelledTrial, now, { wasAuthorised: true });
  assert.equal(paidTrial.hasAccess, true);
  assert.equal(paidTrial.currentPeriodEndMs, trialEnd * 1000);

  // Same subscription, but the customer never authorised it (closed checkout).
  assert.equal(entitlementFromSubscription(cancelledTrial, now).hasAccess, false);
  // After the trial date has passed, access ends.
  assert.equal(entitlementFromSubscription(cancelledTrial, (trialEnd + 60) * 1000, { wasAuthorised: true }).hasAccess, false);
});
