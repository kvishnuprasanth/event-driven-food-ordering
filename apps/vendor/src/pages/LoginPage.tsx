import { useState, type FormEvent } from 'react';
import { useMutation } from '@tanstack/react-query';
import { Store } from 'lucide-react';
import { authApi } from '@food-ordering/api-client';
import { Button, Card, Input, Label } from '@food-ordering/ui';
import { useAuthStore } from '@/store/auth.store';
import { errorMessage } from '@/lib/errors';

export default function LoginPage() {
  const setSession = useAuthStore((s) => s.setSession);
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [roleError, setRoleError] = useState(false);

  const login = useMutation({
    mutationFn: () => authApi.login({ email, password }),
    onSuccess: ({ data }) => {
      setRoleError(data.role !== 'VENDOR');
      if (data.role === 'VENDOR') setSession(data);
    },
  });

  const onSubmit = (e: FormEvent) => {
    e.preventDefault();
    login.mutate();
  };

  return (
    <div className="grid min-h-screen place-items-center bg-muted px-4">
      <Card className="w-full max-w-sm p-6">
        <form onSubmit={onSubmit} className="space-y-4">
          <div className="flex items-center gap-2 text-xl font-bold">
            <Store className="h-6 w-6 text-primary" /> Food Ordering Partner
          </div>
          <div className="space-y-2">
            <Label htmlFor="email">Email</Label>
            <Input id="email" type="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
          </div>
          <div className="space-y-2">
            <Label htmlFor="password">Password</Label>
            <Input id="password" type="password" required value={password} onChange={(e) => setPassword(e.target.value)} />
          </div>
          {login.isError && <p className="text-sm text-danger">{errorMessage(login.error, 'Invalid credentials')}</p>}
          {roleError && <p className="text-sm text-danger">This account is not a restaurant partner.</p>}
          <Button type="submit" className="w-full" disabled={login.isPending}>Log in</Button>
        </form>
      </Card>
    </div>
  );
}
