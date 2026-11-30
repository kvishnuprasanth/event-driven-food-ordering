import { useEffect, useState } from 'react';
import { LogOut, Moon } from 'lucide-react';
import { subscribeTopic, topics } from '@food-ordering/api-client';
import type { OrderSocketPayload, OrderStatus } from '@food-ordering/types';
import { Badge, Button, Card, formatPrice, type BadgeProps } from '@food-ordering/ui';
import { useAuthStore } from '@/store/auth.store';
import { toggleTheme } from '@/lib/theme';

const COLUMNS: { title: string; statuses: OrderStatus[]; tone: BadgeProps['tone'] }[] = [
  { title: 'New', statuses: ['PLACED', 'PAID'], tone: 'primary' },
  { title: 'Preparing', statuses: ['ACCEPTED', 'PREPARING'], tone: 'warning' },
  { title: 'Done', statuses: ['OUT_FOR_DELIVERY', 'DELIVERED'], tone: 'success' },
];

export default function OrdersBoardPage() {
  const { user, logout } = useAuthStore();
  const [orders, setOrders] = useState<Record<string, OrderSocketPayload>>({});

  useEffect(() => {
    if (!user) return;
    // Latest event per order wins, so the card moves column as status changes
    return subscribeTopic<OrderSocketPayload>(topics.vendorOrders(user.userId), (msg) =>
      setOrders((prev) => ({ ...prev, [msg.orderId]: msg })),
    );
  }, [user]);

  const list = Object.values(orders).sort((a, b) => (b.receivedAt ?? '').localeCompare(a.receivedAt ?? ''));

  return (
    <div className="min-h-screen">
      <header className="flex h-16 items-center justify-between border-b px-4 md:px-6">
        <h1 className="text-lg font-bold">Live orders</h1>
        <div className="flex items-center gap-1">
          <Button variant="ghost" size="icon" onClick={toggleTheme} aria-label="Toggle theme"><Moon className="h-5 w-5" /></Button>
          <Button variant="ghost" size="icon" onClick={logout} aria-label="Log out"><LogOut className="h-5 w-5" /></Button>
        </div>
      </header>

      <main className="grid gap-4 p-4 md:grid-cols-3 md:p-6">
        {COLUMNS.map((col) => {
          const colOrders = list.filter((o) => col.statuses.includes(o.status));
          return (
            <section key={col.title} className="space-y-3 rounded-xl bg-muted p-3">
              <h2 className="flex items-center justify-between font-semibold">
                {col.title} <Badge tone={col.tone}>{colOrders.length}</Badge>
              </h2>
              {colOrders.length === 0 && <p className="py-6 text-center text-sm text-muted-foreground">No orders</p>}
              {colOrders.map((o) => (
                <Card key={o.orderId} className="space-y-1 p-4">
                  <div className="flex items-center justify-between">
                    <span className="font-mono text-sm">#{o.orderId.slice(0, 8)}</span>
                    <Badge tone={col.tone}>{o.status}</Badge>
                  </div>
                  <p className="text-sm text-muted-foreground">{o.items.length} item(s)</p>
                  <p className="font-semibold">{formatPrice(o.totalAmount)}</p>
                </Card>
              ))}
            </section>
          );
        })}
      </main>
    </div>
  );
}
