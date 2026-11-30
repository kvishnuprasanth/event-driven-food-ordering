import { useParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Minus, Plus } from 'lucide-react';
import { productApi, storeApi } from '@food-ordering/api-client';
import { Badge, Button, Card, Skeleton, formatPrice } from '@food-ordering/ui';
import { useCartStore } from '@/store/cart.store';
import CartBar from './CartBar';

export default function StoreDetailPage() {
  const { storeId = '' } = useParams();
  const { items, add, decrement } = useCartStore();

  const store = useQuery({
    queryKey: ['store', storeId],
    queryFn: () => storeApi.get(storeId).then((r) => r.data),
  });
  const products = useQuery({
    queryKey: ['products', storeId],
    queryFn: () => productApi.listByStore(storeId).then((r) => r.data),
  });

  const qty = (productId: string) => items.find((i) => i.product.id === productId)?.quantity ?? 0;

  return (
    <div className="space-y-6 pb-24">
      {store.isLoading ? (
        <Skeleton className="h-16 w-72" />
      ) : (
        <div>
          <h1 className="text-3xl font-bold">{store.data?.name}</h1>
          <p className="text-muted-foreground">{store.data?.address}</p>
        </div>
      )}

      <div className="space-y-3">
        {products.isLoading &&
          Array.from({ length: 4 }, (_, i) => <Skeleton key={i} className="h-24 rounded-xl" />)}

        {products.data?.map((p) => (
          <Card key={p.id} className="flex items-center justify-between gap-4 p-4">
            <div className="min-w-0">
              <div className="flex items-center gap-2">
                <h3 className="font-semibold">{p.name}</h3>
                {!p.available && <Badge tone="danger">Sold out</Badge>}
              </div>
              <p className="line-clamp-2 text-sm text-muted-foreground">{p.description}</p>
              <p className="mt-1 font-semibold">{formatPrice(p.price)}</p>
            </div>
            {qty(p.id) === 0 ? (
              <Button variant="outline" disabled={!p.available} onClick={() => add(p)}>
                Add
              </Button>
            ) : (
              <div className="flex items-center gap-2 rounded-lg border border-primary px-1 text-primary">
                <Button variant="ghost" size="sm" onClick={() => decrement(p.id)} aria-label="Remove one">
                  <Minus className="h-4 w-4" />
                </Button>
                <span className="w-5 text-center font-semibold">{qty(p.id)}</span>
                <Button variant="ghost" size="sm" onClick={() => add(p)} aria-label="Add one">
                  <Plus className="h-4 w-4" />
                </Button>
              </div>
            )}
          </Card>
        ))}
      </div>

      <CartBar />
    </div>
  );
}
