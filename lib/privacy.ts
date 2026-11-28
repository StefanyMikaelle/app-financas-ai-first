const CARD = /\b(?:\d{4}[ -]?\d{4}[ -]?\d{4}[ -]?\d{1,7}|\d{4}[ -]?\d{6}[ -]?\d{4,5}|\d{13,19})\b/g;
const CPF = /\b\d{3}[.\s]?\d{3}[.\s]?\d{3}[-\s]?\d{2}\b/g;

export function maskSensitive(text: string) {
  return text
    .replace(CARD, (card) => `**** **** **** ${card.replace(/\D/g, '').slice(-4)}`)
    .replace(CPF, '***.***.***-**');
}
