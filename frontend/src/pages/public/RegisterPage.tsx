import React, { useEffect, useState } from 'react';
import { Link, Navigate, useNavigate, useSearchParams } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { UserPlus, User as UserIcon, Briefcase } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { UserRole } from '../../types';
import { Card } from '../../components/ui/Card';
import { Input } from '../../components/ui/Input';
import { Button } from '../../components/ui/Button';
import { GoogleAuthButton } from '../../components/auth/GoogleAuthButton';
import { extractErrorMessage } from '../../utils/formatters';

const schema = z
  .object({
    role: z.enum(['PARTICIPANT', 'ORGANIZER']),
    fullName: z.string().min(2, 'Full name must be at least 2 characters').max(120),
    email: z.string().email('Enter a valid email address'),
    organization: z.string().max(150).optional(),
    password: z.string().min(8, 'Password must be at least 8 characters').max(100),
    confirmPassword: z.string(),
  })
  .refine((data) => data.password === data.confirmPassword, {
    message: 'Passwords do not match',
    path: ['confirmPassword'],
  })
  .refine(
    (data) => data.role !== 'ORGANIZER' || (data.organization && data.organization.trim().length >= 2),
    {
      message: 'Organization name is required for organizer accounts',
      path: ['organization'],
    }
  );

type FormValues = z.infer<typeof schema>;

export const RegisterPage: React.FC = () => {
  const { user: currentUser, register: registerAccount } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();

  const paramRole: UserRole =
    searchParams.get('role')?.toUpperCase() === 'ORGANIZER' ? 'ORGANIZER' : 'PARTICIPANT';
  const [submitting, setSubmitting] = useState(false);

  const {
    register,
    handleSubmit,
    setValue,
    watch,
    formState: { errors },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      role: paramRole,
      fullName: '',
      email: '',
      organization: '',
      password: '',
      confirmPassword: '',
    },
  });

  useEffect(() => {
    setValue('role', paramRole);
  }, [paramRole, setValue]);

  if (currentUser) {
    const target = currentUser.role === 'ORGANIZER' ? '/organizer' : '/dashboard';
    return <Navigate to={target} replace />;
  }

  const selectedRole = watch('role');

  const onSubmit = async (values: FormValues) => {
    setSubmitting(true);
    try {
      const user = await registerAccount({
        fullName: values.fullName,
        email: values.email,
        password: values.password,
        organization: values.organization,
        role: values.role,
      });
      showToast({
        type: 'success',
        title: user.role === 'ORGANIZER' ? 'Organizer account created' : 'Account created',
        description: `Welcome to EventPulse, ${user.fullName}!`,
      });
      navigate(user.role === 'ORGANIZER' ? '/organizer' : '/dashboard', { replace: true });
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Registration failed',
        description: extractErrorMessage(err),
      });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="mx-auto flex min-h-[calc(100vh-14rem)] max-w-md items-center px-4 py-12">
      <Card className="w-full p-6 sm:p-8">
        <div className="mb-5">
          <h1 className="text-2xl font-bold tracking-tight text-[#0F172A]">Create your account</h1>
          <p className="mt-1 text-sm text-[#64748B]">
            {selectedRole === 'ORGANIZER'
              ? 'Register your organization to publish events, manage rosters, and scan QR passes.'
              : 'Join events, register teams, and access instant QR tickets.'}
          </p>
        </div>

        {/* Role Selector */}
        <div className="mb-5 grid grid-cols-2 gap-1.5 rounded-xl bg-slate-100 p-1">
          <button
            type="button"
            onClick={() => setValue('role', 'PARTICIPANT', { shouldValidate: true })}
            className={`flex items-center justify-center gap-2 rounded-lg py-2 text-xs font-semibold transition-all ${
              selectedRole === 'PARTICIPANT'
                ? 'bg-white text-[#0F172A] shadow-sm'
                : 'text-[#64748B] hover:text-[#0F172A]'
            }`}
          >
            <UserIcon className="h-3.5 w-3.5" />
            Participant
          </button>
          <button
            type="button"
            onClick={() => setValue('role', 'ORGANIZER', { shouldValidate: true })}
            className={`flex items-center justify-center gap-2 rounded-lg py-2 text-xs font-semibold transition-all ${
              selectedRole === 'ORGANIZER'
                ? 'bg-white text-[#635BFF] shadow-sm'
                : 'text-[#64748B] hover:text-[#0F172A]'
            }`}
          >
            <Briefcase className="h-3.5 w-3.5" />
            Organizer
          </button>
        </div>

        <div className="mb-5">
          <GoogleAuthButton
            mode="REGISTER"
            role={selectedRole}
            organization={watch('organization')}
            label={
              selectedRole === 'ORGANIZER'
                ? 'Continue with Google as Organizer'
                : 'Continue with Google'
            }
            disabled={submitting}
          />
          <div className="relative my-5">
            <div className="absolute inset-0 flex items-center">
              <div className="w-full border-t border-slate-200" />
            </div>
            <div className="relative flex justify-center text-xs">
              <span className="bg-white px-3 font-medium text-[#64748B]">or register with email</span>
            </div>
          </div>
        </div>

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <input type="hidden" {...register('role')} />
          <Input
            label="Full Name"
            placeholder={selectedRole === 'ORGANIZER' ? 'Aarav Mehta' : 'Priya Nair'}
            {...register('fullName')}
            error={errors.fullName?.message}
          />
          <Input
            label="Email Address"
            type="email"
            placeholder={selectedRole === 'ORGANIZER' ? 'lead@techclub.edu' : 'priya@college.edu'}
            {...register('email')}
            error={errors.email?.message}
          />
          <Input
            label={
              selectedRole === 'ORGANIZER'
                ? 'Organization / Club Name'
                : 'College / Organization (Optional)'
            }
            placeholder={
              selectedRole === 'ORGANIZER'
                ? 'ACM Student Chapter & Tech Guild'
                : 'Department of Computer Science'
            }
            {...register('organization')}
            error={errors.organization?.message}
          />
          <Input
            label="Password"
            type="password"
            placeholder="Minimum 8 characters"
            {...register('password')}
            error={errors.password?.message}
          />
          <Input
            label="Confirm Password"
            type="password"
            placeholder="Re-enter password"
            {...register('confirmPassword')}
            error={errors.confirmPassword?.message}
          />
          <Button type="submit" className="w-full" size="lg" loading={submitting} icon={<UserPlus className="h-4 w-4" />}>
            {selectedRole === 'ORGANIZER' ? 'Create Organizer Account' : 'Create Participant Account'}
          </Button>
        </form>

        <p className="mt-6 text-center text-xs text-[#64748B]">
          Already have an account?{' '}
          <Link
            to={selectedRole === 'ORGANIZER' ? '/login?role=ORGANIZER' : '/login'}
            className="font-semibold text-[#635BFF] hover:underline"
          >
            Sign in
          </Link>
        </p>
      </Card>
    </div>
  );
};
