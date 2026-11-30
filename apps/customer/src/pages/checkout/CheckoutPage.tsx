import { useRef, useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { useMutation } from '@tanstack/react-query';
import { ShieldCheck } from 'lucide-react';
import { orderApi, paymentApi } from '@food-ordering/api-client';
import { Button, Card, CardContent, CardHeader, CardTitle, formatPrice } from '@food-ordering/ui';
import { useAuthStore } from '@/store/auth.store';
import { selectCartTotal, useCartStore } from '@/store/cart.store';
import { DELIVERY_FEE } from '@/lib/pricing';
import { openRazorpay } from '@/lib/razorpay';
import { errorMessage } from '@/lib/errors';

export default function CheckoutPage() {
  const navigate = useNavigate();
  const user = useAuthStore((s) => s.user);
  const { items, storeId, clear } = useCartStore();
  const total = useCartStore(selectCartTotal) + DELIVERY_FEE;
  const [notice, setNotice] = useState<string | null>(null);

  // One idempotency key per checkout attempt; retries reuse it so the
  // payment service can never create a second charge for the same click.
  const idempotencyKey = useRef(crypto.randomUUID());
  const orderId = useRef<string | null>(null);

  const checkout = useMutation({
    mutationFn: async () => {
      if (!orderId.current) {
        const { data } = await orderApi.place({
          customerId: user!.userId,
          restaurantId: storeId!,
          items: items.flatMap((i) => Array<string>(i.quantity).fill(i.product.id)),
          totalAmount: total,
        });
        orderId.current = data.orderId;
      }

      const { data: intent } = await paymentApi.createIntent(
        { orderId: orderId.current, amount: total },
        idempotencyKey.current,
      );
      const result = await openRazorpay({
        gatewayOrderId: intent.gatewayOrderId,
        amount: intent.amount,
        currency: intent.currency,
        paymentKey: intent.paymentKey,
      });
      return { orderId: orderId.current, result };
    },
    onSuccess: ({ orderId: id, result }) => {
      if (result === 'dismissed') {
        setNotice('Payment was not completed. You can retry safely — you will not be charged twice.');
        return;
      }
      clear();
      navigate(`/orders/${id}`, { replace: true });
    },
  });

  if (items.length === 0 && !checkout.isSuccess) return <Navigate to="/cart" replace />;

  return (
    <div className="mx-auto max-w-lg space-y-4">
      <h1 className="text-2xl font-bold">Checkout</h1>
      <Card>
        <CardHeader><CardTitle>Order summary</CardTitle></CardHeader>
        <CardContent className="space-y-2 text-sm">
          {items.map(({ product, quantity }) => (
            <div key={product.id} className="flex justify-between">
              <span>{quantity} × {product.name}</span>
              <span>{formatPrice(product.price * quantity)}</span>
            </div>
          ))}
          <div className="flex justify-between border-t pt-2 text-base font-bold">
            <span>Total</span>
            <span>{formatPrice(total)}</span>
          </div>
        </CardContent>
      </Card>

      {notice && <p className="text-sm text-warning">{notice}</p>}
      {checkout.isError && <p className="text-sm text-danger">{errorMessage(checkout.error, 'Checkout failed. Please retry.')}</p>}

      <Button className="w-full" size="lg" disabled={checkout.isPending} onClick={() => checkout.mutate()}>
        {checkout.isPending ? 'Processing…' : `Pay ${formatPrice(total)}`}
      </Button>
      <p className="flex items-center justify-center gap-1 text-xs text-muted-foreground">
        <ShieldCheck className="h-4 w-4" /> Payments are processed securely by Razorpay
      </p>
    </div>
  );
}
