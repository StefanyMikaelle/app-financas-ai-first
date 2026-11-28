import { Tabs } from 'expo-router';

import { Icon, IconName } from '@/components/Icon';
import { useClientOnlyValue } from '@/components/useClientOnlyValue';
import { palette } from '@/constants/Colors';

const TABS: { name: string; title: string; icon: IconName }[] = [
  { name: 'index', title: 'Início', icon: 'home' },
  { name: 'lancamentos', title: 'Lançamentos', icon: 'list' },
  { name: 'capturar', title: 'Capturar', icon: 'camera' },
  { name: 'metas', title: 'Metas', icon: 'goal' },
  { name: 'compras', title: 'Compras', icon: 'cart' },
];

export default function TabLayout() {
  const headerShown = useClientOnlyValue(false, true);
  return (
    <Tabs
      screenOptions={{
        tabBarActiveTintColor: palette.primary,
        tabBarInactiveTintColor: '#94a3b8',
        headerShown,
        headerTitleStyle: { fontWeight: '700' },
      }}>
      {TABS.map((tab) => (
        <Tabs.Screen
          key={tab.name}
          name={tab.name}
          options={{
            title: tab.title,
            tabBarIcon: ({ color }) => <Icon name={tab.icon} color={color} size={24} />,
          }}
        />
      ))}
    </Tabs>
  );
}
