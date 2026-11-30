import { Link } from 'react-router-dom';
import { formatPrice } from '@food-ordering/ui';
import { selectCartCount, selectCartTotal, useCartStore } from '@/store/cart.store';

export default function CartBar() {
  const count = useCartStore(selectCartCount);
  const total = useCartStore(selectCartTotal);
  if (count === 0) return null;

  return (
    <div className="fixed inset-x-0 bottom-0 z-10 p-4">
      <Link
        to="/cart"
        className="container flex h-14 max-w-xl items-center justify-between rounded-xl bg-primary px-5 font-semibold text-primary-foreground shadow-lg"
      >
        <span>{count} item{count > 1 ? 's' : ''} · {formatPrice(total)}</span>
        <span>View cart →</span>
      </Link>
    </div>
  );
}
