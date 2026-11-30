// Loads Razorpay Checkout on demand and resolves once the user completes or closes it.
// Payment confirmation is NOT trusted from the browser — the backend confirms via webhook.

interface RazorpayOptions {
  key: string;
  order_id: string;
  amount: number;
  currency: string;
  name: string;
  notes: Record<string, string>;
  theme: { color: string };
  handler: () => void;
  modal: { ondismiss: () => void };
}

declare global {
  interface Window {
    Razorpay?: new (opts: RazorpayOptions) => { open: () => void };
  }
}

const SCRIPT = 'https://checkout.razorpay.com/v1/checkout.js';

function loadScript(): Promise<void> {
  if (window.Razorpay) return Promise.resolve();
  return new Promise((resolve, reject) => {
    const s = document.createElement('script');
    s.src = SCRIPT;
    s.onload = () => resolve();
    s.onerror = () => reject(new Error('Failed to load Razorpay'));
    document.body.appendChild(s);
  });
}

export async function openRazorpay(opts: {
  gatewayOrderId: string;
  amount: number;
  currency: string;
  paymentKey: string;
}): Promise<'completed' | 'dismissed'> {
  const key = import.meta.env.VITE_RAZORPAY_KEY_ID;
  if (!key) throw new Error('VITE_RAZORPAY_KEY_ID is not set');
  await loadScript();

  return new Promise((resolve) => {
    new window.Razorpay!({
      key,
      order_id: opts.gatewayOrderId,
      amount: opts.amount,
      currency: opts.currency,
      name: 'Food Ordering',
      notes: { paymentKey: opts.paymentKey },
      theme: { color: '#F97316' },
      handler: () => resolve('completed'),
      modal: { ondismiss: () => resolve('dismissed') },
    }).open();
  });
}
