export type TransactionType = 'entrada' | 'saida';

export type TransactionSource = 'foto' | 'imagem' | 'voz' | 'texto' | 'manual';

export type CategoryId =
  | 'alimentacao'
  | 'mercado'
  | 'transporte'
  | 'moradia'
  | 'saude'
  | 'educacao'
  | 'lazer'
  | 'assinaturas'
  | 'compras'
  | 'salario'
  | 'outras_entradas'
  | 'outros';

export interface ReceiptItem {
  name: string;
  quantity: number;
  unitPrice?: number;
  total: number;
}

export interface Transaction {
  id: string;
  type: TransactionType;
  amount: number;
  date: string;
  description: string;
  merchant?: string;
  categoryId: CategoryId;
  source: TransactionSource;
  installment?: { current: number; total: number; groupId: string };
  items?: ReceiptItem[];
  imageUri?: string;
  aiConfidence?: number;
  createdAt: string;
}

export interface Goal {
  id: string;
  name: string;
  targetAmount: number;
  savedAmount: number;
  targetDate: string;
  createdAt: string;
}

export interface ShoppingItem {
  id: string;
  name: string;
  quantity: number;
  unit?: string;
  estimatedPrice?: number;
  purchased: boolean;
  paidPrice?: number;
}

export interface CategoryRule {
  pattern: string;
  categoryId: CategoryId;
}

export interface AppState {
  transactions: Transaction[];
  goals: Goal[];
  shoppingItems: ShoppingItem[];
  categoryRules: CategoryRule[];
}
