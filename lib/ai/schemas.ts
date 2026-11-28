import { z } from 'zod';

import { CATEGORIES } from '../categories';
import { CategoryId } from '../types';

const categoryIds = CATEGORIES.map((c) => c.id) as [CategoryId, ...CategoryId[]];

const isoDate = z.string().regex(/^\d{4}-\d{2}-\d{2}$/);
const money = z.coerce.number().finite().nonnegative();
const confidence = z.coerce.number().min(0).max(1).catch(0.5);
const category = z.enum(categoryIds).catch('outros');

export const receiptItemSchema = z.object({
  name: z.string().min(1),
  quantity: z.coerce.number().positive().catch(1),
  unitPrice: money.optional(),
  total: money,
});

export const receiptSchema = z.object({
  kind: z.literal('receipt'),
  type: z.enum(['entrada', 'saida']).catch('saida'),
  merchant: z.string().catch('Estabelecimento'),
  description: z.string().optional(),
  date: isoDate,
  total: money,
  categoryId: category,
  paymentMethod: z.string().optional(),
  installments: z.coerce.number().int().positive().optional(),
  items: z.array(receiptItemSchema).catch([]),
  confidence,
});

export const invoiceLineSchema = z.object({
  date: isoDate,
  description: z.string().min(1),
  amount: money,
  categoryId: category,
  installment: z
    .object({ current: z.coerce.number().int().positive(), total: z.coerce.number().int().positive() })
    .optional(),
});

export const invoiceSchema = z.object({
  kind: z.literal('invoice'),
  issuer: z.string().optional(),
  dueDate: isoDate.optional(),
  transactions: z.array(invoiceLineSchema),
  confidence,
});

export const spokenTransactionSchema = z.object({
  type: z.enum(['entrada', 'saida']),
  amount: money,
  date: isoDate,
  description: z.string().min(1),
  categoryId: category,
  installments: z.coerce.number().int().positive().optional(),
  confidence,
});

export const shoppingListSchema = z.object({
  items: z.array(
    z.object({
      name: z.string().min(1),
      quantity: z.coerce.number().positive().catch(1),
      unit: z.string().optional(),
    }),
  ),
});

export type ReceiptExtraction = z.infer<typeof receiptSchema>;
export type InvoiceExtraction = z.infer<typeof invoiceSchema>;
export type SpokenTransaction = z.infer<typeof spokenTransactionSchema>;
export type ShoppingListExtraction = z.infer<typeof shoppingListSchema>;

export type AiTask = 'receipt' | 'invoice' | 'spoken-transaction' | 'shopping-list';

export const schemaFor = {
  receipt: receiptSchema,
  invoice: invoiceSchema,
  'spoken-transaction': spokenTransactionSchema,
  'shopping-list': shoppingListSchema,
} as const;

export interface AiTaskResult {
  receipt: ReceiptExtraction;
  invoice: InvoiceExtraction;
  'spoken-transaction': SpokenTransaction;
  'shopping-list': ShoppingListExtraction;
}

export interface AiRequest {
  task: AiTask;
  text?: string;
  imageBase64?: string;
  mimeType?: string;
  today: string;
}

export type AiMode = 'ia' | 'simulado';

export interface AiResponse<T extends AiTask = AiTask> {
  mode: AiMode;
  data: AiTaskResult[T];
}
