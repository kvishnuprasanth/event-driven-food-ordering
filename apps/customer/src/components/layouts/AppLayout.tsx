import { Link, NavLink, Outlet } from 'react-router-dom';
import { Moon, ShoppingBag, LogOut, UtensilsCrossed } from 'lucide-react';
import { Button, cn } from '@food-ordering/ui';
import { useAuthStore } from '@/store/auth.store';
import { selectCartCount, useCartStore } from '@/store/cart.store';
import { toggleTheme } from '@/lib/theme';

export default function AppLayout() {
  const logout = useAuthStore((s) => s.logout);
  const count = useCartStore(selectCartCount);

  return (
    <div className="min-h-screen">
      <header className="sticky top-0 z-20 border-b bg-background/90 backdrop-blur">
        <div className="container flex h-16 items-center justify-between">
          <Link to="/" className="flex items-center gap-2 text-lg font-bold">
            <UtensilsCrossed className="h-6 w-6 text-primary" />
            Food Ordering
          </Link>
          <nav className="flex items-center gap-1">
            <NavLink
              to="/cart"
              className={({ isActive }) =>
                cn('relative rounded-lg p-2 hover:bg-muted', isActive && 'text-primary')
              }
              aria-label="Cart"
            >
              <ShoppingBag className="h-5 w-5" />
              {count > 0 && (
                <span className="absolute -right-0.5 -top-0.5 grid h-5 min-w-5 place-items-center rounded-full bg-primary px-1 text-[10px] font-bold text-primary-foreground">
                  {count}
                </span>
              )}
            </NavLink>
            <Button variant="ghost" size="icon" onClick={toggleTheme} aria-label="Toggle theme">
              <Moon className="h-5 w-5" />
            </Button>
            <Button variant="ghost" size="icon" onClick={logout} aria-label="Log out">
              <LogOut className="h-5 w-5" />
            </Button>
          </nav>
        </div>
      </header>
      <main className="container py-6">
        <Outlet />
      </main>
    </div>
  );
}
