import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { CheckCircle2, Circle } from 'lucide-react';
import { subscribeTopic, topics } from '@food-ordering/api-client';
import type { OrderSocketPayload, OrderStatus } from '@food-ordering/types';
import { Button, Card, cn } from '@food-ordering/ui';
import { useAuthStore } from '@/store/auth.store';

const STEPS: { status: OrderStatus; label: string }[] = [
  { status: 'PLACED', label: 'Order placed' },
  { status: 'PAID', label: 'Payment confirmed' },
  { status: 'ACCEPTED', label: 'Restaurant accepted' },
  { status: 'PREPARING', label: 'Preparing your food' },
  { status: 'OUT_FOR_DELIVERY', label: 'Out for delivery' },
  { status: 'DELIVERED', label: 'Delivered' },
];

export default function OrderTrackingPage() {
  const { orderId = '' } = useParams();
  const userId = useAuthStore((s) => s.user?.userId);
  const [status, setStatus] = useState<OrderStatus>('PLACED');

  useEffect(() => {
    if (!userId) return;
    return subscribeTopic<OrderSocketPayload>(topics.customerOrders(userId), (msg) => {
      if (msg.orderId === orderId) setStatus(msg.status);
    });
  }, [userId, orderId]);

  const current = STEPS.findIndex((s) => s.status === status);

  return (
    <div className="mx-auto max-w-lg space-y-4">
      <div>
        <h1 className="text-2xl font-bold">Tracking your order</h1>
        <p className="text-sm text-muted-foreground">Order #{orderId.slice(0, 8)}</p>
      </div>
      <Card className="p-5">
        <ol className="space-y-4">
          {STEPS.map((step, i) => {
            const done = i <= current;
            return (
              <li key={step.status} className="flex items-center gap-3">
                {done ? (
                  <CheckCircle2 className="h-6 w-6 text-success" />
                ) : (
                  <Circle className="h-6 w-6 text-muted-foreground" />
                )}
                <span className={cn(done ? 'font-semibold' : 'text-muted-foreground', i === current && 'text-primary')}>
                  {step.label}
                </span>
              </li>
            );
          })}
        </ol>
      </Card>
      <Link to="/"><Button variant="outline" className="w-full">Back to home</Button></Link>
    </div>
  );
}
