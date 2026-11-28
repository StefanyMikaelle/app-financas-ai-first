export function maskSensitive(text: string) {
  return text
    .replace(/\b\d{3}[.\s]?\d{3}[.\s]?\d{3}[-\s]?\d{2}\b/g, '***.***.***-**')
    .replace(/\b(?:\d[ -]?){9,15}(\d{4})\b/g, '**** **** **** $1');
}
