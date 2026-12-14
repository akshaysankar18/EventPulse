import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  Download,
  Megaphone,
  Plus,
  QrCode,
  Search,
  Trash2,
  Users,
  Clock,
  BarChart3,
  Edit,
  AlertTriangle,
} from 'lucide-react';
import {
  Announcement,
  EventAnalytics,
  EventItem,
  EventSession,
  EventStatus,
  Registration,
} from '../../types';
import { organizerService } from '../../services/organizerService';
import { eventService } from '../../services/eventService';
import { useToast } from '../../context/ToastContext';
import { Card } from '../../components/ui/Card';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';
import { Input, Textarea } from '../../components/ui/Input';
import { Select } from '../../components/ui/Select';
import { Table } from '../../components/ui/Table';
import { Modal } from '../../components/ui/Modal';
import { Skeleton } from '../../components/ui/Skeleton';
import { CancelEventModal } from '../../components/organizer/CancelEventModal';
import {
  eventStatusMeta,
  extractErrorMessage,
  formatCurrencyFromPaise,
  formatDateTime,
  formatTimeOnly,
  refundStatusMeta,
  registrationStatusMeta,
  toLocalDateTimeInput,
} from '../../utils/formatters';

type Tab = 'participants' | 'waitlist' | 'schedule' | 'announcements' | 'analytics';

