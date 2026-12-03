/**
 * Shared frontend validation helpers for authentication forms.
 */

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const PHONE_DIGITS_PATTERN = /^\+?[\d\s()-]{7,20}$/;

export function validateEmail(email) {
  const trimmed = email.trim();
  if (!trimmed) {
    return 'Email address is required.';
  }
  if (!EMAIL_PATTERN.test(trimmed)) {
    return 'Please enter a valid email address.';
  }
  return '';
}

export function validatePassword(password, { minLength = 8, label = 'Password' } = {}) {
  if (!password) {
    return `${label} is required.`;
  }
  if (password.length < minLength) {
    return `${label} must be at least ${minLength} characters long.`;
  }
  return '';
}

export function validateFullName(name) {
  const trimmed = name.trim();
  if (!trimmed) {
    return 'Full name is required.';
  }
  if (trimmed.length < 2) {
    return 'Full name must be at least 2 characters.';
  }
  return '';
}

export function validatePhone(phone) {
  const trimmed = phone.trim();
  if (!trimmed) {
    return 'Phone number is required.';
  }
  const digitCount = trimmed.replace(/\D/g, '').length;
  if (!PHONE_DIGITS_PATTERN.test(trimmed) || digitCount < 7 || digitCount > 15) {
    return 'Please enter a valid phone number (7 to 15 digits).';
  }
  return '';
}

export function validateConfirmPassword(password, confirmPassword) {
  if (!confirmPassword) {
    return 'Please confirm your password.';
  }
  if (password !== confirmPassword) {
    return 'Passwords do not match.';
  }
  return '';
}
