import React, { useEffect, useState } from 'react';
import { useForm, useFieldArray } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { Plus, Trash2, Users, User as UserIcon, AlertTriangle } from 'lucide-react';
import { EventItem, Registration } from '../../types';
import { Modal } from '../ui/Modal';
import { Button } from '../ui/Button';
import { Input } from '../ui/Input';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { registrationService } from '../../services/registrationService';
import { extractErrorMessage } from '../../utils/formatters';

interface RegistrationModalProps {
  open: boolean;
  onClose: () => void;
  event: EventItem;
  onSuccess: (reg: Registration) => void;
}

const individualSchema = z.object({
  attendeeName: z.string().min(2, 'Full name is required'),
  attendeeEmail: z.string().email('Valid email is required'),
});

export const RegistrationModal: React.FC<RegistrationModalProps> = ({
  open,
  onClose,
  event,
  onSuccess,
}) => {
  const { user } = useAuth();
  const { showToast } = useToast();

  const defaultMode: 'INDIVIDUAL' | 'TEAM' = event.allowIndividual ? 'INDIVIDUAL' : 'TEAM';
  const [mode, setMode] = useState<'INDIVIDUAL' | 'TEAM'>(defaultMode);
  const [submitting, setSubmitting] = useState(false);

  const teamSchema = z.object({
    teamName: z.string().min(2, 'Team name must be at least 2 characters').max(120),
    members: z
      .array(
        z.object({
          fullName: z.string().min(2, 'Member name is required'),
          email: z.string().email('Valid member email is required'),
        })
      )
      .min(event.minTeamSize, `Minimum team size is ${event.minTeamSize} members`)
      .max(event.maxTeamSize, `Maximum team size is ${event.maxTeamSize} members`),
  });

  const indForm = useForm<z.infer<typeof individualSchema>>({
    resolver: zodResolver(individualSchema),
    defaultValues: {
      attendeeName: user?.fullName || '',
      attendeeEmail: user?.email || '',
    },
  });

  const teamForm = useForm<z.infer<typeof teamSchema>>({
    resolver: zodResolver(teamSchema),
    defaultValues: {
      teamName: '',
      members: Array.from({ length: event.minTeamSize }, (_, i) => ({
        fullName: i === 0 ? user?.fullName || '' : '',
        email: i === 0 ? user?.email || '' : '',
      })),
    },
  });

  const { fields, append, remove } = useFieldArray({
    control: teamForm.control,
    name: 'members',
  });

  useEffect(() => {
    if (open) {
      setMode(event.allowIndividual ? 'INDIVIDUAL' : 'TEAM');
      indForm.reset({
        attendeeName: user?.fullName || '',
        attendeeEmail: user?.email || '',
      });
      teamForm.reset({
        teamName: '',
        members: Array.from({ length: event.minTeamSize }, (_, i) => ({
          fullName: i === 0 ? user?.fullName || '' : '',
          email: i === 0 ? user?.email || '' : '',
        })),
      });
    }
  }, [open, event, user]);

  const seatsNeeded = mode === 'INDIVIDUAL' ? 1 : fields.length;
  const requiresWaitlist = event.availableSeats < seatsNeeded || event.waitlistedCount > 0;

  const handleIndividualSubmit = async (values: z.infer<typeof individualSchema>) => {
    setSubmitting(true);
    try {
      const reg = await registrationService.registerIndividual({
        eventId: event.id,
        attendeeName: values.attendeeName,
        attendeeEmail: values.attendeeEmail,
        joinWaitlist: requiresWaitlist,
      });
      showToast({
        type: reg.status === 'REGISTERED' ? 'success' : 'warning',
        title: reg.status === 'REGISTERED' ? 'Registration Confirmed' : 'Added to Waitlist',
        description:
          reg.status === 'REGISTERED'
            ? 'Your digital QR ticket has been generated.'
            : `You are #${reg.waitlistPosition} in the waitlist queue.`,
      });
      onSuccess(reg);
      onClose();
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

  const handleTeamSubmit = async (values: z.infer<typeof teamSchema>) => {
    setSubmitting(true);
    try {
      const reg = await registrationService.registerTeam({
        eventId: event.id,
        teamName: values.teamName,
        members: values.members,
        joinWaitlist: requiresWaitlist,
      });
      showToast({
        type: reg.status === 'REGISTERED' ? 'success' : 'warning',
        title: reg.status === 'REGISTERED' ? 'Team Registered' : 'Team Added to Waitlist',
        description:
          reg.status === 'REGISTERED'
            ? `${values.members.length} individual QR tickets are ready in My Tickets.`
            : `Team "${values.teamName}" is #${reg.waitlistPosition} in the waitlist.`,
      });
      onSuccess(reg);
      onClose();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Team registration failed',
        description: extractErrorMessage(err),
      });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={`Register for ${event.name}`}
      subtitle={`${event.availableSeats} of ${event.maxParticipants} seats currently available`}
      maxWidthClass="max-w-xl"
    >
      {event.allowIndividual && event.allowTeam && (
        <div className="mb-5 grid grid-cols-2 gap-2 rounded-xl bg-slate-100 p-1">
          <button
            type="button"
            onClick={() => setMode('INDIVIDUAL')}
            className={`flex items-center justify-center gap-2 rounded-lg py-2 text-xs font-semibold transition-all ${
              mode === 'INDIVIDUAL' ? 'bg-white text-[#0F172A] shadow-sm' : 'text-[#64748B] hover:text-[#0F172A]'
            }`}
          >
            <UserIcon className="h-3.5 w-3.5" />
            Individual (1 seat)
          </button>
          <button
            type="button"
            onClick={() => setMode('TEAM')}
            className={`flex items-center justify-center gap-2 rounded-lg py-2 text-xs font-semibold transition-all ${
              mode === 'TEAM' ? 'bg-white text-[#0F172A] shadow-sm' : 'text-[#64748B] hover:text-[#0F172A]'
            }`}
          >
            <Users className="h-3.5 w-3.5" />
            Team ({event.minTeamSize}-{event.maxTeamSize} seats)
          </button>
        </div>
      )}

      {requiresWaitlist && (
        <div className="mb-4 flex items-start gap-2.5 rounded-xl border border-amber-200 bg-amber-50 p-3 text-xs text-amber-800">
          <AlertTriangle className="h-4 w-4 shrink-0 mt-0.5 text-[#F59E0B]" />
          <div>
            <p className="font-semibold">Waitlist Mode Active</p>
            <p className="mt-0.5 leading-relaxed">
              This registration requires {seatsNeeded} seat(s), and {event.availableSeats} seat(s) are open
              {event.waitlistedCount > 0 ? ` with ${event.waitlistedCount} seat(s) already waiting` : ''}.
              Submitting will place you in the FIFO waitlist and promote you automatically if capacity opens.
            </p>
          </div>
        </div>
      )}

      {mode === 'INDIVIDUAL' ? (
        <form onSubmit={indForm.handleSubmit(handleIndividualSubmit)} className="space-y-4">
          <Input
            label="Participant Full Name"
            {...indForm.register('attendeeName')}
            error={indForm.formState.errors.attendeeName?.message}
          />
          <Input
            label="Participant Email"
            type="email"
            {...indForm.register('attendeeEmail')}
            error={indForm.formState.errors.attendeeEmail?.message}
          />
          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={onClose}>
              Cancel
            </Button>
            <Button type="submit" loading={submitting}>
              {requiresWaitlist ? 'Join Waitlist' : 'Confirm Registration'}
            </Button>
          </div>
        </form>
      ) : (
        <form onSubmit={teamForm.handleSubmit(handleTeamSubmit)} className="space-y-4">
          <Input
            label="Team Name"
            placeholder="e.g. Quantum Builders"
            {...teamForm.register('teamName')}
            error={teamForm.formState.errors.teamName?.message}
          />

          <div className="space-y-3">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-[#0F172A]">
                Team Members ({fields.length} / {event.maxTeamSize} max, {event.minTeamSize} min)
              </span>
              {fields.length < event.maxTeamSize && (
                <Button
                  type="button"
                  variant="outline"
                  size="sm"
                  icon={<Plus className="h-3.5 w-3.5" />}
                  onClick={() => append({ fullName: '', email: '' })}
                >
                  Add Member
                </Button>
              )}
            </div>

            {teamForm.formState.errors.members?.message && (
              <p className="text-xs text-[#EF4444]">{teamForm.formState.errors.members.message}</p>
            )}

            <div className="space-y-3 max-h-64 overflow-y-auto pr-1">
              {fields.map((field, index) => (
                <div key={field.id} className="rounded-xl border border-slate-200 bg-slate-50/70 p-3 space-y-2.5">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-semibold text-[#64748B]">
                      {index === 0 ? 'Member 1 (Captain)' : `Member ${index + 1}`}
                    </span>
                    {fields.length > event.minTeamSize && (
                      <button
                        type="button"
                        onClick={() => remove(index)}
                        className="text-slate-400 hover:text-[#EF4444] transition-colors"
                        aria-label="Remove member"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                      </button>
                    )}
                  </div>
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                    <Input
                      placeholder="Full name"
                      {...teamForm.register(`members.${index}.fullName`)}
                      error={teamForm.formState.errors.members?.[index]?.fullName?.message}
                    />
                    <Input
                      placeholder="Email address"
                      type="email"
                      {...teamForm.register(`members.${index}.email`)}
                      error={teamForm.formState.errors.members?.[index]?.email?.message}
                    />
                  </div>
                </div>
              ))}
            </div>
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <Button type="button" variant="outline" onClick={onClose}>
              Cancel
            </Button>
            <Button type="submit" loading={submitting}>
              {requiresWaitlist ? `Join Team Waitlist (${fields.length} seats)` : `Register Team (${fields.length} seats)`}
            </Button>
          </div>
        </form>
      )}
    </Modal>
  );
};
