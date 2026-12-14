import React, { useEffect, useState } from 'react';
import { AlertTriangle } from 'lucide-react';
import { EventItem } from '../../types';
import { organizerService } from '../../services/organizerService';
import { useToast } from '../../context/ToastContext';
import { Modal } from '../ui/Modal';
import { Textarea } from '../ui/Input';
import { Button } from '../ui/Button';
import { extractErrorMessage } from '../../utils/formatters';

interface CancelEventModalProps {
  event: EventItem | null;
  onClose: () => void;
  onCancelled: (updated: EventItem) => void;
}

export const CancelEventModal: React.FC<CancelEventModalProps> = ({
  event,
  onClose,
  onCancelled,
}) => {
  const { showToast } = useToast();
  const [reason, setReason] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (event) {
      setReason('');
      setError(null);
    }
  }, [event]);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!event) return;
    const trimmed = reason.trim();
    if (trimmed.length < 5) {
      setError('Please enter a cancellation reason (at least 5 characters).');
      return;
    }

    setSubmitting(true);
    setError(null);
    try {
      const updated = await organizerService.cancelEvent(event.id, trimmed);
      showToast({
        type: 'warning',
        title: `Event cancelled: ${updated.name}`,
        description: 'Active registrations were updated and participants have been notified.',
      });
      onCancelled(updated);
      onClose();
    } catch (err) {
      const msg = extractErrorMessage(err);
      setError(msg);
      showToast({ type: 'error', title: 'Cancellation failed', description: msg });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      open={!!event}
      onClose={onClose}
      title="Cancel Event"
      subtitle={event?.name}
    >
      <form onSubmit={handleSubmit} className="space-y-4">
        <div className="flex items-start gap-2.5 rounded-xl border border-red-200 bg-red-50 p-3 text-xs text-red-800 leading-relaxed">
          <AlertTriangle className="h-4 w-4 shrink-0 mt-0.5 text-[#EF4444]" />
          <div>
            <p className="font-semibold">This action cannot be undone</p>
            <p className="mt-0.5">
              Cancelling this event will block new registrations, mark active confirmed and waitlisted
              registrations as cancelled, notify all affected participants, and set refund tracking
              ({event?.registrationType === 'PAID' ? 'PENDING for captured payments' : 'NOT_REQUIRED for this free event'}).
            </p>
          </div>
        </div>

        <Textarea
          label="Cancellation Reason (Required)"
          rows={3}
          placeholder="e.g. Auditorium maintenance conflict — rescheduling next month."
          value={reason}
          onChange={(e) => {
            setReason(e.target.value);
            if (error) setError(null);
          }}
          error={error || undefined}
          required
        />

        <div className="flex justify-end gap-2 pt-2">
          <Button type="button" variant="outline" onClick={onClose}>
            Keep Event
          </Button>
          <Button type="submit" variant="danger" loading={submitting}>
            Confirm Event Cancellation
          </Button>
        </div>
      </form>
    </Modal>
  );
};
