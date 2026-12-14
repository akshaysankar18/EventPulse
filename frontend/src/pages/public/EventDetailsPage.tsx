import React, { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  Calendar,
  Clock,
  MapPin,
  Users,
  Globe,
  Megaphone,
  Award,
  Layers,
  HelpCircle,
  CheckCircle2,
  AlertCircle,
  ArrowLeft,
  UserCheck,
} from 'lucide-react';
import {
  Announcement,
  EventItem,
  EventSession,
  WaitlistStatus,
} from '../../types';
import { eventService } from '../../services/eventService';
import { useAuth } from '../../context/AuthContext';
import { Card } from '../../components/ui/Card';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';
import { Skeleton } from '../../components/ui/Skeleton';
import { RegistrationModal } from '../../components/events/RegistrationModal';
import {
  categoryLabel,
  eventStatusMeta,
  formatDateTime,
  formatEventFee,
  formatTimeOnly,
  modeLabel,
} from '../../utils/formatters';

export const EventDetailsPage: React.FC = () => {
  const { idOrSlug } = useParams<{ idOrSlug: string }>();
  const { user } = useAuth();
  const navigate = useNavigate();

  const [event, setEvent] = useState<EventItem | null>(null);
  const [schedule, setSchedule] = useState<EventSession[]>([]);
  const [announcements, setAnnouncements] = useState<Announcement[]>([]);
  const [waitlistStatus, setWaitlistStatus] = useState<WaitlistStatus | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [modalOpen, setModalOpen] = useState(false);
  const [bannerFailed, setBannerFailed] = useState(false);

  const loadAll = useCallback(async () => {
    if (!idOrSlug) return;
    setLoading(true);
    setError(null);
    try {
      const ev = await eventService.getEvent(idOrSlug);
      setEvent(ev);
      const [sched, ann, wl] = await Promise.all([
        eventService.getSchedule(ev.id),
        eventService.getAnnouncements(ev.id),
        eventService.getWaitlistStatus(ev.id),
      ]);
      setSchedule(sched);
      setAnnouncements(ann);
      setWaitlistStatus(wl);
    } catch {
      setError('Event could not be found or is unavailable.');
    } finally {
      setLoading(false);
    }
  }, [idOrSlug]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  if (loading) {
    return (
      <div className="mx-auto max-w-6xl px-4 py-10 sm:px-6 space-y-6">
        <Skeleton className="h-72 w-full rounded-2xl" />
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
          <div className="lg:col-span-2 space-y-4">
            <Skeleton className="h-32 w-full" />
            <Skeleton className="h-48 w-full" />
          </div>
          <Skeleton className="h-80 w-full" />
        </div>
      </div>
    );
  }

  if (error || !event) {
    return (
      <div className="mx-auto max-w-3xl px-4 py-20 text-center">
        <AlertCircle className="mx-auto h-10 w-10 text-[#EF4444]" />
        <h2 className="mt-4 text-xl font-bold text-[#0F172A]">Event Not Found</h2>
        <p className="mt-1 text-sm text-[#64748B]">{error}</p>
        <Button className="mt-6" variant="outline" onClick={() => navigate('/events')}>
          Back to Explore Events
        </Button>
      </div>
    );
  }

  const deadlinePassed = new Date(event.registrationDeadline).getTime() < Date.now();
  const regOpen = event.status === 'PUBLISHED' && !deadlinePassed;
  const isFull = event.availableSeats <= 0;
  const statusMeta = eventStatusMeta(event.status);
  const alreadyActive =
    waitlistStatus?.userRegistrationStatus === 'REGISTERED' ||
    waitlistStatus?.userRegistrationStatus === 'WAITLISTED';

  const handleRegisterClick = () => {
    if (!user) {
      navigate('/login', { state: { from: `/events/${event.slug || event.id}` } });
      return;
    }
    setModalOpen(true);
  };

  return (
    <div className="mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:px-8">
      <Link
        to="/events"
        className="mb-5 inline-flex items-center gap-1.5 text-xs font-medium text-[#64748B] hover:text-[#0F172A]"
      >
        <ArrowLeft className="h-3.5 w-3.5" />
        Back to Explore Events
      </Link>

      {/* Hero Banner */}
      {event.status === 'CANCELLED' && (
        <div className="mb-6 flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-900">
          <AlertCircle className="h-5 w-5 shrink-0 mt-0.5 text-[#EF4444]" />
          <div>
            <p className="font-semibold">
              This event has been cancelled{event.cancelledAt ? ` on ${formatDateTime(event.cancelledAt)}` : ''}.
            </p>
            {event.cancellationReason && (
              <p className="mt-1 text-xs text-red-800">Reason: {event.cancellationReason}</p>
            )}
          </div>
        </div>
      )}

      <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card">
        <div className="relative h-64 sm:h-80 w-full bg-slate-900">
          {event.bannerUrl && !bannerFailed ? (
            <img
              src={event.bannerUrl}
              alt={event.name}
              onError={() => setBannerFailed(true)}
              className="h-full w-full object-cover"
            />
          ) : (
            <div className="flex h-full w-full items-center justify-center text-slate-500">
              <Calendar className="h-14 w-14" />
            </div>
          )}
          <div className="absolute inset-0 bg-gradient-to-t from-slate-950/75 via-slate-950/25 to-transparent" />
          <div className="absolute bottom-0 left-0 right-0 p-6 sm:p-8 text-white">
            <div className="flex flex-wrap items-center gap-2 mb-3">
              <Badge variant="accent" className="bg-[#635BFF] text-white border-none">
                {categoryLabel(event.category)}
              </Badge>
              <Badge variant="neutral" className="bg-white/90 text-[#0F172A]">
                {modeLabel(event.eventMode)}
              </Badge>
              <Badge variant={statusMeta.variant} className="bg-white/95">
                {statusMeta.label}
              </Badge>
            </div>
            <h1 className="text-2xl sm:text-4xl font-bold tracking-tight">{event.name}</h1>
            <p className="mt-2 text-sm text-slate-200">
              Hosted by <span className="font-semibold text-white">{event.organizerName}</span>
              {event.organizerOrganization ? ` · ${event.organizerOrganization}` : ''}
            </p>
          </div>
        </div>
      </div>

      {/* Main Content + Registration Sidebar */}
      <div className="mt-8 grid grid-cols-1 gap-8 lg:grid-cols-12">
        <div className="lg:col-span-8 space-y-8">
          {/* Overview Description */}
          <Card className="p-6">
            <h2 className="text-lg font-semibold text-[#0F172A]">About This Event</h2>
            <p className="mt-3 whitespace-pre-line text-sm text-[#64748B] leading-relaxed">
              {event.description}
            </p>
          </Card>

          {/* Speakers & Guests */}
          {event.speakers.length > 0 && (
            <Card className="p-6">
              <h2 className="text-lg font-semibold text-[#0F172A] mb-4">Speakers & Guests</h2>
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                {event.speakers.map((sp, idx) => (
                  <div key={idx} className="rounded-xl border border-slate-200 bg-[#F8FAFC] p-4">
                    <p className="text-sm font-semibold text-[#0F172A]">{sp.name}</p>
                    {(sp.role || sp.company) && (
                      <p className="text-xs font-medium text-[#635BFF]">
                        {[sp.role, sp.company].filter(Boolean).join(' · ')}
                      </p>
                    )}
                    {sp.bio && <p className="mt-2 text-xs text-[#64748B] leading-relaxed">{sp.bio}</p>}
                  </div>
                ))}
              </div>
            </Card>
          )}

          {/* Tracks & Workshops */}
          {event.tracks.length > 0 && (
            <Card className="p-6">
              <div className="flex items-center gap-2 mb-4">
                <Layers className="h-5 w-5 text-[#635BFF]" />
                <h2 className="text-lg font-semibold text-[#0F172A]">Tracks & Workshops</h2>
              </div>
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                {event.tracks.map((tr, idx) => (
                  <div key={idx} className="rounded-xl border border-slate-200 p-4">
                    <h3 className="text-sm font-semibold text-[#0F172A]">{tr.title}</h3>
                    {tr.description && <p className="mt-1 text-xs text-[#64748B]">{tr.description}</p>}
                  </div>
                ))}
              </div>
            </Card>
          )}

          {/* Event Schedule */}
          <Card className="p-6">
            <div className="flex items-center gap-2 mb-4">
              <Clock className="h-5 w-5 text-[#635BFF]" />
              <h2 className="text-lg font-semibold text-[#0F172A]">Event Schedule</h2>
            </div>
            {schedule.length === 0 ? (
              <p className="text-sm text-[#64748B]">Schedule sessions will be published soon.</p>
            ) : (
              <div className="space-y-3">
                {schedule.map((session) => (
                  <div
                    key={session.id}
                    className="flex flex-col sm:flex-row sm:items-start justify-between gap-3 rounded-xl border border-slate-200 bg-[#F8FAFC] p-4"
                  >
                    <div>
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="text-xs font-semibold font-mono text-[#635BFF]">
                          {formatTimeOnly(session.startTime)} – {formatTimeOnly(session.endTime)}
                        </span>
                        {session.trackCategory && <Badge variant="neutral">{session.trackCategory}</Badge>}
                      </div>
                      <h3 className="mt-1 text-sm font-semibold text-[#0F172A]">{session.title}</h3>
                      {session.description && (
                        <p className="mt-1 text-xs text-[#64748B]">{session.description}</p>
                      )}
                      <p className="mt-2 text-xs text-[#64748B]">
                        Speaker: <span className="font-medium text-[#0F172A]">{session.speakerName}</span> ·{' '}
                        {session.venue}
                      </p>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </Card>

          {/* Announcements */}
          <Card className="p-6">
            <div className="flex items-center gap-2 mb-4">
              <Megaphone className="h-5 w-5 text-[#635BFF]" />
              <h2 className="text-lg font-semibold text-[#0F172A]">Announcements</h2>
            </div>
            {announcements.length === 0 ? (
              <p className="text-sm text-[#64748B]">No announcements posted yet.</p>
            ) : (
              <div className="space-y-3">
                {announcements.map((ann) => (
                  <div key={ann.id} className="rounded-xl border border-slate-200 p-4">
                    <div className="flex items-center justify-between gap-2">
                      <h3 className="text-sm font-semibold text-[#0F172A]">{ann.title}</h3>
                      <span className="text-[11px] text-[#64748B]">
                        {formatDateTime(ann.publishedAt || ann.createdAt)}
                      </span>
                    </div>
                    <p className="mt-1.5 text-xs text-[#64748B] leading-relaxed">{ann.message}</p>
                  </div>
                ))}
              </div>
            )}
          </Card>

          {/* Sponsors */}
          {event.sponsors.length > 0 && (
            <Card className="p-6">
              <div className="flex items-center gap-2 mb-4">
                <Award className="h-5 w-5 text-[#635BFF]" />
                <h2 className="text-lg font-semibold text-[#0F172A]">Sponsors & Partners</h2>
              </div>
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
                {event.sponsors.map((sp, idx) => (
                  <div key={idx} className="rounded-xl border border-slate-200 p-4 text-center">
                    <p className="text-sm font-semibold text-[#0F172A]">{sp.name}</p>
                    {sp.tier && <p className="mt-0.5 text-xs text-[#635BFF]">{sp.tier}</p>}
                  </div>
                ))}
              </div>
            </Card>
          )}

          {/* FAQs */}
          {event.faqs.length > 0 && (
            <Card className="p-6">
              <div className="flex items-center gap-2 mb-4">
                <HelpCircle className="h-5 w-5 text-[#635BFF]" />
                <h2 className="text-lg font-semibold text-[#0F172A]">Frequently Asked Questions</h2>
              </div>
              <div className="space-y-4">
                {event.faqs.map((faq, idx) => (
                  <div key={idx} className="border-b border-slate-100 pb-4 last:border-none last:pb-0">
                    <h3 className="text-sm font-semibold text-[#0F172A]">{faq.question}</h3>
                    <p className="mt-1 text-xs text-[#64748B] leading-relaxed">{faq.answer}</p>
                  </div>
                ))}
              </div>
            </Card>
          )}
        </div>

        {/* Sticky Sidebar */}
        <div className="lg:col-span-4">
          <div className="sticky top-24 space-y-4">
            <Card className="p-6">
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold uppercase tracking-wider text-[#64748B]">
                  Registration
                </span>
                <div className="flex items-center gap-1.5">
                  <Badge variant={event.registrationType === 'PAID' ? 'accent' : 'success'}>
                    {formatEventFee(event.registrationType, event.registrationFee, event.currency)}
                  </Badge>
                  {regOpen ? (
                    isFull ? (
                      <Badge variant="warning">Waitlist Only</Badge>
                    ) : (
                      <Badge variant="success">Open</Badge>
                    )
                  ) : (
                    <Badge variant="danger">Closed</Badge>
                  )}
                </div>
              </div>

              <div className="mt-4 space-y-3 text-sm">
                <div className="flex items-start gap-3">
                  <Calendar className="h-4 w-4 text-[#635BFF] shrink-0 mt-0.5" />
                  <div>
                    <p className="text-xs text-[#64748B]">Starts</p>
                    <p className="font-medium text-[#0F172A]">{formatDateTime(event.startDateTime)}</p>
                    <p className="text-xs text-[#64748B] mt-0.5">Ends {formatDateTime(event.endDateTime)}</p>
                  </div>
                </div>

                <div className="flex items-start gap-3">
                  <MapPin className="h-4 w-4 text-[#635BFF] shrink-0 mt-0.5" />
                  <div>
                    <p className="text-xs text-[#64748B]">Venue</p>
                    <p className="font-medium text-[#0F172A]">{event.venue}</p>
                  </div>
                </div>

                <div className="flex items-start gap-3">
                  <Globe className="h-4 w-4 text-[#635BFF] shrink-0 mt-0.5" />
                  <div>
                    <p className="text-xs text-[#64748B]">Format & Participation</p>
                    <p className="font-medium text-[#0F172A]">
                      {modeLabel(event.eventMode)} ·{' '}
                      {event.allowIndividual && event.allowTeam
                        ? `Individual & Team (${event.minTeamSize}-${event.maxTeamSize})`
                        : event.allowTeam
                        ? `Team (${event.minTeamSize}-${event.maxTeamSize} members)`
                        : 'Individual'}
                    </p>
                  </div>
                </div>

                <div className="flex items-start gap-3">
                  <Users className="h-4 w-4 text-[#635BFF] shrink-0 mt-0.5" />
                  <div className="w-full">
                    <div className="flex items-center justify-between text-xs">
                      <span className="text-[#64748B]">Seat Availability</span>
                      <span className="font-semibold text-[#0F172A]">
                        {event.availableSeats} / {event.maxParticipants} left
                      </span>
                    </div>
                    <div className="mt-1.5 h-2 w-full rounded-full bg-slate-100 overflow-hidden">
                      <div
                        className="h-full rounded-full bg-[#635BFF] transition-all"
                        style={{
                          width: `${Math.min(100, Math.round((event.confirmedSeats / event.maxParticipants) * 100))}%`,
                        }}
                      />
                    </div>
                    {event.waitlistedCount > 0 && (
                      <p className="mt-1 text-xs text-[#F59E0B] font-medium">
                        {event.waitlistedCount} seat(s) currently on waitlist
                      </p>
                    )}
                  </div>
                </div>

                <div className="rounded-lg bg-slate-50 p-3 text-xs text-[#64748B]">
                  Registration deadline:{' '}
                  <span className="font-medium text-[#0F172A]">{formatDateTime(event.registrationDeadline)}</span>
                </div>
              </div>

              <div className="mt-6">
                {alreadyActive ? (
                  <div className="space-y-3">
                    <div className="flex items-start gap-2.5 rounded-xl border border-emerald-200 bg-emerald-50 p-3 text-xs text-emerald-800">
                      <UserCheck className="h-4 w-4 shrink-0 mt-0.5 text-[#10B981]" />
                      <div>
                        <p className="font-semibold">
                          {waitlistStatus?.userRegistrationStatus === 'REGISTERED'
                            ? 'You are registered!'
                            : `You are #${waitlistStatus?.waitlistPosition} on the waitlist`}
                        </p>
                        <p className="mt-0.5">Manage your registration or access your QR tickets from your dashboard.</p>
                      </div>
                    </div>
                    <Button className="w-full" variant="outline" onClick={() => navigate('/dashboard/events')}>
                      View in My Events
                    </Button>
                  </div>
                ) : !regOpen ? (
                  <Button className="w-full" disabled>
                    {deadlinePassed ? 'Registration Deadline Passed' : 'Registration Closed'}
                  </Button>
                ) : event.registrationType === 'PAID' ? (
                  <div className="space-y-2.5">
                    <div className="rounded-xl border border-amber-200 bg-amber-50 p-3 text-xs text-amber-900 leading-relaxed">
                      <p className="font-semibold">
                        Paid Event · {formatEventFee(event.registrationType, event.registrationFee, event.currency)}
                      </p>
                      <p className="mt-1">
                        Online payment integration (Razorpay) is not yet available. Paid registrations cannot be
                        completed at this time.
                      </p>
                    </div>
                    <Button className="w-full" disabled>
                      Payment Integration Unavailable
                    </Button>
                  </div>
                ) : user?.role === 'ORGANIZER' ? (
                  <div className="space-y-2">
                    <Button
                      className="w-full"
                      variant="outline"
                      onClick={() => navigate(`/organizer/events/${event.id}/manage`)}
                    >
                      Manage Event in Organizer Console
                    </Button>
                    <p className="text-[11px] text-center text-[#64748B]">
                      Sign in with a Participant account to register as an attendee.
                    </p>
                  </div>
                ) : (
                  <Button className="w-full" size="lg" onClick={handleRegisterClick}>
                    {isFull || event.waitlistedCount > 0 ? 'Join Waitlist' : 'Register Now'}
                  </Button>
                )}
              </div>

              {waitlistStatus?.promotionPolicy && (
                <p className="mt-4 text-[11px] text-[#64748B] leading-relaxed border-t border-slate-100 pt-3">
                  <span className="font-semibold text-[#0F172A]">Waitlist Policy:</span>{' '}
                  {waitlistStatus.promotionPolicy}
                </p>
              )}
            </Card>
          </div>
        </div>
      </div>

      {user && (
        <RegistrationModal
          open={modalOpen}
          onClose={() => setModalOpen(false)}
          event={event}
          onSuccess={() => loadAll()}
        />
      )}
    </div>
  );
};
