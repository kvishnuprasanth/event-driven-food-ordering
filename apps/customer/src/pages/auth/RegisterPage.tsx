import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useMutation } from '@tanstack/react-query';
import { authApi } from '@food-ordering/api-client';
import type { RegisterRequest } from '@food-ordering/types';
import { Button, Input, Label } from '@food-ordering/ui';
import { useAuthStore } from '@/store/auth.store';
import { errorMessage } from '@/lib/errors';

const fields = [
  { name: 'fullName', label: 'Full name', type: 'text', required: true },
  { name: 'email', label: 'Email', type: 'email', required: true },
  { name: 'phone', label: 'Phone', type: 'tel', required: false },
  { name: 'password', label: 'Password (min 6 chars)', type: 'password', required: true },
] as const;

export default function RegisterPage() {
  const navigate = useNavigate();
  const setSession = useAuthStore((s) => s.setSession);
  const [form, setForm] = useState<RegisterRequest>({ fullName: '', email: '', phone: '', password: '' });

  const register = useMutation({
    mutationFn: () => authApi.register({ ...form, role: 'CUSTOMER' }),
    onSuccess: ({ data }) => {
      setSession(data);
      navigate('/', { replace: true });
    },
  });

  const onSubmit = (e: FormEvent) => {
    e.preventDefault();
    register.mutate();
  };

  return (
    <form onSubmit={onSubmit} className="space-y-5">
      <div>
        <h2 className="text-2xl font-bold">Create your account</h2>
        <p className="text-sm text-muted-foreground">It takes less than a minute.</p>
      </div>
      {fields.map((f) => (
        <div key={f.name} className="space-y-2">
          <Label htmlFor={f.name}>{f.label}</Label>
          <Input
            id={f.name}
            type={f.type}
            required={f.required}
            minLength={f.name === 'password' ? 6 : undefined}
            value={form[f.name] ?? ''}
            onChange={(e) => setForm({ ...form, [f.name]: e.target.value })}
          />
        </div>
      ))}
      {register.isError && <p className="text-sm text-danger">{errorMessage(register.error)}</p>}
      <Button type="submit" className="w-full" size="lg" disabled={register.isPending}>
        {register.isPending ? 'Creating…' : 'Sign up'}
      </Button>
      <p className="text-center text-sm text-muted-foreground">
        Already have an account? <Link to="/login" className="font-semibold text-primary">Log in</Link>
      </p>
    </form>
  );
}
