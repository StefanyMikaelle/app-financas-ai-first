import { CategoryId, TransactionType } from './types';

export interface Category {
  id: CategoryId;
  label: string;
  color: string;
  type: TransactionType;
  keywords: string[];
}

export const CATEGORIES: Category[] = [
  { id: 'mercado', label: 'Mercado', color: '#16a34a', type: 'saida', keywords: ['mercado', 'supermercado', 'atacad', 'carrefour', 'assai', 'assaí', 'extra', 'pao de acucar', 'hortifruti', 'sacolao'] },
  { id: 'alimentacao', label: 'Alimentação', color: '#f97316', type: 'saida', keywords: ['restaurante', 'lanche', 'ifood', 'padaria', 'pizza', 'hamburguer', 'burger', 'cafe', 'café', 'bar ', 'almoço', 'almoco', 'jantar', 'mcdonald', 'subway', 'açaí', 'acai'] },
  { id: 'transporte', label: 'Transporte', color: '#0ea5e9', type: 'saida', keywords: ['uber', '99', 'taxi', 'táxi', 'combustivel', 'combustível', 'gasolina', 'posto', 'shell', 'ipiranga', 'estacionamento', 'onibus', 'ônibus', 'metro', 'metrô', 'pedagio', 'pedágio'] },
  { id: 'moradia', label: 'Moradia', color: '#8b5cf6', type: 'saida', keywords: ['aluguel', 'condominio', 'condomínio', 'luz', 'energia', 'enel', 'cemig', 'agua', 'água', 'sabesp', 'gas', 'gás', 'internet', 'iptu'] },
  { id: 'saude', label: 'Saúde', color: '#ef4444', type: 'saida', keywords: ['farmacia', 'farmácia', 'drogaria', 'droga', 'medico', 'médico', 'consulta', 'exame', 'hospital', 'dentista', 'plano de saude', 'academia'] },
  { id: 'educacao', label: 'Educação', color: '#eab308', type: 'saida', keywords: ['escola', 'faculdade', 'curso', 'livro', 'livraria', 'mensalidade', 'udemy', 'alura'] },
  { id: 'lazer', label: 'Lazer', color: '#ec4899', type: 'saida', keywords: ['cinema', 'show', 'ingresso', 'viagem', 'hotel', 'parque', 'teatro', 'balada'] },
  { id: 'assinaturas', label: 'Assinaturas', color: '#6366f1', type: 'saida', keywords: ['netflix', 'spotify', 'disney', 'prime', 'hbo', 'max', 'youtube', 'icloud', 'google one', 'assinatura', 'globoplay'] },
  { id: 'compras', label: 'Compras', color: '#14b8a6', type: 'saida', keywords: ['loja', 'shopping', 'amazon', 'mercado livre', 'shopee', 'magalu', 'renner', 'roupa', 'sapato', 'eletronico', 'eletrônico'] },
  { id: 'outros', label: 'Outros', color: '#64748b', type: 'saida', keywords: [] },
  { id: 'salario', label: 'Salário', color: '#22c55e', type: 'entrada', keywords: ['salario', 'salário', 'pagamento', 'holerite', 'pro labore', 'pró-labore'] },
  { id: 'outras_entradas', label: 'Outras entradas', color: '#10b981', type: 'entrada', keywords: ['pix recebido', 'recebi', 'freela', 'reembolso', 'venda', 'rendimento'] },
];

export const CATEGORY_MAP: Record<CategoryId, Category> = Object.fromEntries(
  CATEGORIES.map((c) => [c.id, c]),
) as Record<CategoryId, Category>;

export function categoriesFor(type: TransactionType) {
  return CATEGORIES.filter((c) => c.type === type);
}
