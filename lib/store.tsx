import AsyncStorage from '@react-native-async-storage/async-storage';
import { createContext, ReactNode, useContext, useEffect, useMemo, useReducer, useRef } from 'react';

import { AppState, CategoryRule, Goal, ShoppingItem, Transaction } from './types';

const STORAGE_KEY = '@fina/state/v1';

const initialState: AppState = {
  transactions: [],
  goals: [],
  shoppingItems: [],
  categoryRules: [],
};

type Action =
  | { type: 'hydrate'; state: AppState }
  | { type: 'addTransactions'; transactions: Transaction[] }
  | { type: 'updateTransaction'; transaction: Transaction }
  | { type: 'removeTransaction'; id: string }
  | { type: 'addGoal'; goal: Goal }
  | { type: 'updateGoal'; goal: Goal }
  | { type: 'removeGoal'; id: string }
  | { type: 'addShoppingItems'; items: ShoppingItem[] }
  | { type: 'updateShoppingItems'; items: ShoppingItem[] }
  | { type: 'removeShoppingItem'; id: string }
  | { type: 'clearPurchased' }
  | { type: 'upsertRule'; rule: CategoryRule };

export function reducer(state: AppState, action: Action): AppState {
  switch (action.type) {
    case 'hydrate':
      return { ...initialState, ...action.state };
    case 'addTransactions':
      return { ...state, transactions: [...action.transactions, ...state.transactions] };
    case 'updateTransaction':
      return {
        ...state,
        transactions: state.transactions.map((t) => (t.id === action.transaction.id ? action.transaction : t)),
      };
    case 'removeTransaction':
      return { ...state, transactions: state.transactions.filter((t) => t.id !== action.id) };
    case 'addGoal':
      return { ...state, goals: [...state.goals, action.goal] };
    case 'updateGoal':
      return { ...state, goals: state.goals.map((g) => (g.id === action.goal.id ? action.goal : g)) };
    case 'removeGoal':
      return { ...state, goals: state.goals.filter((g) => g.id !== action.id) };
    case 'addShoppingItems':
      return { ...state, shoppingItems: [...state.shoppingItems, ...action.items] };
    case 'updateShoppingItems': {
      const byId = new Map(action.items.map((i) => [i.id, i]));
      return { ...state, shoppingItems: state.shoppingItems.map((i) => byId.get(i.id) ?? i) };
    }
    case 'removeShoppingItem':
      return { ...state, shoppingItems: state.shoppingItems.filter((i) => i.id !== action.id) };
    case 'clearPurchased':
      return { ...state, shoppingItems: state.shoppingItems.filter((i) => !i.purchased) };
    case 'upsertRule': {
      const pattern = action.rule.pattern.toLowerCase().trim();
      if (!pattern) return state;
      const others = state.categoryRules.filter((r) => r.pattern !== pattern);
      return { ...state, categoryRules: [...others, { ...action.rule, pattern }] };
    }
  }
}

interface StoreValue {
  state: AppState;
  ready: boolean;
  dispatch: (action: Action) => void;
}

const StoreContext = createContext<StoreValue | null>(null);

export function StoreProvider({ children }: { children: ReactNode }) {
  const [state, dispatch] = useReducer(reducer, initialState);
  const ready = useRef(false);

  useEffect(() => {
    AsyncStorage.getItem(STORAGE_KEY)
      .then((raw) => {
        if (raw) dispatch({ type: 'hydrate', state: JSON.parse(raw) });
      })
      .catch(() => {})
      .finally(() => {
        ready.current = true;
      });
  }, []);

  useEffect(() => {
    if (!ready.current) return;
    AsyncStorage.setItem(STORAGE_KEY, JSON.stringify(state)).catch(() => {});
  }, [state]);

  const value = useMemo(() => ({ state, dispatch, ready: ready.current }), [state]);
  return <StoreContext.Provider value={value}>{children}</StoreContext.Provider>;
}

export function useStore() {
  const ctx = useContext(StoreContext);
  if (!ctx) throw new Error('useStore deve ser usado dentro de StoreProvider');
  return ctx;
}
