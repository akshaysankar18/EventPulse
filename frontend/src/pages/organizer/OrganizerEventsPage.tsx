import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { PlusCircle, Edit, Settings, Trash2, Calendar } from 'lucide-react';
import { EventItem, EventStatus } from '../../types';
import { organizerService } from '../../services/organizerService';
import { useToast } from '../../context/ToastContext';
import { Table } from '../../components/ui/Table';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';
import { Modal } from '../../components/ui/Modal';
import { Skeleton } from '../../components/ui/Skeleton';
import { EmptyState } from '../../components/ui/EmptyState';
import { CancelEventModal } from '../../components/organizer/CancelEventModal';
import { categoryLabel, eventStatusMeta, extractErrorMessage, formatDateTime, formatEventFee } from '../../utils/formatters';

export const OrganizerEventsPage: React.FC = () => {
  const { showToast } = useToast();
  const navigate = useNavigate();
  const [events, setEvents] = useState<EventItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [deleteTarget, setDeleteTarget] = useState<EventItem | null>(null);
  const [cancelTarget, setCancelTarget] = useState<EventItem | null>(null);
  const [deleting, setDeleting] = useState(false);

  const load = () => {
    setLoading(true);
    organizerService
      .getEvents(0, 50)
      .then((res) => setEvents(res.content))
      .finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []);

  const handleStatusChange = async (eventId: number, status: EventStatus) => {
    try {
      await organizerService.updateEventStatus(eventId, status);
      showToast({ type: 'success', title: `Event status updated to ${status}` });
      load();
    } catch (err) {
      showToast({ type: 'error', title: 'Status update failed', description: extractErrorMessage(err) });
    }
  };

  const handleConfirmDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await organizerService.deleteDraftEvent(deleteTarget.id);
      showToast({ type: 'success', title: `Deleted "${deleteTarget.name}"` });
      setDeleteTarget(null);
      load();
    } catch (err) {
      showToast({ type: 'error', title: 'Delete failed', description: extractErrorMessage(err) });
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-[#0F172A]">Manage Events</h1>
          <p className="mt-1 text-sm text-[#64748B]">
            Create events, control registration lifecycles, and manage participants or schedules.
          </p>
        </div>
        <Button icon={<PlusCircle className="h-4 w-4" />} onClick={() => navigate('/organizer/events/new')}>
          Create Event
        </Button>
      </div>

      {loading ? (
        <Skeleton className="h-64 w-full" />
      ) : events.length === 0 ? (
        <EmptyState
          icon={<Calendar className="h-6 w-6" />}
          title="No events created yet"
          description="Create your first hackathon, workshop, or conference to start accepting registrations."
          action={
            <Button onClick={() => navigate('/organizer/events/new')}>Create Your First Event</Button>
          }
        />
      ) : (
        <Table headers={['Event', 'Schedule & Venue', 'Capacity', 'Status', 'Lifecycle & Actions']}>
          {events.map((ev) => {
            const meta = eventStatusMeta(ev.status);
            const canDelete = ev.confirmedSeats === 0 && ev.waitlistedCount === 0;
            return (
              <tr key={ev.id} className="hover:bg-slate-50/60">
                <td className="px-4 py-4">
                  <Link
                    to={`/organizer/events/${ev.id}/manage`}
                    className="font-semibold text-[#0F172A] hover:text-[#635BFF]"
                  >
                    {ev.name}
                  </Link>
                  <p className="mt-0.5 text-xs text-[#64748B]">
                    {categoryLabel(ev.category)} ·{' '}
                    <span className="font-medium text-[#0F172A]">
                      {formatEventFee(ev.registrationType, ev.registrationFee, ev.currency)}
                    </span>
                  </p>
                </td>
                <td className="px-4 py-4 text-xs text-[#64748B]">
                  <p className="font-medium text-[#0F172A]">{formatDateTime(ev.startDateTime)}</p>
                  <p className="mt-0.5 truncate max-w-[220px]">{ev.venue}</p>
                </td>
                <td className="px-4 py-4 text-xs">
                  <p className="font-semibold text-[#0F172A]">
                    {ev.confirmedSeats} / {ev.maxParticipants}
                  </p>
                  {ev.waitlistedCount > 0 && (
                    <p className="text-[#F59E0B]">{ev.waitlistedCount} waitlisted</p>
                  )}
                </td>
                <td className="px-4 py-4">
                  <Badge variant={meta.variant}>{meta.label}</Badge>
                </td>
                <td className="px-4 py-4">
                  <div className="flex flex-wrap items-center gap-1.5">
                    <Button
                      size="sm"
                      variant="outline"
                      icon={<Settings className="h-3.5 w-3.5" />}
                      onClick={() => navigate(`/organizer/events/${ev.id}/manage`)}
                    >
                      Manage
                    </Button>
                    <Button
                      size="sm"
                      variant="ghost"
                      icon={<Edit className="h-3.5 w-3.5" />}
                      onClick={() => navigate(`/organizer/events/${ev.id}/edit`)}
                    >
                      Edit
                    </Button>
                    {ev.status === 'DRAFT' && (
                      <Button size="sm" onClick={() => handleStatusChange(ev.id, 'PUBLISHED')}>
                        Publish
                      </Button>
                    )}
                    {ev.status === 'PUBLISHED' && (
                      <>
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={() => handleStatusChange(ev.id, 'REGISTRATION_CLOSED')}
                        >
                          Close Reg
                        </Button>
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={() => handleStatusChange(ev.id, 'COMPLETED')}
                        >
                          Complete
                        </Button>
                      </>
                    )}
                    {ev.status === 'REGISTRATION_CLOSED' && (
                      <>
                        <Button size="sm" variant="outline" onClick={() => handleStatusChange(ev.id, 'PUBLISHED')}>
                          Reopen
                        </Button>
                        <Button
                          size="sm"
                          variant="outline"
                          onClick={() => handleStatusChange(ev.id, 'COMPLETED')}
                        >
                          Complete
                        </Button>
                      </>
                    )}
                    {(ev.status === 'DRAFT' || ev.status === 'PUBLISHED' || ev.status === 'REGISTRATION_CLOSED') && (
                      <Button
                        size="sm"
                        variant="ghost"
                        className="text-[#EF4444]"
                        onClick={() => setCancelTarget(ev)}
                      >
                        Cancel
                      </Button>
                    )}
                    {canDelete && (
                      <Button
                        size="sm"
                        variant="ghost"
                        onClick={() => setDeleteTarget(ev)}
                        aria-label={`Delete ${ev.name}`}
                        title="Delete event"
                      >
                        <Trash2 className="h-3.5 w-3.5 text-[#EF4444]" />
                      </Button>
                    )}
                  </div>
                </td>
              </tr>
            );
          })}
        </Table>
      )}

      <Modal
        open={!!deleteTarget}
        onClose={() => setDeleteTarget(null)}
        title="Delete Event?"
        subtitle={deleteTarget?.name}
      >
        <p className="text-sm text-[#64748B] leading-relaxed">
          This permanently deletes <span className="font-semibold text-[#0F172A]">{deleteTarget?.name}</span> along
          with its schedule sessions and announcements. This action cannot be undone.
        </p>
        <div className="mt-6 flex justify-end gap-2">
          <Button variant="outline" onClick={() => setDeleteTarget(null)}>
            Keep Event
          </Button>
          <Button variant="danger" loading={deleting} onClick={handleConfirmDelete}>
            Delete Event
          </Button>
        </div>
      </Modal>

      <CancelEventModal
        event={cancelTarget}
        onClose={() => setCancelTarget(null)}
        onCancelled={() => load()}
      />
    </div>
  );
};
