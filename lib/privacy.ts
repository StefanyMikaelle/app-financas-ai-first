export function maskSensitive(text: string) {
  return text
    .replace(/\b(?:\d[ -]?){12,15}(\d{4})\b/g, '**** **** **** $1')
    .replace(/\b\d{3}\.?\d{3}\.?\d{3}-?\d{2}\b/g, '***.***.***-**');
}
