import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  ArrowRight,
  Calendar,
  Cpu,
  Wrench,
  Code2,
  Mic,
  Music,
  Trophy,
  QrCode,
  Users,
  Zap,
  CheckCircle2,
  MapPin,
} from 'lucide-react';
import { EventCategory, EventItem } from '../../types';
import { eventService } from '../../services/eventService';
import { Button } from '../../components/ui/Button';
import { Card } from '../../components/ui/Card';
import { Badge } from '../../components/ui/Badge';
import { EventCard } from '../../components/events/EventCard';
import { EventCardSkeleton } from '../../components/ui/Skeleton';
import { useAuth } from '../../context/AuthContext';
import { categoryLabel, formatDateShort } from '../../utils/formatters';

const CATEGORIES: { key: EventCategory; label: string; desc: string; icon: React.ComponentType<{ className?: string }> }[] = [
  { key: 'TECHNOLOGY', label: 'Technology', desc: 'AI, systems, cloud & dev talks', icon: Cpu },
  { key: 'WORKSHOPS', label: 'Workshops', desc: 'Hands-on labs and bootcamps', icon: Wrench },
  { key: 'HACKATHONS', label: 'Hackathons', desc: 'Team sprints and buildathons', icon: Code2 },
  { key: 'CONFERENCES', label: 'Conferences', desc: 'Summits and keynote tracks', icon: Mic },
  { key: 'CULTURAL', label: 'Cultural', desc: 'Arts, music & stage nights', icon: Music },
  { key: 'SPORTS', label: 'Sports', desc: 'Tournaments & campus leagues', icon: Trophy },
];

const HIGHLIGHTS = [
  {
    icon: CheckCircle2,
    title: 'Easy Registration',
    description: 'Register in seconds with real-time seat checks, deadline enforcement, and instant confirmation.',
  },
  {
    icon: QrCode,
    title: 'Digital QR Tickets',
    description: 'Every confirmed attendee receives a unique, unguessable QR ticket ready for fast gate check-in.',
  },
  {
    icon: Users,
    title: 'Team Registration',
    description: 'Form teams within event-specific size bounds and issue individual QR tickets for each member.',
  },
  {
    icon: Zap,
    title: 'Real-Time Event Updates',
    description: 'Automatic FIFO waitlist promotion and instant organizer announcements delivered in-app.',
  },
];

