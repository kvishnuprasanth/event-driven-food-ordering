import { Link } from 'react-router-dom';
import { Button } from '@food-ordering/ui';

export default function NotFoundPage() {
  return (
    <div className="flex min-h-screen flex-col items-center justify-center gap-4 text-center">
      <p className="text-6xl font-bold text-primary">404</p>
      <h1 className="text-xl font-semibold">This page went out for delivery</h1>
      <Link to="/"><Button>Go home</Button></Link>
    </div>
  );
}
