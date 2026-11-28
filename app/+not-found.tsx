import { Link, Stack } from 'expo-router';

import { EmptyState, Screen } from '@/components/ui';

export default function NotFoundScreen() {
  return (
    <>
      <Stack.Screen options={{ title: 'Ops!' }} />
      <Screen>
        <EmptyState title="Página não encontrada" description="Esta tela não existe." />
        <Link href="/" style={{ color: '#4f46e5', textAlign: 'center', marginTop: 12 }}>
          Voltar ao início
        </Link>
      </Screen>
    </>
  );
}
