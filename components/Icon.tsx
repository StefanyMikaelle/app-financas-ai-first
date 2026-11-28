import { ColorValue } from 'react-native';
import { SymbolView } from 'expo-symbols';

const ICONS = {
  home: { ios: 'house.fill', android: 'home', web: 'home' },
  list: { ios: 'list.bullet.rectangle', android: 'receipt_long', web: 'receipt_long' },
  camera: { ios: 'camera.fill', android: 'photo_camera', web: 'photo_camera' },
  goal: { ios: 'flag.fill', android: 'flag', web: 'flag' },
  cart: { ios: 'cart.fill', android: 'shopping_cart', web: 'shopping_cart' },
  mic: { ios: 'mic.fill', android: 'mic', web: 'mic' },
  image: { ios: 'photo.on.rectangle', android: 'image', web: 'image' },
  add: { ios: 'plus.circle.fill', android: 'add_circle', web: 'add_circle' },
  trash: { ios: 'trash', android: 'delete', web: 'delete' },
  sparkles: { ios: 'sparkles', android: 'auto_awesome', web: 'auto_awesome' },
  check: { ios: 'checkmark.circle.fill', android: 'check_circle', web: 'check_circle' },
  circle: { ios: 'circle', android: 'radio_button_unchecked', web: 'radio_button_unchecked' },
} as const;

export type IconName = keyof typeof ICONS;

export function Icon({ name, color, size = 22 }: { name: IconName; color: ColorValue; size?: number }) {
  return <SymbolView name={ICONS[name] as any} tintColor={color} size={size} />;
}
