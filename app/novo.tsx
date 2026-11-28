import { router } from 'expo-router';

import { TransactionForm } from '@/components/TransactionForm';
import { Screen } from '@/components/ui';
import { useStore } from '@/lib/store';
import { buildTransactions } from '@/lib/transactions';

export default function NewTransactionScreen() {
  const { dispatch } = useStore();
  return (
    <Screen>
      <TransactionForm
        onCancel={() => router.back()}
        onSubmit={(draft) => {
          dispatch({ type: 'addTransactions', transactions: buildTransactions(draft, { source: 'manual' }) });
          router.back();
        }}
      />
    </Screen>
  );
}
