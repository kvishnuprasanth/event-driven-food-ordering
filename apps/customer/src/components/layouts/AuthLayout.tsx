import { Outlet } from 'react-router-dom';
import { UtensilsCrossed } from 'lucide-react';

export default function AuthLayout() {
  return (
    <div className="grid min-h-screen md:grid-cols-2">
      <div className="hidden flex-col justify-between bg-primary p-10 text-primary-foreground md:flex">
        <div className="flex items-center gap-2 text-xl font-bold">
          <UtensilsCrossed className="h-7 w-7" /> Food Ordering
        </div>
        <div>
          <h1 className="text-4xl font-bold leading-tight">Hot food, delivered fast.</h1>
          <p className="mt-3 text-lg opacity-90">Order from the best kitchens near you.</p>
        </div>
        <p className="text-sm opacity-75">© Food Ordering</p>
      </div>
      <div className="flex items-center justify-center px-4 py-10">
        <div className="w-full max-w-sm">
          <Outlet />
        </div>
      </div>
    </div>
  );
}
