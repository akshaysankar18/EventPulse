import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Calendar, Ticket, Users, XCircle, ReceiptText } from 'lucide-react';
import { Registration } from '../../types';
import { registrationService } from '../../services/registrationService';
import { useToast } from '../../context/ToastContext';
import { Card } from '../../components/ui/Card';
import { Table } from '../../components/ui/Table';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';
import { Modal } from '../../components/ui/Modal';
import { Skeleton } from '../../components/ui/Skeleton';
import { EmptyState } from '../../components/ui/EmptyState';
import {
  extractErrorMessage,
  formatCurrencyFromPaise,
  formatDateTime,
  refundStatusMeta,
  registrationStatusMeta,
} from '../../utils/formatters';

export const MyEventsPage: React.FC = () => {
  const { showToast } = useToast();
  const [registrations, setRegistrations] = useState<Registration[]>([]);
  const [loading, setLoading] = useState(true);
  const [cancelTarget, setCancelTarget] = useState<Registration | null>(null);
  const [cancelling, setCancelling] = useState(false);

  const load = () => {
    setLoading(true);
    registrationService
      .getMyRegistrations()
      .then(setRegistrations)
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []);

  const handleConfirmCancel = async () => {
    if (!cancelTarget) return;
    setCancelling(true);
    try {
      await registrationService.cancelRegistration(cancelTarget.id);
      showToast({
        type: 'success',
        title: 'Registration cancelled',
        description: 'Your seats have been released and any eligible waitlisted entry has been promoted.',
      });
      setCancelTarget(null);
      load();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Cancellation failed',
        description: extractErrorMessage(err),
      });
    } finally {
      setCancelling(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-[#0F172A]">My Events</h1>
        <p className="mt-1 text-sm text-[#64748B]">
          View your confirmed, waitlisted, and past registrations across all EventPulse events.
        </p>
      </div>

      {loading ? (
        <Skeleton className="h-64 w-full" />
      ) : registrations.length === 0 ? (
        <EmptyState
          icon={<Calendar className="h-6 w-6" />}
          title="No event registrations yet"
          description="When you register for an event individually or with a team, it will appear here."
          action={
            <Link to="/events">
              <Button>Explore Events</Button>
            </Link>
          }
        />
      ) : (
        <>
          <Table headers={['Event', 'Date & Venue', 'Type & Seats', 'Status', 'Refund Status', 'Tickets', 'Actions']}>
            {registrations.map((reg) => {
              const meta = registrationStatusMeta(reg.status);
              const rMeta = refundStatusMeta(reg.refundStatus);
              return (
                <tr key={reg.id} className="hover:bg-slate-50/60">
                  <td className="px-4 py-4">
                    <Link
                      to={`/events/${reg.eventSlug || reg.eventId}`}
                      className="font-semibold text-[#0F172A] hover:text-[#635BFF]"
                    >
                      {reg.eventName}
                    </Link>
                    {reg.teamName && (
                      <p className="mt-0.5 text-xs text-[#64748B]">Team: {reg.teamName}</p>
                    )}
                    {reg.eventStatus === 'CANCELLED' && reg.eventCancellationReason && (
                      <p className="mt-1 text-xs text-red-600">
                        Event cancelled: {reg.eventCancellationReason}
                      </p>
                    )}
                  </td>
                  <td className="px-4 py-4 text-xs text-[#64748B]">
                    <p className="font-medium text-[#0F172A]">{formatDateTime(reg.eventStartDateTime)}</p>
                    <p className="mt-0.5">{reg.eventVenue}</p>
                  </td>
                  <td className="px-4 py-4 text-xs">
                    <div className="inline-flex items-center gap-1.5 font-medium text-[#0F172A]">
                      <Users className="h-3.5 w-3.5 text-[#64748B]" />
                      {reg.registrationType} ({reg.seatCount})
                    </div>
                  </td>
                  <td className="px-4 py-4">
                    <Badge variant={meta.variant}>
                      {meta.label}
                      {reg.status === 'WAITLISTED' && reg.waitlistPosition ? ` #${reg.waitlistPosition}` : ''}
                    </Badge>
                  </td>
                  <td className="px-4 py-4">
                    {reg.status === 'CANCELLED' && reg.refundStatus !== 'NONE' ? (
                      <Badge variant={rMeta.variant}>{rMeta.label}</Badge>
                    ) : (
                      <span className="text-xs text-slate-400">—</span>
                    )}
                  </td>
                  <td className="px-4 py-4 text-xs">
                    {reg.status === 'REGISTERED' ? (
                      <Link
                        to="/dashboard/tickets"
                        className="inline-flex items-center gap-1 font-medium text-[#635BFF] hover:underline"
                      >
                        <Ticket className="h-3.5 w-3.5" />
                        {reg.seatCount} QR Ticket(s)
                      </Link>
                    ) : (
                      <span className="text-slate-400">Unavailable</span>
                    )}
                  </td>
                  <td className="px-4 py-4">
                    {reg.status !== 'CANCELLED' ? (
                      <Button
                        size="sm"
                        variant="outline"
                        icon={<XCircle className="h-3.5 w-3.5 text-[#EF4444]" />}
                        onClick={() => setCancelTarget(reg)}
                      >
                        Cancel
                      </Button>
                    ) : (
                      <span className="text-xs text-slate-400">—</span>
                    )}
                  </td>
                </tr>
              );
            })}
          </Table>

          {/* Refund Details Section */}
          <Card className="p-6 space-y-4">
            <div className="flex items-center gap-2">
              <ReceiptText className="h-5 w-5 text-[#635BFF]" />
              <div>
                <h2 className="text-base font-semibold text-[#0F172A]">Refund Details</h2>
                <p className="text-xs text-[#64748B]">
                  Cancellation and refund tracking for your cancelled registrations. Free events do not require a refund.
                </p>
              </div>
            </div>

            {registrations.filter((r) => r.status === 'CANCELLED').length === 0 ? (
              <div className="rounded-xl border border-dashed border-slate-200 p-6 text-center text-xs text-[#64748B]">
                No cancelled registrations or refund records yet.
              </div>
            ) : (
              <div className="space-y-3">
                {registrations
                  .filter((r) => r.status === 'CANCELLED')
                  .map((reg) => {
                    const rMeta = refundStatusMeta(reg.refundStatus);
                    return (
                      <div
                        key={`refund-${reg.id}`}
                        className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 rounded-xl border border-slate-200 bg-[#F8FAFC] p-4"
                      >
                        <div className="space-y-1">
                          <div className="flex flex-wrap items-center gap-2">
                            <span className="text-sm font-semibold text-[#0F172A]">{reg.eventName}</span>
                            <Badge variant={rMeta.variant}>{rMeta.label}</Badge>
                            <Badge variant="neutral">
                              {reg.cancellationSource === 'EVENT_CANCELLED'
                                ? 'Cancelled by Organizer'
                                : 'Cancelled by You'}
                            </Badge>
                          </div>
                          {reg.refundReason && (
                            <p className="text-xs text-[#64748B]">{reg.refundReason}</p>
                          )}
                          <p className="text-[11px] text-slate-400">
                            Cancelled: {formatDateTime(reg.cancelledAt || reg.updatedAt)}
                            {reg.refundReference ? ` · Ref: ${reg.refundReference}` : ''}
                          </p>
                        </div>
                        <div className="text-left sm:text-right shrink-0">
                          <p className="text-xs text-[#64748B]">{reg.eventPaid ? 'Refund Amount' : 'Free Event'}</p>
                          <p className="text-sm font-bold text-[#0F172A]">
                            {reg.eventPaid
                              ? formatCurrencyFromPaise(reg.refundAmountPaise, reg.refundCurrency)
                              : 'Not Required (₹0)'}
                          </p>
                        </div>
                      </div>
                    );
                  })}
              </div>
            )}
          </Card>
        </>
      )}

      <Modal
        open={!!cancelTarget}
        onClose={() => setCancelTarget(null)}
        title="Cancel Registration?"
        subtitle={cancelTarget?.eventName}
      >
        <p className="text-sm text-[#64748B] leading-relaxed">
          Are you sure you want to cancel your{' '}
          {cancelTarget?.registrationType === 'TEAM' ? `team (${cancelTarget.seatCount} seats)` : 'individual'}{' '}
          registration? Any generated QR tickets will become invalid, and freed seats will automatically promote
          eligible waitlisted attendees.
        </p>
        <div className="mt-6 flex justify-end gap-2">
          <Button variant="outline" onClick={() => setCancelTarget(null)}>
            Keep Registration
          </Button>
          <Button variant="danger" loading={cancelling} onClick={handleConfirmCancel}>
            Confirm Cancellation
          </Button>
        </div>
      </Modal>
    </div>
  );
};
