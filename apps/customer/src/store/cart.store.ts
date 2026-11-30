import { create } from 'zustand';
import { persist } from 'zustand/middleware';
import type { CartItem, Product } from '@food-ordering/types';

interface CartState {
  storeId: string | null;
  items: CartItem[];
  add: (product: Product) => void;
  decrement: (productId: string) => void;
  clear: () => void;
}

export const useCartStore = create<CartState>()(
  persist(
    (set, get) => ({
      storeId: null,
      items: [],
      add: (product) => {
        const { storeId, items } = get();
        // A cart holds items from one store only; switching stores starts fresh
        const base = storeId === product.storeId ? items : [];
        const existing = base.find((i) => i.product.id === product.id);
        set({
          storeId: product.storeId,
          items: existing
            ? base.map((i) => (i === existing ? { ...i, quantity: i.quantity + 1 } : i))
            : [...base, { product, quantity: 1 }],
        });
      },
      decrement: (productId) =>
        set((s) => {
          const items = s.items
            .map((i) => (i.product.id === productId ? { ...i, quantity: i.quantity - 1 } : i))
            .filter((i) => i.quantity > 0);
          return { items, storeId: items.length ? s.storeId : null };
        }),
      clear: () => set({ items: [], storeId: null }),
    }),
    { name: 'food-ordering-cart' },
  ),
);

export const selectCartTotal = (s: CartState) =>
  s.items.reduce((sum, i) => sum + i.product.price * i.quantity, 0);

export const selectCartCount = (s: CartState) => s.items.reduce((n, i) => n + i.quantity, 0);
