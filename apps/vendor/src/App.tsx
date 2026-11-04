import { useAuthStore } from '@/store/auth.store';
import LoginPage from '@/pages/LoginPage';
import OrdersBoardPage from '@/pages/OrdersBoardPage';

// Two screens only, so no router: show the board once a vendor is signed in
export default function App() {
  const user = useAuthStore((s) => s.user);
  return user?.role === 'VENDOR' ? <OrdersBoardPage /> : <LoginPage />;
}
