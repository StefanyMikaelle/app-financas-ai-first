const LONG_NUMBER = /\d(?:[\s.\-]?\d){10,}/g;

export const HIDDEN_NUMBER = '[número oculto]';

// Any digit run with 11+ digits (CPF, card, account) is hidden entirely, whatever its grouping.
export function maskSensitive(text: string) {
  return text.replace(LONG_NUMBER, HIDDEN_NUMBER);
}
