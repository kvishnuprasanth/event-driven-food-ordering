import { lazy, Suspense, type ReactNode } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { Skeleton } from '@food-ordering/ui';
import { useAuthStore } from '@/store/auth.store';
import { initTheme } from '@/lib/theme';
import AppLayout from '@/components/layouts/AppLayout';
import AuthLayout from '@/components/layouts/AuthLayout';

const LoginPage         = lazy(() => import('@/pages/auth/LoginPage'));
const RegisterPage      = lazy(() => import('@/pages/auth/RegisterPage'));
const HomePage          = lazy(() => import('@/pages/home/HomePage'));
const StoreDetailPage   = lazy(() => import('@/pages/store/StoreDetailPage'));
const CartPage          = lazy(() => import('@/pages/cart/CartPage'));
const CheckoutPage      = lazy(() => import('@/pages/checkout/CheckoutPage'));
const OrderTrackingPage = lazy(() => import('@/pages/orders/OrderTrackingPage'));
const NotFoundPage      = lazy(() => import('@/pages/error/NotFoundPage'));

initTheme();

function ProtectedRoute({ children }: { children: ReactNode }) {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  return isAuthenticated ? <>{children}</> : <Navigate to="/login" replace />;
}

function GuestRoute({ children }: { children: ReactNode }) {
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated);
  return isAuthenticated ? <Navigate to="/" replace /> : <>{children}</>;
}

const PageLoader = () => (
  <div className="flex h-screen items-center justify-center">
    <Skeleton className="h-12 w-48" />
  </div>
);

export default function App() {
  return (
    <BrowserRouter>
      <Suspense fallback={<PageLoader />}>
        <Routes>
          <Route element={<GuestRoute><AuthLayout /></GuestRoute>}>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/register" element={<RegisterPage />} />
          </Route>
          <Route element={<ProtectedRoute><AppLayout /></ProtectedRoute>}>
            <Route path="/" element={<HomePage />} />
            <Route path="/stores/:storeId" element={<StoreDetailPage />} />
            <Route path="/cart" element={<CartPage />} />
            <Route path="/checkout" element={<CheckoutPage />} />
            <Route path="/orders/:orderId" element={<OrderTrackingPage />} />
          </Route>
          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </Suspense>
    </BrowserRouter>
  );
}
