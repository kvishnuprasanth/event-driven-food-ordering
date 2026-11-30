import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { MapPin, Search, Store as StoreIcon } from 'lucide-react';
import { storeApi } from '@food-ordering/api-client';
import { Card, Input, Skeleton } from '@food-ordering/ui';

export default function HomePage() {
  const [query, setQuery] = useState('');
  const { data: stores = [], isLoading, isError } = useQuery({
    queryKey: ['stores'],
    queryFn: () => storeApi.list().then((r) => r.data),
  });

  const filtered = useMemo(
    () => stores.filter((s) => s.name.toLowerCase().includes(query.trim().toLowerCase())),
    [stores, query],
  );

  return (
    <div className="space-y-6">
      <section className="rounded-2xl bg-gradient-to-br from-primary to-orange-400 p-6 text-primary-foreground md:p-10">
        <h1 className="text-3xl font-bold md:text-4xl">What are you craving today?</h1>
        <div className="relative mt-5 max-w-lg">
          <Search className="absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
          <Input
            placeholder="Search restaurants"
            className="h-12 border-0 pl-9 text-foreground"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
        </div>
      </section>

      <h2 className="text-xl font-bold">Restaurants near you</h2>

      {isError && <p className="text-danger">Couldn't load restaurants. Is the backend running?</p>}

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {isLoading &&
          Array.from({ length: 6 }, (_, i) => <Skeleton key={i} className="h-44 rounded-xl" />)}

        {filtered.map((store) => (
          <Link key={store.id} to={`/stores/${store.id}`}>
            <Card className="overflow-hidden transition hover:-translate-y-0.5 hover:shadow-md">
              <div className="grid h-28 place-items-center bg-muted">
                <StoreIcon className="h-10 w-10 text-primary/60" />
              </div>
              <div className="p-4">
                <h3 className="font-semibold">{store.name}</h3>
                <p className="mt-1 flex items-center gap-1 text-sm text-muted-foreground">
                  <MapPin className="h-3.5 w-3.5" /> {store.address}
                </p>
              </div>
            </Card>
          </Link>
        ))}
      </div>

      {!isLoading && !isError && filtered.length === 0 && (
        <p className="text-muted-foreground">No restaurants match “{query}”.</p>
      )}
    </div>
  );
}
