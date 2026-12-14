import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Calendar, Ticket, Clock, CheckCircle2, Megaphone, ArrowRight } from 'lucide-react';
import { EventItem, ParticipantOverview } from '../../types';
import { registrationService } from '../../services/registrationService';
import { eventService } from '../../services/eventService';
import { Card } from '../../components/ui/Card';
import { Badge } from '../../components/ui/Badge';
import { Skeleton } from '../../components/ui/Skeleton';
import { EmptyState } from '../../components/ui/EmptyState';
import { Button } from '../../components/ui/Button';
import { EventCard } from '../../components/events/EventCard';
import { formatDateTime, registrationStatusMeta } from '../../utils/formatters';

export const ParticipantOverviewPage: React.FC = () => {
  const [data, setData] = useState<ParticipantOverview | null>(null);
  const [discoverEvents, setDiscoverEvents] = useState<EventItem[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      registrationService.getParticipantOverview(),
      eventService.searchEvents({ page: 0, size: 6 }).catch(() => null),
    ])
      .then(([overview, eventsPage]) => {
        setData(overview);
        if (eventsPage) {
          setDiscoverEvents(eventsPage.content);
        }
      })
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-10 w-64" />
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {[1, 2, 3, 4].map((i) => (
            <Skeleton key={i} className="h-28 w-full" />
          ))}
        </div>
        <Skeleton className="h-64 w-full" />
      </div>
    );
  }

  if (!data) return null;

  const stats = [
    { label: 'Total Registrations', value: data.totalRegistrations, icon: Calendar, color: 'text-[#635BFF]' },
    { label: 'Confirmed Events', value: data.confirmedRegistrations, icon: CheckCircle2, color: 'text-[#10B981]' },
    { label: 'Waitlisted Events', value: data.waitlistedRegistrations, icon: Clock, color: 'text-[#F59E0B]' },
    { label: 'Active QR Tickets', value: data.activeTicketsCount, icon: Ticket, color: 'text-[#635BFF]' },
  ];

  return (
    <div className="space-y-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-[#0F172A]">
            Welcome back, {data.user.fullName}
          </h1>
          <p className="mt-1 text-sm text-[#64748B]">
            Track your upcoming registrations, waitlist positions, QR tickets, and announcements.
          </p>
        </div>
        <Link to="/events">
          <Button icon={<ArrowRight className="h-4 w-4" />}>Explore More Events</Button>
        </Link>
      </div>

      {/* KPI Cards */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {stats.map((st) => {
          const Icon = st.icon;
          return (
            <Card key={st.label} className="p-5">
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium text-[#64748B]">{st.label}</span>
                <Icon className={`h-4 w-4 ${st.color}`} />
              </div>
              <p className="mt-3 text-3xl font-bold tracking-tight text-[#0F172A]">{st.value}</p>
            </Card>
          );
        })}
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        {/* Upcoming Registered Events */}
        <Card className="lg:col-span-7 p-6">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-base font-semibold text-[#0F172A]">Upcoming Registrations</h2>
            <Link to="/dashboard/events" className="text-xs font-medium text-[#635BFF] hover:underline">
              View all
            </Link>
          </div>
          {data.upcomingRegistrations.length === 0 ? (
            <EmptyState
              icon={<Calendar className="h-5 w-5" />}
              title="No upcoming registrations yet"
              description="Register for any of the published events below to see your passes and schedule here."
              action={
                <Link to="/events">
                  <Button size="sm">Discover Events</Button>
                </Link>
              }
            />
          ) : (
            <div className="space-y-3">
              {data.upcomingRegistrations.map((reg) => {
                const meta = registrationStatusMeta(reg.status);
                return (
                  <div
                    key={reg.id}
                    className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 rounded-xl border border-slate-200 bg-[#F8FAFC] p-4"
                  >
                    <div className="min-w-0">
                      <div className="flex items-center gap-2">
                        <Badge variant={meta.variant}>
                          {meta.label}
                          {reg.status === 'WAITLISTED' && reg.waitlistPosition ? ` #${reg.waitlistPosition}` : ''}
                        </Badge>
                        <Badge variant="neutral">
                          {reg.registrationType === 'TEAM' ? `Team: ${reg.teamName}` : 'Individual'}
                        </Badge>
                      </div>
                      <Link
                        to={`/events/${reg.eventSlug || reg.eventId}`}
                        className="mt-1.5 block truncate text-sm font-semibold text-[#0F172A] hover:text-[#635BFF]"
                      >
                        {reg.eventName}
                      </Link>
                      <p className="mt-0.5 text-xs text-[#64748B]">
                        {formatDateTime(reg.eventStartDateTime)} · {reg.eventVenue}
                      </p>
                    </div>
                    {reg.status === 'REGISTERED' && (
                      <Link to="/dashboard/tickets" className="shrink-0">
                        <Button size="sm" variant="outline" icon={<Ticket className="h-3.5 w-3.5" />}>
                          Tickets ({reg.seatCount})
                        </Button>
                      </Link>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </Card>

        {/* Recent Announcements */}
        <Card className="lg:col-span-5 p-6">
          <div className="flex items-center gap-2 mb-4">
            <Megaphone className="h-4 w-4 text-[#635BFF]" />
            <h2 className="text-base font-semibold text-[#0F172A]">Recent Announcements</h2>
          </div>
          {data.recentAnnouncements.length === 0 ? (
            <div className="rounded-xl border border-dashed border-slate-200 p-8 text-center text-xs text-[#64748B]">
              Announcements from your registered events will appear here.
            </div>
          ) : (
            <div className="space-y-3">
              {data.recentAnnouncements.map((ann) => (
                <div key={ann.id} className="rounded-xl border border-slate-200 p-3.5">
                  <p className="text-[11px] font-semibold text-[#635BFF]">{ann.eventName}</p>
                  <p className="mt-0.5 text-sm font-semibold text-[#0F172A]">{ann.title}</p>
                  <p className="mt-1 text-xs text-[#64748B] leading-relaxed">{ann.message}</p>
                  <p className="mt-1.5 text-[11px] text-slate-400">
                    {formatDateTime(ann.publishedAt || ann.createdAt)}
                  </p>
                </div>
              ))}
            </div>
          )}
        </Card>
      </div>

      {/* Live Published Events */}
      <div className="space-y-4">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-base font-semibold text-[#0F172A]">Available Events</h2>
            <p className="text-xs text-[#64748B]">Published events currently open for discovery and registration.</p>
          </div>
          <Link to="/events" className="text-xs font-medium text-[#635BFF] hover:underline">
            View all events
          </Link>
        </div>

        {discoverEvents.length === 0 ? (
          <Card className="p-8 text-center text-xs text-[#64748B]">
            No published events available right now.
          </Card>
        ) : (
          <div className="grid grid-cols-1 gap-6 md:grid-cols-2 lg:grid-cols-3">
            {discoverEvents.map((ev) => (
              <EventCard key={ev.id} event={ev} />
            ))}
          </div>
        )}
      </div>
    </div>
  );
};
