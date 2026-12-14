import React, { useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Save } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { authService } from '../../services/authService';
import { Card } from '../../components/ui/Card';
import { Input, Textarea } from '../../components/ui/Input';
import { Button } from '../../components/ui/Button';
import { Badge } from '../../components/ui/Badge';
import { extractErrorMessage, formatDateShort } from '../../utils/formatters';

const schema = z.object({
  fullName: z.string().min(2, 'Full name must be at least 2 characters').max(120),
  organization: z.string().max(150).optional(),
  phone: z.string().max(40).optional(),
  bio: z.string().max(500).optional(),
});

type FormValues = z.infer<typeof schema>;

export const ProfilePage: React.FC = () => {
  const { user, setUser } = useAuth();
  const { showToast } = useToast();
  const [saving, setSaving] = useState(false);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
  });

  useEffect(() => {
    if (user) {
      reset({
        fullName: user.fullName,
        organization: user.organization || '',
        phone: user.phone || '',
        bio: user.bio || '',
      });
    }
  }, [user, reset]);

  const onSubmit = async (values: FormValues) => {
    setSaving(true);
    try {
      const updated = await authService.updateProfile(values);
      setUser(updated);
      showToast({ type: 'success', title: 'Profile updated successfully' });
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Update failed',
        description: extractErrorMessage(err),
      });
    } finally {
      setSaving(false);
    }
  };

  if (!user) return null;

  return (
    <div className="max-w-2xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-[#0F172A]">Profile Settings</h1>
        <p className="mt-1 text-sm text-[#64748B]">Manage your account details used across EventPulse registrations.</p>
      </div>

      <Card className="p-6">
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-100 pb-5 mb-5">
          <div className="flex items-center gap-3.5">
            <div className="flex h-12 w-12 items-center justify-center rounded-full bg-[#635BFF] text-lg font-bold text-white">
              {user.fullName.charAt(0).toUpperCase()}
            </div>
            <div>
              <h2 className="text-base font-semibold text-[#0F172A]">{user.fullName}</h2>
              <p className="text-xs text-[#64748B]">{user.email}</p>
            </div>
          </div>
          <div className="flex items-center gap-2">
            <Badge variant={user.role === 'ORGANIZER' ? 'accent' : 'success'}>{user.role}</Badge>
            <span className="text-xs text-[#64748B]">Member since {formatDateShort(user.createdAt)}</span>
          </div>
        </div>

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <Input
            label="Full Name"
            {...register('fullName')}
            error={errors.fullName?.message}
          />
          <Input
            label="Email Address"
            value={user.email}
            disabled
            className="bg-slate-50 text-slate-500 cursor-not-allowed"
            hint="Email address cannot be changed."
          />
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <Input
              label="Organization / College"
              placeholder="Department of Computer Science"
              {...register('organization')}
              error={errors.organization?.message}
            />
            <Input
              label="Phone Number"
              placeholder="+1 (555) 123-4567"
              {...register('phone')}
              error={errors.phone?.message}
            />
          </div>
          <Textarea
            label="Short Bio"
            rows={3}
            placeholder="Tell organizers about your interests or technical background..."
            {...register('bio')}
            error={errors.bio?.message}
          />
          <div className="flex justify-end pt-2">
            <Button type="submit" loading={saving} icon={<Save className="h-4 w-4" />}>
              Save Changes
            </Button>
          </div>
        </form>
      </Card>
    </div>
  );
};
