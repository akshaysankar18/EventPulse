import React, { useEffect, useState } from 'react';
import { Link, Navigate, useLocation, useNavigate, useSearchParams } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { LogIn, User as UserIcon, Briefcase } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { UserRole } from '../../types';
import { Card } from '../../components/ui/Card';
import { Input } from '../../components/ui/Input';
import { Button } from '../../components/ui/Button';
import { GoogleAuthButton } from '../../components/auth/GoogleAuthButton';
import { extractErrorMessage } from '../../utils/formatters';

const schema = z.object({
  email: z.string().email('Enter a valid email address'),
  password: z.string().min(1, 'Password is required'),
});

type FormValues = z.infer<typeof schema>;

export const LoginPage: React.FC = () => {
  const { user: currentUser, login } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const [searchParams] = useSearchParams();

  const paramRole: UserRole =
    searchParams.get('role')?.toUpperCase() === 'ORGANIZER' ? 'ORGANIZER' : 'PARTICIPANT';
  const [loginMode, setLoginMode] = useState<UserRole>(paramRole);
  const [submitting, setSubmitting] = useState(false);
  const [authError, setAuthError] = useState<string | null>(null);

  useEffect(() => {
    setLoginMode(paramRole);
  }, [paramRole]);

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
  });

  if (currentUser) {
    const target = currentUser.role === 'ORGANIZER' ? '/organizer' : '/dashboard';
    return <Navigate to={target} replace />;
  }

  const from = (location.state as { from?: string } | null)?.from;

  const resolveRedirectPath = (role: UserRole): string => {
    if (role === 'ORGANIZER') {
      if (from && from.startsWith('/organizer')) {
        return from;
      }
      return '/organizer';
    }
    if (from && !from.startsWith('/organizer')) {
      return from;
    }
    return '/dashboard';
  };

  const onSubmit = async (values: FormValues) => {
    setSubmitting(true);
    setAuthError(null);
    try {
      const authenticatedUser = await login(
        values.email,
        values.password,
        loginMode === 'ORGANIZER' ? 'ORGANIZER' : undefined
      );
      const role = authenticatedUser.role;

      showToast({
        type: 'success',
        title: `Welcome back, ${authenticatedUser.fullName}`,
        description:
          role === 'ORGANIZER'
            ? 'Signed in to Organizer Console.'
            : 'Signed in to Participant Portal.',
      });

      navigate(resolveRedirectPath(role), { replace: true });
    } catch (err) {
      const msg = extractErrorMessage(err, 'Invalid email or password.');
      setAuthError(msg);
      showToast({
        type: 'error',
        title: 'Sign in failed',
        description: msg,
      });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="mx-auto flex min-h-[calc(100vh-14rem)] max-w-md items-center px-4 py-12">
      <Card className="w-full p-6 sm:p-8">
        <div className="mb-5">
          <h1 className="text-2xl font-bold tracking-tight text-[#0F172A]">Sign in to EventPulse</h1>
          <p className="mt-1 text-sm text-[#64748B]">
            {loginMode === 'ORGANIZER'
              ? 'Sign in to create events, manage attendees, and run QR check-ins.'
              : 'Access your event registrations, waitlist status, and QR tickets.'}
          </p>
        </div>

        {/* Role Selector (uses unified /api/auth/login endpoint) */}
        <div className="mb-5 grid grid-cols-2 gap-1.5 rounded-xl bg-slate-100 p-1">
          <button
            type="button"
            onClick={() => {
              setLoginMode('PARTICIPANT');
              setAuthError(null);
            }}
            className={`flex items-center justify-center gap-2 rounded-lg py-2 text-xs font-semibold transition-all ${
              loginMode === 'PARTICIPANT'
                ? 'bg-white text-[#0F172A] shadow-sm'
                : 'text-[#64748B] hover:text-[#0F172A]'
            }`}
          >
            <UserIcon className="h-3.5 w-3.5" />
            Participant Login
          </button>
          <button
            type="button"
            onClick={() => {
              setLoginMode('ORGANIZER');
              setAuthError(null);
            }}
            className={`flex items-center justify-center gap-2 rounded-lg py-2 text-xs font-semibold transition-all ${
              loginMode === 'ORGANIZER'
                ? 'bg-white text-[#635BFF] shadow-sm'
                : 'text-[#64748B] hover:text-[#0F172A]'
            }`}
          >
            <Briefcase className="h-3.5 w-3.5" />
            Organizer Login
          </button>
        </div>

        {authError && (
          <div className="mb-4 rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-xs text-red-700 leading-relaxed">
            {authError}
          </div>
        )}

        <div className="mb-5">
          <GoogleAuthButton
            mode="LOGIN"
            role={loginMode}
            from={from}
            label={loginMode === 'ORGANIZER' ? 'Continue with Google as Organizer' : 'Continue with Google'}
            disabled={submitting}
          />
          <div className="relative my-5">
            <div className="absolute inset-0 flex items-center">
              <div className="w-full border-t border-slate-200" />
            </div>
            <div className="relative flex justify-center text-xs">
              <span className="bg-white px-3 font-medium text-[#64748B]">or continue with email</span>
            </div>
          </div>
        </div>

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <Input
            label="Email Address"
            type="email"
            placeholder={loginMode === 'ORGANIZER' ? 'organizer@club.edu' : 'you@example.com'}
            {...register('email')}
            error={errors.email?.message}
          />
          <Input
            label="Password"
            type="password"
            placeholder="••••••••"
            {...register('password')}
            error={errors.password?.message}
          />
          <Button type="submit" className="w-full" size="lg" loading={submitting} icon={<LogIn className="h-4 w-4" />}>
            {loginMode === 'ORGANIZER' ? 'Sign In as Organizer' : 'Sign In'}
          </Button>
        </form>

        <p className="mt-6 text-center text-xs text-[#64748B]">
          {loginMode === 'ORGANIZER' ? (
            <>
              Want to host events?{' '}
              <Link to="/register?role=ORGANIZER" className="font-semibold text-[#635BFF] hover:underline">
                Create an organizer account
              </Link>
            </>
          ) : (
            <>
              New to EventPulse?{' '}
              <Link to="/register" className="font-semibold text-[#635BFF] hover:underline">
                Create an account
              </Link>
            </>
          )}
        </p>
      </Card>
    </div>
  );
};
