import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Calendar,
  CheckCircle2,
  Clock,
  Users,
  UserCheck,
  XCircle,
  PlusCircle,
  BarChart3,
} from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
  AreaChart,
  Area,
  Legend,
} from 'recharts';
import { OrganizerOverview } from '../../types';
import { organizerService } from '../../services/organizerService';
import { Card } from '../../components/ui/Card';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';
import { Skeleton } from '../../components/ui/Skeleton';
import { eventStatusMeta, formatCurrencyFromPaise, formatDateTime, registrationStatusMeta } from '../../utils/formatters';

export const OrganizerOverviewPage: React.FC = () => {
  const [data, setData] = useState<OrganizerOverview | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    organizerService
      .getOverview()
      .then(setData)
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return (
      <div className="space-y-6">
        <Skeleton className="h-10 w-72" />
        <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
          {[1, 2, 3, 4].map((i) => (
            <Skeleton key={i} className="h-24 w-full" />
          ))}
        </div>
        <Skeleton className="h-72 w-full" />
      </div>
    );
  }

  if (!data) return null;

  const kpis = [
    { label: 'Total Events', value: data.totalEvents, icon: Calendar, color: 'text-[#635BFF]' },
    { label: 'Published Events', value: data.publishedEvents, icon: CheckCircle2, color: 'text-[#10B981]' },
    { label: 'Total Registrations', value: data.totalRegistrations, icon: BarChart3, color: 'text-[#635BFF]' },
    { label: 'Confirmed Attendees', value: data.confirmedParticipants, icon: Users, color: 'text-[#10B981]' },
    { label: 'Waitlisted Seats', value: data.waitlistedParticipants, icon: Clock, color: 'text-[#F59E0B]' },
    { label: 'Cancelled Regs', value: data.cancelledRegistrations, icon: XCircle, color: 'text-[#EF4444]' },
    { label: 'Checked-In Count', value: data.attendanceCount, icon: UserCheck, color: 'text-[#635BFF]' },
  ];

  return (
    <div className="space-y-8">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-[#0F172A]">Organizer Overview</h1>
          <p className="mt-1 text-sm text-[#64748B]">
            Real-time registration metrics, capacity utilization, and attendance across your events.
          </p>
        </div>
        <Link to="/organizer/events/new">
          <Button icon={<PlusCircle className="h-4 w-4" />}>Create Event</Button>
        </Link>
      </div>

      <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
        {kpis.map((k) => {
          const Icon = k.icon;
          return (
            <Card key={k.label} className="p-4">
              <div className="flex items-center justify-between">
                <span className="text-xs font-medium text-[#64748B]">{k.label}</span>
                <Icon className={`h-4 w-4 ${k.color}`} />
              </div>
              <p className="mt-2.5 text-2xl font-bold tracking-tight text-[#0F172A]">{k.value}</p>
            </Card>
          );
        })}
      </div>

      {/* Cancellation & Refund Summary */}
      <Card className="p-6">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 mb-4">
          <div>
            <h2 className="text-base font-semibold text-[#0F172A]">Cancellation & Refund Summary</h2>
            <p className="text-xs text-[#64748B]">
              Tracks cancelled events, affected registrations, and refund eligibility (no payment gateway active; free events require no refund).
            </p>
          </div>
          <Badge variant="neutral">Gateway: Ready for Razorpay</Badge>
        </div>
        <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-6">
          <div className="rounded-xl border border-slate-200 bg-[#F8FAFC] p-3.5">
            <p className="text-[11px] font-medium text-[#64748B]">Cancelled Events</p>
            <p className="mt-1.5 text-xl font-bold text-[#0F172A]">{data.cancellationSummary.cancelledEventsCount}</p>
          </div>
          <div className="rounded-xl border border-slate-200 bg-[#F8FAFC] p-3.5">
            <p className="text-[11px] font-medium text-[#64748B]">Cancelled Regs</p>
            <p className="mt-1.5 text-xl font-bold text-[#0F172A]">{data.cancellationSummary.cancelledRegistrationsCount}</p>
          </div>
          <div className="rounded-xl border border-slate-200 bg-[#F8FAFC] p-3.5">
            <p className="text-[11px] font-medium text-[#64748B]">Not Required (Free)</p>
            <p className="mt-1.5 text-xl font-bold text-[#0F172A]">{data.cancellationSummary.refundsNotRequiredCount}</p>
          </div>
          <div className="rounded-xl border border-slate-200 bg-[#F8FAFC] p-3.5">
            <p className="text-[11px] font-medium text-[#64748B]">Refunds Pending</p>
            <p className="mt-1.5 text-xl font-bold text-[#F59E0B]">{data.cancellationSummary.refundsPendingCount}</p>
          </div>
          <div className="rounded-xl border border-slate-200 bg-[#F8FAFC] p-3.5">
            <p className="text-[11px] font-medium text-[#64748B]">Refunds Processed</p>
            <p className="mt-1.5 text-xl font-bold text-[#10B981]">{data.cancellationSummary.refundsProcessedCount}</p>
          </div>
          <div className="rounded-xl border border-slate-200 bg-[#F8FAFC] p-3.5">
            <p className="text-[11px] font-medium text-[#64748B]">Pending Amount</p>
            <p className="mt-1.5 text-xl font-bold text-[#0F172A]">
              {formatCurrencyFromPaise(data.cancellationSummary.pendingRefundAmountPaise)}
            </p>
          </div>
        </div>
      </Card>

      {/* Charts */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        <Card className="lg:col-span-7 p-6">
          <h2 className="text-base font-semibold text-[#0F172A] mb-1">Event-Wise Capacity & Attendance</h2>
          <p className="text-xs text-[#64748B] mb-5">Confirmed seats vs checked-in attendees per event</p>
          {data.eventComparisons.length === 0 ? (
            <div className="h-64 flex items-center justify-center text-xs text-[#64748B]">
              Create an event to visualize registration comparisons.
            </div>
          ) : (
            <div className="h-72 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={data.eventComparisons}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                  <XAxis
                    dataKey="eventName"
                    tick={{ fontSize: 11, fill: '#64748B' }}
                    tickFormatter={(v: string) => (v.length > 16 ? `${v.slice(0, 14)}…` : v)}
                  />
                  <YAxis tick={{ fontSize: 11, fill: '#64748B' }} allowDecimals={false} />
                  <Tooltip />
                  <Legend wrapperStyle={{ fontSize: '12px' }} />
                  <Bar dataKey="confirmedSeats" name="Confirmed Seats" fill="#635BFF" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="checkedInCount" name="Checked In" fill="#10B981" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="waitlistedSeats" name="Waitlisted" fill="#F59E0B" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </Card>

        <Card className="lg:col-span-5 p-6">
          <h2 className="text-base font-semibold text-[#0F172A] mb-1">Registration Activity</h2>
          <p className="text-xs text-[#64748B] mb-5">Daily registrations & total attendee seats</p>
          {data.registrationActivity.length === 0 ? (
            <div className="h-64 flex items-center justify-center text-xs text-[#64748B]">
              No registration activity recorded yet.
            </div>
          ) : (
            <div className="h-72 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <AreaChart data={data.registrationActivity}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" />
                  <XAxis dataKey="date" tick={{ fontSize: 11, fill: '#64748B' }} />
                  <YAxis tick={{ fontSize: 11, fill: '#64748B' }} allowDecimals={false} />
                  <Tooltip />
                  <Area
                    type="monotone"
                    dataKey="attendees"
                    name="Attendee Seats"
                    stroke="#635BFF"
                    fill="#635BFF"
                    fillOpacity={0.15}
                  />
                  <Area
                    type="monotone"
                    dataKey="registrations"
                    name="Registrations"
                    stroke="#10B981"
                    fill="#10B981"
                    fillOpacity={0.12}
                  />
                </AreaChart>
              </ResponsiveContainer>
            </div>
          )}
        </Card>
      </div>

      {/* Upcoming Events & Recent Registrations */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        <Card className="lg:col-span-6 p-6">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-base font-semibold text-[#0F172A]">Upcoming Events</h2>
            <Link to="/organizer/events" className="text-xs font-medium text-[#635BFF] hover:underline">
              Manage all
            </Link>
          </div>
          {data.upcomingEvents.length === 0 ? (
            <p className="text-xs text-[#64748B]">No upcoming events scheduled.</p>
          ) : (
            <div className="space-y-3">
              {data.upcomingEvents.map((ev) => {
                const meta = eventStatusMeta(ev.status);
                return (
                  <Link
                    key={ev.id}
                    to={`/organizer/events/${ev.id}/manage`}
                    className="flex items-center justify-between gap-3 rounded-xl border border-slate-200 p-3.5 hover:border-[#635BFF]/40 transition-colors"
                  >
                    <div className="min-w-0">
                      <p className="truncate text-sm font-semibold text-[#0F172A]">{ev.name}</p>
                      <p className="mt-0.5 text-xs text-[#64748B]">{formatDateTime(ev.startDateTime)}</p>
                    </div>
                    <div className="flex items-center gap-2 shrink-0">
                      <span className="text-xs font-medium text-[#0F172A]">
                        {ev.confirmedSeats}/{ev.maxParticipants}
                      </span>
                      <Badge variant={meta.variant}>{meta.label}</Badge>
                    </div>
                  </Link>
                );
              })}
            </div>
          )}
        </Card>

        <Card className="lg:col-span-6 p-6">
          <h2 className="text-base font-semibold text-[#0F172A] mb-4">Recent Registrations</h2>
          {data.recentRegistrations.length === 0 ? (
            <p className="text-xs text-[#64748B]">No registrations yet.</p>
          ) : (
            <div className="space-y-3">
              {data.recentRegistrations.map((reg) => {
                const meta = registrationStatusMeta(reg.status);
                return (
                  <div
                    key={reg.id}
                    className="flex items-center justify-between gap-3 rounded-xl border border-slate-200 p-3.5"
                  >
                    <div className="min-w-0">
                      <p className="truncate text-sm font-semibold text-[#0F172A]">
                        {reg.captainName}{' '}
                        {reg.teamName ? <span className="text-xs font-normal text-[#64748B]">({reg.teamName})</span> : null}
                      </p>
                      <p className="truncate text-xs text-[#64748B]">
                        {reg.eventName} · {reg.seatCount} seat(s)
                      </p>
                    </div>
                    <Badge variant={meta.variant}>{meta.label}</Badge>
                  </div>
                );
              })}
            </div>
          )}
        </Card>
      </div>
    </div>
  );
};
