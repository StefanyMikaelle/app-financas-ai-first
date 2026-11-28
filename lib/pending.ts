import { AiMode, InvoiceExtraction, ReceiptExtraction } from './ai/schemas';
import { TransactionSource } from './types';

export interface PendingCapture {
  mode: AiMode;
  source: TransactionSource;
  imageUri?: string;
  extraction: ReceiptExtraction | InvoiceExtraction;
}

let pending: PendingCapture | null = null;

export function setPendingCapture(capture: PendingCapture) {
  pending = capture;
}

export function getPendingCapture() {
  return pending;
}

export function clearPendingCapture() {
  pending = null;
}
