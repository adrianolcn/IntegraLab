import type { TFunction } from 'i18next';
import { ApiError } from './api';

// Messages the API sends in English, whatever the interface language is.
const knownMessages: Record<string, string> = {
  'Invalid email or password': 'errors.invalidCredentials',
  'Email is already registered': 'errors.emailInUse',
  'Current password is incorrect': 'errors.wrongPassword',
  'Invalid or expired link': 'errors.invalidLink',
};

export function errorMessage(error: unknown, t: TFunction): string {
  if (error instanceof ApiError) {
    if (error.status === 429) return t('errors.rateLimited');
    if (knownMessages[error.message]) return t(knownMessages[error.message]);
    if (error.code === 'VALIDATION_ERROR') return t('errors.checkFields');
  }
  return t('errors.generic');
}
