import React, { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { useForm, useFieldArray } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { ArrowLeft, Plus, Save, Trash2 } from 'lucide-react';
import { organizerService } from '../../services/organizerService';
import { useToast } from '../../context/ToastContext';
import { Card } from '../../components/ui/Card';
import { Input, Textarea } from '../../components/ui/Input';
import { Select } from '../../components/ui/Select';
import { Button } from '../../components/ui/Button';
import { Skeleton } from '../../components/ui/Skeleton';
import { extractErrorMessage, toLocalDateTimeInput } from '../../utils/formatters';

const schema = z.object({
  name: z.string().min(3, 'Event name must be at least 3 characters').max(160),
  description: z.string().min(10, 'Description must be at least 10 characters').max(10000),
  category: z.enum(['TECHNOLOGY', 'WORKSHOPS', 'HACKATHONS', 'CONFERENCES', 'CULTURAL', 'SPORTS']),
  bannerUrl: z.string().max(600).optional(),
  startDateTime: z.string().min(1, 'Start date and time is required'),
  endDateTime: z.string().min(1, 'End date and time is required'),
  registrationDeadline: z.string().min(1, 'Registration deadline is required'),
  venue: z.string().min(2, 'Venue is required').max(250),
  eventMode: z.enum(['ONLINE', 'OFFLINE', 'HYBRID']),
  maxParticipants: z.coerce.number().int().min(1, 'At least 1 participant required').max(100000),
  allowIndividual: z.boolean(),
  allowTeam: z.boolean(),
  minTeamSize: z.coerce.number().int().min(2).max(20),
  maxTeamSize: z.coerce.number().int().min(2).max(20),
  featured: z.boolean(),
  registrationType: z.enum(['FREE', 'PAID']),
  registrationFee: z.coerce.number().min(0, 'Registration fee cannot be negative').max(1000000, 'Fee cannot exceed ₹10,00,000'),
  speakers: z.array(
    z.object({
      name: z.string().min(1, 'Speaker name required'),
      role: z.string().optional(),
      company: z.string().optional(),
      bio: z.string().optional(),
    })
  ),
  sponsors: z.array(
    z.object({
      name: z.string().min(1, 'Sponsor name required'),
      tier: z.string().optional(),
      websiteUrl: z.string().optional(),
    })
  ),
  tracks: z.array(
    z.object({
      title: z.string().min(1, 'Track title required'),
      description: z.string().optional(),
    })
  ),
  faqs: z.array(
    z.object({
      question: z.string().min(1, 'Question required'),
      answer: z.string().min(1, 'Answer required'),
    })
  ),
}).refine((d) => new Date(d.endDateTime) > new Date(d.startDateTime), {
  message: 'End date and time must be after start date and time',
  path: ['endDateTime'],
}).refine((d) => new Date(d.registrationDeadline) <= new Date(d.endDateTime), {
  message: 'Registration deadline cannot be after event end time',
  path: ['registrationDeadline'],
}).refine((d) => d.allowIndividual || d.allowTeam, {
  message: 'Enable at least one registration type (Individual or Team)',
  path: ['allowIndividual'],
}).refine((d) => !d.allowTeam || d.minTeamSize <= d.maxTeamSize, {
  message: 'Minimum team size cannot exceed maximum team size',
  path: ['minTeamSize'],
}).refine((d) => d.registrationType !== 'PAID' || d.registrationFee > 0, {
  message: 'Registration fee must be greater than ₹0 for paid events',
  path: ['registrationFee'],
});

type FormValues = z.infer<typeof schema>;

export const OrganizerEventFormPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const isEdit = Boolean(id);
  const navigate = useNavigate();
  const { showToast } = useToast();
  const [loading, setLoading] = useState(isEdit);
  const [submitting, setSubmitting] = useState(false);

  const {
    register,
    control,
    handleSubmit,
    reset,
    watch,
    setValue,
    formState: { errors },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: {
      name: '',
      description: '',
      category: 'TECHNOLOGY',
      bannerUrl: '',
      startDateTime: '',
      endDateTime: '',
      registrationDeadline: '',
      venue: '',
      eventMode: 'OFFLINE',
      maxParticipants: 100,
      allowIndividual: true,
      allowTeam: false,
      minTeamSize: 2,
      maxTeamSize: 4,
      featured: false,
      registrationType: 'FREE',
      registrationFee: 0,
      speakers: [],
      sponsors: [],
      tracks: [],
      faqs: [],
    },
  });

  const speakersField = useFieldArray({ control, name: 'speakers' });
  const sponsorsField = useFieldArray({ control, name: 'sponsors' });
  const tracksField = useFieldArray({ control, name: 'tracks' });
  const faqsField = useFieldArray({ control, name: 'faqs' });

  const allowTeam = watch('allowTeam');
  const bannerUrl = watch('bannerUrl');
  const registrationType = watch('registrationType');

  useEffect(() => {
    if (!id) return;
    organizerService
      .getEvent(Number(id))
      .then((ev) => {
        reset({
          name: ev.name,
          description: ev.description,
          category: ev.category,
          bannerUrl: ev.bannerUrl || '',
          startDateTime: toLocalDateTimeInput(ev.startDateTime),
          endDateTime: toLocalDateTimeInput(ev.endDateTime),
          registrationDeadline: toLocalDateTimeInput(ev.registrationDeadline),
          venue: ev.venue,
          eventMode: ev.eventMode,
          maxParticipants: ev.maxParticipants,
          allowIndividual: ev.allowIndividual,
          allowTeam: ev.allowTeam,
          minTeamSize: ev.minTeamSize,
          maxTeamSize: ev.maxTeamSize,
          featured: ev.featured,
          registrationType: ev.registrationType || 'FREE',
          registrationFee: ev.registrationFee ?? 0,
          speakers: ev.speakers.map((s) => ({
            name: s.name,
            role: s.role || '',
            company: s.company || '',
            bio: s.bio || '',
          })),
          sponsors: ev.sponsors.map((s) => ({
            name: s.name,
            tier: s.tier || '',
            websiteUrl: s.websiteUrl || '',
          })),
          tracks: ev.tracks.map((t) => ({ title: t.title, description: t.description || '' })),
          faqs: ev.faqs.map((f) => ({ question: f.question, answer: f.answer })),
        });
      })
      .catch((err) => {
        showToast({ type: 'error', title: 'Failed to load event', description: extractErrorMessage(err) });
      })
      .finally(() => setLoading(false));
  }, [id, reset]);

  const onSubmit = async (values: FormValues) => {
    setSubmitting(true);
    try {
      const payload = {
        ...values,
        registrationFee: values.registrationType === 'FREE' ? 0 : Number(values.registrationFee),
        startDateTime: new Date(values.startDateTime).toISOString(),
        endDateTime: new Date(values.endDateTime).toISOString(),
        registrationDeadline: new Date(values.registrationDeadline).toISOString(),
      };
      if (isEdit && id) {
        await organizerService.updateEvent(Number(id), payload);
        showToast({ type: 'success', title: 'Event updated successfully' });
        navigate(`/organizer/events/${id}/manage`);
      } else {
        const created = await organizerService.createEvent(payload);
        showToast({
          type: 'success',
          title: 'Draft event created',
          description: 'Review details and click Publish when ready for registrations.',
        });
        navigate(`/organizer/events/${created.id}/manage`);
      }
    } catch (err) {
      showToast({
        type: 'error',
        title: isEdit ? 'Update failed' : 'Creation failed',
        description: extractErrorMessage(err),
      });
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) return <Skeleton className="h-96 w-full" />;

  return (
    <div className="max-w-4xl space-y-6">
      <div>
        <button
          onClick={() => navigate('/organizer/events')}
          className="mb-3 inline-flex items-center gap-1.5 text-xs font-medium text-[#64748B] hover:text-[#0F172A]"
        >
          <ArrowLeft className="h-3.5 w-3.5" />
          Back to Manage Events
        </button>
        <h1 className="text-2xl font-bold tracking-tight text-[#0F172A]">
          {isEdit ? 'Edit Event' : 'Create New Event'}
        </h1>
        <p className="mt-1 text-sm text-[#64748B]">
          New events start in DRAFT status so you can configure schedules and publish when ready.
        </p>
      </div>

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-6">
        <Card className="p-6 space-y-4">
          <h2 className="text-base font-semibold text-[#0F172A]">Basic Information</h2>
          <Input label="Event Name" placeholder="PulseHack 2027" {...register('name')} error={errors.name?.message} />
          <Textarea
            label="Description"
            rows={4}
            placeholder="Describe the event goals, format, prerequisites, and prizes..."
            {...register('description')}
            error={errors.description?.message}
          />
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <Select
              label="Category"
              {...register('category')}
              options={[
                { label: 'Technology', value: 'TECHNOLOGY' },
                { label: 'Workshops', value: 'WORKSHOPS' },
                { label: 'Hackathons', value: 'HACKATHONS' },
                { label: 'Conferences', value: 'CONFERENCES' },
                { label: 'Cultural', value: 'CULTURAL' },
                { label: 'Sports', value: 'SPORTS' },
              ]}
            />
            <Select
              label="Mode"
              {...register('eventMode')}
              options={[
                { label: 'In-Person (Offline)', value: 'OFFLINE' },
                { label: 'Online', value: 'ONLINE' },
                { label: 'Hybrid', value: 'HYBRID' },
              ]}
            />
            <Input
              label="Maximum Participants (Seats)"
              type="number"
              {...register('maxParticipants')}
              error={errors.maxParticipants?.message}
            />
          </div>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <Input
              label="Venue / Location"
              placeholder="Auditorium Hall B or Zoom Link"
              {...register('venue')}
              error={errors.venue?.message}
            />
            <Input
              label="Event Poster / Banner Image URL (Optional)"
              placeholder="https://images.unsplash.com/..."
              {...register('bannerUrl')}
              error={errors.bannerUrl?.message}
            />
          </div>
          {bannerUrl && (
            <div className="overflow-hidden rounded-xl border border-slate-200 bg-slate-50">
              <img
                src={bannerUrl}
                alt="Event banner preview"
                className="h-40 w-full object-cover"
                onError={(e) => {
                  (e.currentTarget as HTMLImageElement).style.display = 'none';
                }}
              />
            </div>
          )}
          <label className="inline-flex items-center gap-2 text-xs font-medium text-[#0F172A] cursor-pointer">
            <input type="checkbox" {...register('featured')} className="h-4 w-4 rounded border-slate-300 text-[#635BFF]" />
            Feature this event on the public landing page
          </label>
        </Card>

        <Card className="p-6 space-y-4">
          <h2 className="text-base font-semibold text-[#0F172A]">Schedule & Registration Rules</h2>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <Input
              label="Start Date & Time"
              type="datetime-local"
              {...register('startDateTime')}
              error={errors.startDateTime?.message}
            />
            <Input
              label="End Date & Time"
              type="datetime-local"
              {...register('endDateTime')}
              error={errors.endDateTime?.message}
            />
            <Input
              label="Registration Deadline"
              type="datetime-local"
              {...register('registrationDeadline')}
              error={errors.registrationDeadline?.message}
            />
          </div>

          <div className="flex flex-wrap gap-6 pt-2">
            <label className="inline-flex items-center gap-2 text-sm font-medium text-[#0F172A] cursor-pointer">
              <input type="checkbox" {...register('allowIndividual')} className="h-4 w-4 rounded border-slate-300 text-[#635BFF]" />
              Allow Individual Registration
            </label>
            <label className="inline-flex items-center gap-2 text-sm font-medium text-[#0F172A] cursor-pointer">
              <input type="checkbox" {...register('allowTeam')} className="h-4 w-4 rounded border-slate-300 text-[#635BFF]" />
              Allow Team Registration
            </label>
          </div>

          {allowTeam && (
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 max-w-md pt-2">
              <Input
                label="Minimum Team Size"
                type="number"
                {...register('minTeamSize')}
                error={errors.minTeamSize?.message}
              />
              <Input
                label="Maximum Team Size"
                type="number"
                {...register('maxTeamSize')}
                error={errors.maxTeamSize?.message}
              />
            </div>
          )}

          <div className="border-t border-slate-100 pt-4 space-y-3">
            <input type="hidden" {...register('registrationType')} />
            <div>
              <label className="block text-xs font-medium text-[#0F172A] mb-2">Registration Type</label>
              <div className="grid grid-cols-2 gap-2 max-w-sm rounded-xl bg-slate-100 p-1">
                <button
                  type="button"
                  onClick={() => {
                    setValue('registrationType', 'FREE', { shouldValidate: true });
                    setValue('registrationFee', 0, { shouldValidate: true });
                  }}
                  className={`rounded-lg py-2 text-xs font-semibold transition-all ${
                    registrationType === 'FREE'
                      ? 'bg-white text-[#10B981] shadow-sm'
                      : 'text-[#64748B] hover:text-[#0F172A]'
                  }`}
                >
                  Free (₹0)
                </button>
                <button
                  type="button"
                  onClick={() => setValue('registrationType', 'PAID', { shouldValidate: true })}
                  className={`rounded-lg py-2 text-xs font-semibold transition-all ${
                    registrationType === 'PAID'
                      ? 'bg-white text-[#635BFF] shadow-sm'
                      : 'text-[#64748B] hover:text-[#0F172A]'
                  }`}
                >
                  Paid (INR)
                </button>
              </div>
            </div>

            {registrationType === 'FREE' ? (
              <p className="text-xs text-[#64748B]">
                Registration fee is automatically set to <span className="font-semibold text-[#0F172A]">₹0 (FREE)</span>.
              </p>
            ) : (
              <div className="max-w-xs space-y-2">
                <Input
                  label="Registration Fee (INR)"
                  type="number"
                  step="0.01"
                  min="1"
                  placeholder="499.00"
                  {...register('registrationFee')}
                  error={errors.registrationFee?.message}
                />
                <p className="text-[11px] text-[#64748B]">
                  Note: Payment gateway integration (Razorpay) is not yet active; participants will see this fee
                  with registration held until payment integration is enabled.
                </p>
              </div>
            )}
          </div>
        </Card>

        {/* Speakers */}
        <Card className="p-6 space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-[#0F172A]">Speakers & Guests</h2>
            <Button
              type="button"
              size="sm"
              variant="outline"
              icon={<Plus className="h-3.5 w-3.5" />}
              onClick={() => speakersField.append({ name: '', role: '', company: '', bio: '' })}
            >
              Add Speaker
            </Button>
          </div>
          {speakersField.fields.map((f, idx) => (
            <div key={f.id} className="rounded-xl border border-slate-200 bg-slate-50/70 p-3 space-y-2">
              <div className="flex justify-end">
                <button type="button" onClick={() => speakersField.remove(idx)} className="text-slate-400 hover:text-[#EF4444]">
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                <Input placeholder="Speaker Name" {...register(`speakers.${idx}.name`)} />
                <Input placeholder="Role / Title" {...register(`speakers.${idx}.role`)} />
                <Input placeholder="Company / Affiliation" {...register(`speakers.${idx}.company`)} />
              </div>
              <Input placeholder="Short Bio" {...register(`speakers.${idx}.bio`)} />
            </div>
          ))}
        </Card>

        {/* Tracks & Sponsors & FAQs */}
        <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
          <Card className="p-6 space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="text-base font-semibold text-[#0F172A]">Tracks & Workshops</h2>
              <Button
                type="button"
                size="sm"
                variant="outline"
                icon={<Plus className="h-3.5 w-3.5" />}
                onClick={() => tracksField.append({ title: '', description: '' })}
              >
                Add
              </Button>
            </div>
            {tracksField.fields.map((f, idx) => (
              <div key={f.id} className="rounded-xl border border-slate-200 bg-slate-50/70 p-3 space-y-2">
                <div className="flex items-center gap-2">
                  <Input placeholder="Track Title" {...register(`tracks.${idx}.title`)} />
                  <button type="button" onClick={() => tracksField.remove(idx)} className="text-slate-400 hover:text-[#EF4444]">
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
                <Input placeholder="Description" {...register(`tracks.${idx}.description`)} />
              </div>
            ))}
          </Card>

          <Card className="p-6 space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="text-base font-semibold text-[#0F172A]">Sponsors</h2>
              <Button
                type="button"
                size="sm"
                variant="outline"
                icon={<Plus className="h-3.5 w-3.5" />}
                onClick={() => sponsorsField.append({ name: '', tier: '', websiteUrl: '' })}
              >
                Add
              </Button>
            </div>
            {sponsorsField.fields.map((f, idx) => (
              <div key={f.id} className="rounded-xl border border-slate-200 bg-slate-50/70 p-3 space-y-2">
                <div className="flex items-center gap-2">
                  <Input placeholder="Sponsor Name" {...register(`sponsors.${idx}.name`)} />
                  <Input placeholder="Tier (Gold)" {...register(`sponsors.${idx}.tier`)} />
                  <button type="button" onClick={() => sponsorsField.remove(idx)} className="text-slate-400 hover:text-[#EF4444]">
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            ))}
          </Card>
        </div>

        <Card className="p-6 space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-[#0F172A]">FAQs</h2>
            <Button
              type="button"
              size="sm"
              variant="outline"
              icon={<Plus className="h-3.5 w-3.5" />}
              onClick={() => faqsField.append({ question: '', answer: '' })}
            >
              Add FAQ
            </Button>
          </div>
          {faqsField.fields.map((f, idx) => (
            <div key={f.id} className="rounded-xl border border-slate-200 bg-slate-50/70 p-3 space-y-2">
              <div className="flex items-center gap-2">
                <Input placeholder="Question" {...register(`faqs.${idx}.question`)} />
                <button type="button" onClick={() => faqsField.remove(idx)} className="text-slate-400 hover:text-[#EF4444]">
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
              <Input placeholder="Answer" {...register(`faqs.${idx}.answer`)} />
            </div>
          ))}
        </Card>

        <div className="flex justify-end gap-3">
          <Button type="button" variant="outline" onClick={() => navigate('/organizer/events')}>
            Cancel
          </Button>
          <Button type="submit" size="lg" loading={submitting} icon={<Save className="h-4 w-4" />}>
            {isEdit ? 'Save Event Changes' : 'Create Draft Event'}
          </Button>
        </div>
      </form>
    </div>
  );
};