export const OrganizerEventManagePage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const eventId = Number(id);
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [tab, setTab] = useState<Tab>('participants');
  const [event, setEvent] = useState<EventItem | null>(null);
  const [registrations, setRegistrations] = useState<Registration[]>([]);
  const [waitlist, setWaitlist] = useState<Registration[]>([]);
  const [sessions, setSessions] = useState<EventSession[]>([]);
  const [announcements, setAnnouncements] = useState<Announcement[]>([]);
  const [analytics, setAnalytics] = useState<EventAnalytics | null>(null);
  const [loading, setLoading] = useState(true);

  // Filters
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [typeFilter, setTypeFilter] = useState('');
  const [detailReg, setDetailReg] = useState<Registration | null>(null);
  const [cancelModalOpen, setCancelModalOpen] = useState(false);

  // Schedule form
  const [sessionForm, setSessionForm] = useState({
    title: '',
    speakerName: '',
    startTime: '',
    endTime: '',
    venue: '',
    trackCategory: '',
    description: '',
  });
  const [savingSession, setSavingSession] = useState(false);

  // Announcement form
  const [annForm, setAnnForm] = useState({ title: '', message: '', published: true });
  const [editingAnn, setEditingAnn] = useState<Announcement | null>(null);
  const [savingAnn, setSavingAnn] = useState(false);

  const loadCore = useCallback(async () => {
    setLoading(true);
    try {
      const [ev, wl, sched, ann, anl] = await Promise.all([
        organizerService.getEvent(eventId),
        organizerService.getWaitlist(eventId),
        eventService.getSchedule(eventId),
        organizerService.getAnnouncements(eventId),
        organizerService.getAnalytics(eventId),
      ]);
      setEvent(ev);
      setWaitlist(wl);
      setSessions(sched);
      setAnnouncements(ann);
      setAnalytics(anl);
      setSessionForm((prev) => ({
        ...prev,
        startTime: prev.startTime || toLocalDateTimeInput(ev.startDateTime),
        endTime: prev.endTime || toLocalDateTimeInput(ev.endDateTime),
        venue: prev.venue || ev.venue,
      }));
    } catch (err) {
      showToast({ type: 'error', title: 'Error loading event', description: extractErrorMessage(err) });
    } finally {
      setLoading(false);
    }
  }, [eventId]);

  const loadRegistrations = useCallback(async () => {
    try {
      const list = await organizerService.getRegistrations(eventId, {
        status: statusFilter || undefined,
        type: typeFilter || undefined,
        search: search.trim() || undefined,
      });
      setRegistrations(list);
    } catch {
      // ignore
    }
  }, [eventId, statusFilter, typeFilter, search]);

  useEffect(() => {
    loadCore();
  }, [loadCore]);

  useEffect(() => {
    loadRegistrations();
  }, [loadRegistrations]);

  const handleStatusChange = async (newStatus: EventStatus) => {
    try {
      const updated = await organizerService.updateEventStatus(eventId, newStatus);
      setEvent(updated);
      showToast({ type: 'success', title: `Event status set to ${newStatus}` });
    } catch (err) {
      showToast({ type: 'error', title: 'Status update failed', description: extractErrorMessage(err) });
    }
  };

  const handleAddSession = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingSession(true);
    try {
      await organizerService.createSession(eventId, {
        title: sessionForm.title,
        speakerName: sessionForm.speakerName,
        startTime: new Date(sessionForm.startTime).toISOString(),
        endTime: new Date(sessionForm.endTime).toISOString(),
        venue: sessionForm.venue,
        trackCategory: sessionForm.trackCategory || undefined,
        description: sessionForm.description || undefined,
      });
      showToast({ type: 'success', title: 'Schedule session added' });
      setSessionForm((prev) => ({ ...prev, title: '', speakerName: '', trackCategory: '', description: '' }));
      setSessions(await eventService.getSchedule(eventId));
    } catch (err) {
      showToast({ type: 'error', title: 'Failed to add session', description: extractErrorMessage(err) });
    } finally {
      setSavingSession(false);
    }
  };

  const handleDeleteSession = async (sessionId: number) => {
    try {
      await organizerService.deleteSession(eventId, sessionId);
      setSessions((prev) => prev.filter((s) => s.id !== sessionId));
      showToast({ type: 'success', title: 'Session removed' });
    } catch (err) {
      showToast({ type: 'error', title: 'Delete failed', description: extractErrorMessage(err) });
    }
  };

  const handleSaveAnnouncement = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingAnn(true);
    try {
      if (editingAnn) {
        await organizerService.updateAnnouncement(eventId, editingAnn.id, annForm);
        showToast({ type: 'success', title: 'Announcement updated' });
      } else {
        await organizerService.createAnnouncement(eventId, annForm);
        showToast({
          type: 'success',
          title: annForm.published ? 'Announcement published to participants' : 'Draft announcement saved',
        });
      }
      setEditingAnn(null);
      setAnnForm({ title: '', message: '', published: true });
      setAnnouncements(await organizerService.getAnnouncements(eventId));
    } catch (err) {
      showToast({ type: 'error', title: 'Announcement error', description: extractErrorMessage(err) });
    } finally {
      setSavingAnn(false);
    }
  };

  const handleDeleteAnnouncement = async (annId: number) => {
    try {
      await organizerService.deleteAnnouncement(eventId, annId);
      setAnnouncements((prev) => prev.filter((a) => a.id !== annId));
      showToast({ type: 'success', title: 'Announcement deleted' });
    } catch (err) {
      showToast({ type: 'error', title: 'Delete failed', description: extractErrorMessage(err) });
    }
  };

  if (loading || !event) return <Skeleton className="h-96 w-full" />;

  const statusMeta = eventStatusMeta(event.status);

  return (
    <div className="space-y-6">
      <div>
        <button
          onClick={() => navigate('/organizer/events')}
          className="mb-3 inline-flex items-center gap-1.5 text-xs font-medium text-[#64748B] hover:text-[#0F172A]"
        >
          <ArrowLeft className="h-3.5 w-3.5" />
          Back to Manage Events
        </button>

        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4">
          <div>
            <div className="flex items-center gap-2.5">
              <h1 className="text-2xl font-bold tracking-tight text-[#0F172A]">{event.name}</h1>
              <Badge variant={statusMeta.variant}>{statusMeta.label}</Badge>
            </div>
            <p className="mt-1 text-sm text-[#64748B]">
              {formatDateTime(event.startDateTime)} · {event.venue} · {event.confirmedSeats}/{event.maxParticipants}{' '}
              confirmed seats
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <Button
              size="sm"
              variant="outline"
              icon={<Edit className="h-3.5 w-3.5" />}
              onClick={() => navigate(`/organizer/events/${event.id}/edit`)}
            >
              Edit Event
            </Button>
            <Button
              size="sm"
              variant="outline"
              icon={<QrCode className="h-3.5 w-3.5" />}
              onClick={() => navigate(`/organizer/check-in?eventId=${event.id}`)}
            >
              Open Check-In
            </Button>
            {event.status === 'DRAFT' && (
              <Button size="sm" onClick={() => handleStatusChange('PUBLISHED')}>
                Publish Event
              </Button>
            )}
            {event.status === 'PUBLISHED' && (
              <Button size="sm" variant="outline" onClick={() => handleStatusChange('REGISTRATION_CLOSED')}>
                Close Registration
              </Button>
            )}
            {event.status === 'REGISTRATION_CLOSED' && (
              <Button size="sm" variant="outline" onClick={() => handleStatusChange('PUBLISHED')}>
                Reopen Registration
              </Button>
            )}
            {(event.status === 'DRAFT' || event.status === 'PUBLISHED' || event.status === 'REGISTRATION_CLOSED') && (
              <Button size="sm" variant="danger" onClick={() => setCancelModalOpen(true)}>
                Cancel Event
              </Button>
            )}
          </div>
        </div>
      </div>

      {event.status === 'CANCELLED' && (
        <div className="flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-900">
          <AlertTriangle className="h-5 w-5 shrink-0 mt-0.5 text-[#EF4444]" />
          <div>
            <p className="font-semibold">
              Event Cancelled {event.cancelledAt ? `on ${formatDateTime(event.cancelledAt)}` : ''}
            </p>
            {event.cancellationReason && (
              <p className="mt-1 text-xs text-red-800">Reason: {event.cancellationReason}</p>
            )}
          </div>
        </div>
      )}

      {/* Tabs */}
      <div className="flex flex-wrap gap-2 border-b border-slate-200 pb-3">
        {[
          { id: 'participants', label: `Participants (${registrations.length})`, icon: Users },
          { id: 'waitlist', label: `Waitlist Queue (${waitlist.length})`, icon: Clock },
          { id: 'schedule', label: `Schedule (${sessions.length})`, icon: Clock },
          { id: 'announcements', label: `Announcements (${announcements.length})`, icon: Megaphone },
          { id: 'analytics', label: 'Analytics', icon: BarChart3 },
        ].map((t) => {
          const Icon = t.icon;
          const active = tab === t.id;
          return (
            <button
              key={t.id}
              onClick={() => setTab(t.id as Tab)}
              className={`inline-flex items-center gap-1.5 rounded-lg px-3.5 py-2 text-xs font-semibold transition-colors ${
                active
                  ? 'bg-[#635BFF] text-white'
                  : 'bg-white border border-slate-200 text-[#64748B] hover:text-[#0F172A]'
              }`}
            >
              <Icon className="h-3.5 w-3.5" />
              {t.label}
            </button>
          );
        })}
      </div>

      {/* PARTICIPANTS TAB */}
      {tab === 'participants' && (
        <div className="space-y-4">
          <Card className="p-4 flex flex-col md:flex-row gap-3 items-stretch md:items-center justify-between">
            <div className="flex flex-1 flex-wrap gap-3">
              <div className="relative flex-1 min-w-[200px]">
                <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
                <input
                  type="text"
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  placeholder="Search participant, team, or email..."
                  className="w-full rounded-lg border border-slate-200 pl-9 pr-3 py-2 text-sm focus:border-[#635BFF] focus:outline-none"
                />
              </div>
              <div className="w-40">
                <Select
                  value={statusFilter}
                  onChange={(e) => setStatusFilter(e.target.value)}
                  options={[
                    { label: 'All Statuses', value: '' },
                    { label: 'Confirmed', value: 'REGISTERED' },
                    { label: 'Waitlisted', value: 'WAITLISTED' },
                    { label: 'Cancelled', value: 'CANCELLED' },
                  ]}
                />
              </div>
              <div className="w-40">
                <Select
                  value={typeFilter}
                  onChange={(e) => setTypeFilter(e.target.value)}
                  options={[
                    { label: 'All Types', value: '' },
                    { label: 'Individual', value: 'INDIVIDUAL' },
                    { label: 'Team', value: 'TEAM' },
                  ]}
                />
              </div>
            </div>
            <Button
              variant="outline"
              size="sm"
              icon={<Download className="h-3.5 w-3.5" />}
              onClick={() => organizerService.exportCsv(eventId)}
            >
              Export CSV
            </Button>
          </Card>

          <Table headers={['Captain / Registrant', 'Type & Team', 'Seats', 'Status', 'Refund Status', 'Check-in Progress', 'Details']}>
            {registrations.length === 0 ? (
              <tr>
                <td colSpan={7} className="px-4 py-10 text-center text-xs text-[#64748B]">
                  No registrations match the current filters.
                </td>
              </tr>
            ) : (
              registrations.map((reg) => {
                const meta = registrationStatusMeta(reg.status);
                const rMeta = refundStatusMeta(reg.refundStatus);
                const checkedCount = reg.attendees.filter((a) => a.checkedInAt).length;
                return (
                  <tr key={reg.id} className="hover:bg-slate-50/60">
                    <td className="px-4 py-3.5">
                      <p className="text-sm font-semibold text-[#0F172A]">{reg.captainName}</p>
                      <p className="text-xs text-[#64748B]">{reg.captainEmail}</p>
                    </td>
                    <td className="px-4 py-3.5 text-xs">
                      <p className="font-medium text-[#0F172A]">{reg.registrationType}</p>
                      {reg.teamName && <p className="text-[#64748B]">Team: {reg.teamName}</p>}
                    </td>
                    <td className="px-4 py-3.5 text-xs font-semibold text-[#0F172A]">{reg.seatCount}</td>
                    <td className="px-4 py-3.5">
                      <Badge variant={meta.variant}>
                        {meta.label}
                        {reg.waitlistPosition ? ` #${reg.waitlistPosition}` : ''}
                      </Badge>
                    </td>
                    <td className="px-4 py-3.5">
                      {reg.refundStatus !== 'NONE' ? (
                        <Badge variant={rMeta.variant}>{rMeta.label}</Badge>
                      ) : (
                        <span className="text-xs text-slate-400">—</span>
                      )}
                    </td>
                    <td className="px-4 py-3.5 text-xs text-[#64748B]">
                      {reg.status === 'REGISTERED' ? `${checkedCount} / ${reg.seatCount} checked in` : '—'}
                    </td>
                    <td className="px-4 py-3.5">
                      <Button size="sm" variant="outline" onClick={() => setDetailReg(reg)}>
                        View Tickets
                      </Button>
                    </td>
                  </tr>
                );
              })
            )}
          </Table>
        </div>
      )}

      {/* WAITLIST TAB */}
      {tab === 'waitlist' && (
        <Card className="p-6 space-y-4">
          <div className="rounded-xl border border-amber-200 bg-amber-50 p-3.5 text-xs text-amber-900">
            <strong>FIFO Promotion Policy:</strong> Waitlisted entries are promoted automatically when confirmed
            registrations cancel. Teams are only promoted when available seats fit the entire team, preserving queue
            order.
          </div>
          {waitlist.length === 0 ? (
            <p className="text-sm text-[#64748B]">The waitlist queue is currently empty.</p>
          ) : (
            <Table headers={['Position', 'Registrant', 'Type', 'Seats Needed', 'Joined At']}>
              {waitlist.map((w) => (
                <tr key={w.id}>
                  <td className="px-4 py-3 font-mono text-xs font-bold text-[#635BFF]">#{w.waitlistPosition}</td>
                  <td className="px-4 py-3">
                    <p className="text-sm font-semibold text-[#0F172A]">{w.captainName}</p>
                    <p className="text-xs text-[#64748B]">{w.captainEmail}</p>
                  </td>
                  <td className="px-4 py-3 text-xs">
                    {w.registrationType} {w.teamName ? `(${w.teamName})` : ''}
                  </td>
                  <td className="px-4 py-3 text-xs font-semibold">{w.seatCount}</td>
                  <td className="px-4 py-3 text-xs text-[#64748B]">{formatDateTime(w.createdAt)}</td>
                </tr>
              ))}
            </Table>
          )}
        </Card>
      )}

      {/* SCHEDULE TAB */}
      {tab === 'schedule' && (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          <Card className="lg:col-span-5 p-6">
            <h2 className="text-base font-semibold text-[#0F172A] mb-4">Add Schedule Session</h2>
            <form onSubmit={handleAddSession} className="space-y-3">
              <Input
                label="Session Title"
                required
                value={sessionForm.title}
                onChange={(e) => setSessionForm((p) => ({ ...p, title: e.target.value }))}
              />
              <Input
                label="Speaker Name"
                required
                value={sessionForm.speakerName}
                onChange={(e) => setSessionForm((p) => ({ ...p, speakerName: e.target.value }))}
              />
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <Input
                  label="Start Time"
                  type="datetime-local"
                  required
                  value={sessionForm.startTime}
                  onChange={(e) => setSessionForm((p) => ({ ...p, startTime: e.target.value }))}
                />
                <Input
                  label="End Time"
                  type="datetime-local"
                  required
                  value={sessionForm.endTime}
                  onChange={(e) => setSessionForm((p) => ({ ...p, endTime: e.target.value }))}
                />
              </div>
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <Input
                  label="Room / Venue"
                  required
                  value={sessionForm.venue}
                  onChange={(e) => setSessionForm((p) => ({ ...p, venue: e.target.value }))}
                />
                <Input
                  label="Track"
                  placeholder="Keynote / Lab"
                  value={sessionForm.trackCategory}
                  onChange={(e) => setSessionForm((p) => ({ ...p, trackCategory: e.target.value }))}
                />
              </div>
              <Textarea
                label="Description"
                rows={2}
                value={sessionForm.description}
                onChange={(e) => setSessionForm((p) => ({ ...p, description: e.target.value }))}
              />
              <Button type="submit" loading={savingSession} icon={<Plus className="h-4 w-4" />} className="w-full">
                Add Session
              </Button>
            </form>
          </Card>

          <Card className="lg:col-span-7 p-6">
            <h2 className="text-base font-semibold text-[#0F172A] mb-4">Event Timetable</h2>
            {sessions.length === 0 ? (
              <p className="text-xs text-[#64748B]">No schedule sessions created yet.</p>
            ) : (
              <div className="space-y-3">
                {sessions.map((s) => (
                  <div
                    key={s.id}
                    className="flex items-start justify-between gap-3 rounded-xl border border-slate-200 p-4"
                  >
                    <div>
                      <div className="flex items-center gap-2">
                        <span className="font-mono text-xs font-semibold text-[#635BFF]">
                          {formatTimeOnly(s.startTime)} – {formatTimeOnly(s.endTime)}
                        </span>
                        {s.trackCategory && <Badge variant="neutral">{s.trackCategory}</Badge>}
                      </div>
                      <p className="mt-1 text-sm font-semibold text-[#0F172A]">{s.title}</p>
                      <p className="text-xs text-[#64748B]">
                        {s.speakerName} · {s.venue}
                      </p>
                      {s.description && <p className="mt-1 text-xs text-[#64748B]">{s.description}</p>}
                    </div>
                    <button
                      onClick={() => handleDeleteSession(s.id)}
                      className="text-slate-400 hover:text-[#EF4444]"
                      aria-label="Delete session"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                ))}
              </div>
            )}
          </Card>
        </div>
      )}

      {/* ANNOUNCEMENTS TAB */}
      {tab === 'announcements' && (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
          <Card className="lg:col-span-5 p-6">
            <h2 className="text-base font-semibold text-[#0F172A] mb-4">
              {editingAnn ? 'Edit Announcement' : 'Create Announcement'}
            </h2>
            <form onSubmit={handleSaveAnnouncement} className="space-y-3">
              <Input
                label="Title"
                required
                value={annForm.title}
                onChange={(e) => setAnnForm((p) => ({ ...p, title: e.target.value }))}
              />
              <Textarea
                label="Message"
                rows={4}
                required
                value={annForm.message}
                onChange={(e) => setAnnForm((p) => ({ ...p, message: e.target.value }))}
              />
              <label className="inline-flex items-center gap-2 text-xs font-medium text-[#0F172A] cursor-pointer">
                <input
                  type="checkbox"
                  checked={annForm.published}
                  onChange={(e) => setAnnForm((p) => ({ ...p, published: e.target.checked }))}
                  className="h-4 w-4 rounded border-slate-300 text-[#635BFF]"
                />
                Publish immediately & notify active participants
              </label>
              <div className="flex gap-2">
                {editingAnn && (
                  <Button
                    type="button"
                    variant="outline"
                    onClick={() => {
                      setEditingAnn(null);
                      setAnnForm({ title: '', message: '', published: true });
                    }}
                  >
                    Cancel
                  </Button>
                )}
                <Button type="submit" loading={savingAnn} className="flex-1">
                  {editingAnn ? 'Update Announcement' : 'Save Announcement'}
                </Button>
              </div>
            </form>
          </Card>

          <Card className="lg:col-span-7 p-6">
            <h2 className="text-base font-semibold text-[#0F172A] mb-4">Event Announcements</h2>
            {announcements.length === 0 ? (
              <p className="text-xs text-[#64748B]">No announcements created yet.</p>
            ) : (
              <div className="space-y-3">
                {announcements.map((a) => (
                  <div key={a.id} className="rounded-xl border border-slate-200 p-4">
                    <div className="flex items-start justify-between gap-3">
                      <div>
                        <div className="flex items-center gap-2">
                          <h3 className="text-sm font-semibold text-[#0F172A]">{a.title}</h3>
                          <Badge variant={a.published ? 'success' : 'neutral'}>
                            {a.published ? 'Published' : 'Draft'}
                          </Badge>
                        </div>
                        <p className="mt-1 text-xs text-[#64748B] leading-relaxed">{a.message}</p>
                        <p className="mt-1.5 text-[11px] text-slate-400">
                          {formatDateTime(a.publishedAt || a.createdAt)}
                        </p>
                      </div>
                      <div className="flex items-center gap-2">
                        <button
                          onClick={() => {
                            setEditingAnn(a);
                            setAnnForm({ title: a.title, message: a.message, published: a.published });
                          }}
                          className="text-xs font-medium text-[#635BFF] hover:underline"
                        >
                          Edit
                        </button>
                        <button
                          onClick={() => handleDeleteAnnouncement(a.id)}
                          className="text-slate-400 hover:text-[#EF4444]"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </Card>
        </div>
      )}

      {/* ANALYTICS TAB */}
      {tab === 'analytics' && analytics && (
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
          {[
            { label: 'Max Capacity', value: analytics.maxParticipants },
            { label: 'Confirmed Seats', value: analytics.confirmedSeats },
            { label: 'Available Seats', value: analytics.availableSeats },
            { label: 'Checked-In Attendees', value: analytics.checkedInCount },
            { label: 'Attendance Rate', value: `${analytics.attendanceRatePercent}%` },
            { label: 'Individual Regs', value: analytics.individualRegistrations },
            { label: 'Team Regs', value: analytics.teamRegistrations },
            { label: 'Waitlisted Seats', value: analytics.waitlistedSeats },
            { label: 'Cancelled Regs', value: analytics.cancelledRegistrations },
            { label: 'Refunds Not Required', value: analytics.refundsNotRequired },
            { label: 'Refunds Pending', value: analytics.refundsPending },
            { label: 'Refunds Processed', value: analytics.refundsProcessed },
            { label: 'Pending Refund Amount', value: formatCurrencyFromPaise(analytics.pendingRefundAmountPaise, event.currency) },
          ].map((stat) => (
            <Card key={stat.label} className="p-5">
              <p className="text-xs font-medium text-[#64748B]">{stat.label}</p>
              <p className="mt-2 text-2xl font-bold text-[#0F172A]">{stat.value}</p>
            </Card>
          ))}
        </div>
      )}

      {/* Registration Details Modal */}
      <Modal
        open={!!detailReg}
        onClose={() => setDetailReg(null)}
        title={detailReg?.teamName ? `Team: ${detailReg.teamName}` : `Registration #${detailReg?.id}`}
        subtitle={detailReg ? `Captain: ${detailReg.captainName} (${detailReg.captainEmail})` : undefined}
        maxWidthClass="max-w-xl"
      >
        {detailReg && (
          <div className="space-y-3">
            {detailReg.attendees.map((att) => (
              <div
                key={att.id}
                className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 rounded-xl border border-slate-200 p-3.5"
              >
                <div>
                  <p className="text-sm font-semibold text-[#0F172A]">{att.fullName}</p>
                  <p className="text-xs text-[#64748B]">{att.email}</p>
                  {att.ticketCode && (
                    <p className="mt-1 font-mono text-[11px] text-[#635BFF]">{att.ticketCode}</p>
                  )}
                </div>
                <div>
                  {att.checkedInAt ? (
                    <Badge variant="success">Checked in {formatDateTime(att.checkedInAt)}</Badge>
                  ) : (
                    <Badge variant="neutral">Not checked in</Badge>
                  )}
                </div>
              </div>
            ))}
          </div>
        )}
      </Modal>

      <CancelEventModal
        event={cancelModalOpen ? event : null}
        onClose={() => setCancelModalOpen(false)}
        onCancelled={() => {
          loadCore();
          loadRegistrations();
        }}
      />
    </div>
  );
};
