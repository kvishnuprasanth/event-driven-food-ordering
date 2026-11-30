import { Link, useNavigate } from 'react-router-dom';
import { Minus, Plus, ShoppingBag } from 'lucide-react';
import { Button, Card, CardContent, CardHeader, CardTitle, formatPrice } from '@food-ordering/ui';
import { selectCartTotal, useCartStore } from '@/store/cart.store';
import { DELIVERY_FEE } from '@/lib/pricing';


export default function CartPage() {
  const navigate = useNavigate();
  const { items, add, decrement, clear } = useCartStore();
  const subtotal = useCartStore(selectCartTotal);

  if (items.length === 0) {
    return (
      <div className="flex flex-col items-center gap-4 py-20 text-center">
        <ShoppingBag className="h-14 w-14 text-muted-foreground" />
        <h1 className="text-2xl font-bold">Your cart is empty</h1>
        <Link to="/"><Button>Browse restaurants</Button></Link>
      </div>
    );
  }

  return (
    <div className="mx-auto grid max-w-4xl gap-6 md:grid-cols-[1fr_320px]">
      <Card>
        <CardHeader className="flex-row items-center justify-between">
          <CardTitle>{items[0].product.storeName}</CardTitle>
          <Button variant="ghost" size="sm" onClick={clear}>Clear</Button>
        </CardHeader>
        <CardContent className="divide-y">
          {items.map(({ product, quantity }) => (
            <div key={product.id} className="flex items-center justify-between py-3">
              <div>
                <p className="font-medium">{product.name}</p>
                <p className="text-sm text-muted-foreground">{formatPrice(product.price)}</p>
              </div>
              <div className="flex items-center gap-2">
                <Button variant="outline" size="sm" onClick={() => decrement(product.id)} aria-label="Remove one">
                  <Minus className="h-4 w-4" />
                </Button>
                <span className="w-5 text-center">{quantity}</span>
                <Button variant="outline" size="sm" onClick={() => add(product)} aria-label="Add one">
                  <Plus className="h-4 w-4" />
                </Button>
              </div>
            </div>
          ))}
        </CardContent>
      </Card>

      <Card className="h-fit">
        <CardHeader><CardTitle>Bill details</CardTitle></CardHeader>
        <CardContent className="space-y-2 text-sm">
          <Row label="Item total" value={formatPrice(subtotal)} />
          <Row label="Delivery fee" value={formatPrice(DELIVERY_FEE)} />
          <div className="border-t pt-2">
            <Row label="To pay" value={formatPrice(subtotal + DELIVERY_FEE)} strong />
          </div>
          <Button className="mt-3 w-full" size="lg" onClick={() => navigate('/checkout')}>
            Proceed to checkout
          </Button>
        </CardContent>
      </Card>
    </div>
  );
}

function Row({ label, value, strong }: { label: string; value: string; strong?: boolean }) {
  return (
    <div className={`flex justify-between ${strong ? 'text-base font-bold' : ''}`}>
      <span>{label}</span>
      <span>{value}</span>
    </div>
  );
}

