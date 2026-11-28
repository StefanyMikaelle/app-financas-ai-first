import { useSyncExternalStore } from 'react';

const subscribe = () => () => {};

// `useSyncExternalStore` returns the server value during static rendering and hydration, then the client value.
export function useClientOnlyValue<S, C>(server: S, client: C): S | C {
  return useSyncExternalStore<S | C>(subscribe, () => client, () => server);
}
