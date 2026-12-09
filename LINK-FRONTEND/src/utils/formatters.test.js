import test from 'node:test';
import assert from 'node:assert/strict';
import {
  extractErrorMessage,
  extractValidationErrors,
  isValidHttpUrl,
} from './formatters.js';

test('isValidHttpUrl accepts http/https and rejects unsafe schemes', () => {
  assert.equal(isValidHttpUrl('https://example.com/path?a=1'), true);
  assert.equal(isValidHttpUrl('http://localhost:8080/test'), true);
  assert.equal(isValidHttpUrl('javascript:alert(1)'), false);
  assert.equal(isValidHttpUrl('data:text/html,<h1>x</h1>'), false);
  assert.equal(isValidHttpUrl('not-a-url'), false);
});

test('extractErrorMessage prefers validation errors then API message', () => {
  const errWithValidation = {
    response: {
      data: {
        message: 'Validation failed',
        validationErrors: { originalUrl: 'Destination URL is required' },
      },
    },
  };
  assert.equal(extractErrorMessage(errWithValidation), 'Destination URL is required');
  assert.deepEqual(extractValidationErrors(errWithValidation), {
    originalUrl: 'Destination URL is required',
  });

  const errWithMessage = { response: { data: { message: 'Alias already in use' } } };
  assert.equal(extractErrorMessage(errWithMessage), 'Alias already in use');
});