export const LandingPage: React.FC = () => {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [featured, setFeatured] = useState<EventItem[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    eventService
      .getFeaturedEvents()
      .then(setFeatured)
      .catch(() => setFeatured([]))
      .finally(() => setLoading(false));
  }, []);

  const handleOrganizerCta = () => {
    if (user?.role === 'ORGANIZER') {
      navigate('/organizer/events/new');
    } else if (user) {
      navigate('/dashboard');
    } else {
      navigate('/login?role=ORGANIZER', { state: { from: '/organizer/events/new' } });
    }
  };

  return (
    <div>
      {/* Hero Section */}
      <section className="border-b border-slate-200/80 bg-white">
        <div className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8 lg:py-24">
          <div className="grid grid-cols-1 gap-12 lg:grid-cols-12 lg:items-center">
            <div className="lg:col-span-7">
              <div className="inline-flex items-center gap-2 rounded-full border border-[#635BFF]/20 bg-[#635BFF]/5 px-3 py-1 text-xs font-medium text-[#635BFF]">
                <span>Built for technical communities & campus clubs</span>
              </div>
              <h1 className="mt-5 text-4xl font-bold tracking-tight text-[#0F172A] sm:text-5xl lg:text-[3.5rem] lg:leading-[1.08]">
                Discover. Connect. Experience.
              </h1>
              <p className="mt-5 max-w-2xl text-base text-[#64748B] sm:text-lg leading-relaxed">
                EventPulse brings event discovery, individual & team registration, transactional waitlists,
                QR ticketing, and live check-in analytics into one cohesive platform.
              </p>
              <div className="mt-8 flex flex-wrap items-center gap-3">
                <Button size="lg" onClick={() => navigate('/events')} icon={<ArrowRight className="h-4 w-4" />}>
                  Explore Events
                </Button>
                <Button size="lg" variant="outline" onClick={handleOrganizerCta}>
                  Create an Event
                </Button>
              </div>
              <div className="mt-8 flex flex-wrap items-center gap-6 text-xs font-medium text-[#64748B]">
                <span className="flex items-center gap-1.5">
                  <CheckCircle2 className="h-4 w-4 text-[#10B981]" />
                  Seat-accurate capacity control
                </span>
                <span className="flex items-center gap-1.5">
                  <CheckCircle2 className="h-4 w-4 text-[#10B981]" />
                  FIFO waitlist promotion
                </span>
                <span className="flex items-center gap-1.5">
                  <CheckCircle2 className="h-4 w-4 text-[#10B981]" />
                  Instant QR check-in
                </span>
              </div>
            </div>

            {/* Upcoming Live Preview Card */}
            <div className="lg:col-span-5">
              <Card className="p-5 bg-[#F8FAFC] border-slate-200">
                <div className="flex items-center justify-between mb-4">
                  <div className="flex items-center gap-2">
                    <Calendar className="h-4 w-4 text-[#635BFF]" />
                    <span className="text-xs font-semibold uppercase tracking-wider text-[#0F172A]">
                      Upcoming on EventPulse
                    </span>
                  </div>
                  <Link to="/events" className="text-xs font-medium text-[#635BFF] hover:underline">
                    View all
                  </Link>
                </div>

                {loading ? (
                  <div className="space-y-3">
                    {[1, 2, 3].map((i) => (
                      <div key={i} className="h-20 animate-pulse rounded-xl bg-white border border-slate-200" />
                    ))}
                  </div>
                ) : featured.length === 0 ? (
                  <div className="rounded-xl border border-slate-200 bg-white p-6 text-center text-xs text-[#64748B]">
                    Upcoming published events will appear here automatically.
                  </div>
                ) : (
                  <div className="space-y-3">
                    {featured.slice(0, 3).map((ev) => (
                      <Link
                        key={ev.id}
                        to={`/events/${ev.slug || ev.id}`}
                        className="flex items-center justify-between gap-3 rounded-xl border border-slate-200 bg-white p-3.5 hover:border-[#635BFF]/50 hover:shadow-card transition-all"
                      >
                        <div className="min-w-0">
                          <div className="flex items-center gap-2">
                            <Badge variant="accent">{categoryLabel(ev.category)}</Badge>
                            <span className="text-[11px] text-[#64748B]">{formatDateShort(ev.startDateTime)}</span>
                          </div>
                          <p className="mt-1.5 truncate text-sm font-semibold text-[#0F172A]">{ev.name}</p>
                          <p className="mt-0.5 flex items-center gap-1 truncate text-xs text-[#64748B]">
                            <MapPin className="h-3 w-3 shrink-0" />
                            {ev.venue}
                          </p>
                        </div>
                        <div className="shrink-0 text-right">
                          <span
                            className={`inline-block rounded-full px-2 py-0.5 text-[11px] font-medium ${
                              ev.availableSeats > 0
                                ? 'bg-emerald-50 text-emerald-700'
                                : 'bg-amber-50 text-amber-700'
                            }`}
                          >
                            {ev.availableSeats > 0 ? `${ev.availableSeats} left` : 'Waitlist'}
                          </span>
                        </div>
                      </Link>
                    ))}
                  </div>
                )}
              </Card>
            </div>
          </div>
        </div>
      </section>

      {/* Featured Events */}
      <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
        <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 mb-8">
          <div>
            <h2 className="text-2xl font-bold tracking-tight text-[#0F172A]">Featured Events</h2>
            <p className="mt-1 text-sm text-[#64748B]">
              Curated hackathons, conferences, and workshops open for registration.
            </p>
          </div>
          <Link
            to="/events"
            className="inline-flex items-center gap-1.5 text-sm font-medium text-[#635BFF] hover:underline"
          >
            Browse all events
            <ArrowRight className="h-4 w-4" />
          </Link>
        </div>

        {loading ? (
          <div className="grid grid-cols-1 gap-6 md:grid-cols-2 lg:grid-cols-3">
            {[1, 2, 3].map((i) => (
              <EventCardSkeleton key={i} />
            ))}
          </div>
        ) : featured.length === 0 ? (
          <Card className="p-10 text-center text-sm text-[#64748B]">
            No featured events published yet. Check back soon or explore all events.
          </Card>
        ) : (
          <div className="grid grid-cols-1 gap-6 md:grid-cols-2 lg:grid-cols-3">
            {featured.slice(0, 6).map((event) => (
              <EventCard key={event.id} event={event} />
            ))}
          </div>
        )}
      </section>

      {/* Event Categories */}
      <section className="border-y border-slate-200/80 bg-white">
        <div className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
          <div className="max-w-xl">
            <h2 className="text-2xl font-bold tracking-tight text-[#0F172A]">Explore by Category</h2>
            <p className="mt-1 text-sm text-[#64748B]">
              Find events tailored to your interests across technical and campus communities.
            </p>
          </div>
          <div className="mt-8 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
            {CATEGORIES.map((cat) => {
              const Icon = cat.icon;
              return (
                <Link
                  key={cat.key}
                  to={`/events?category=${cat.key}`}
                  className="group flex items-start gap-4 rounded-xl border border-slate-200 bg-[#F8FAFC]/60 p-5 hover:border-[#635BFF]/50 hover:bg-white hover:shadow-card transition-all"
                >
                  <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-[#635BFF]/10 text-[#635BFF] group-hover:bg-[#635BFF] group-hover:text-white transition-colors">
                    <Icon className="h-5 w-5" />
                  </div>
                  <div>
                    <h3 className="text-sm font-semibold text-[#0F172A]">{cat.label}</h3>
                    <p className="mt-1 text-xs text-[#64748B]">{cat.desc}</p>
                  </div>
                </Link>
              );
            })}
          </div>
        </div>
      </section>

      {/* Platform Highlights */}
      <section className="mx-auto max-w-7xl px-4 py-16 sm:px-6 lg:px-8">
        <div className="max-w-xl">
          <h2 className="text-2xl font-bold tracking-tight text-[#0F172A]">Built for Real-World Scale</h2>
          <p className="mt-1 text-sm text-[#64748B]">
            Engineered with database-backed concurrency control and clean participant & organizer workflows.
          </p>
        </div>
        <div className="mt-8 grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-4">
          {HIGHLIGHTS.map((item) => {
            const Icon = item.icon;
            return (
              <Card key={item.title} className="p-6">
                <div className="flex h-10 w-10 items-center justify-center rounded-lg bg-slate-100 text-[#0F172A]">
                  <Icon className="h-5 w-5 text-[#635BFF]" />
                </div>
                <h3 className="mt-4 text-sm font-semibold text-[#0F172A]">{item.title}</h3>
                <p className="mt-1.5 text-xs text-[#64748B] leading-relaxed">{item.description}</p>
              </Card>
            );
          })}
        </div>
      </section>
    </div>
  );
};
