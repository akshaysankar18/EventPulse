import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Download, Maximize2, QrCode, Calendar, MapPin, CheckCircle2, Clock } from 'lucide-react';
import { Ticket } from '../../types';
import { ticketService } from '../../services/ticketService';
import { useToast } from '../../context/ToastContext';
import { Card } from '../../components/ui/Card';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';
import { Modal } from '../../components/ui/Modal';
import { Skeleton } from '../../components/ui/Skeleton';
import { EmptyState } from '../../components/ui/EmptyState';
import { formatDateTime, modeLabel } from '../../utils/formatters';

export const MyTicketsPage: React.FC = () => {
  const { showToast } = useToast();
  const [tickets, setTickets] = useState<Ticket[]>([]);
  const [loading, setLoading] = useState(true);
  const [activeTicket, setActiveTicket] = useState<Ticket | null>(null);
  const [downloadingCode, setDownloadingCode] = useState<string | null>(null);

  useEffect(() => {
    ticketService
      .getMyTickets()
      .then(setTickets)
      .finally(() => setLoading(false));
  }, []);

  const handleDownload = async (ticketCode: string) => {
    setDownloadingCode(ticketCode);
    try {
      await ticketService.downloadQrPng(ticketCode);
      showToast({ type: 'success', title: 'QR Ticket downloaded' });
    } catch {
      showToast({ type: 'error', title: 'Failed to download QR PNG' });
    } finally {
      setDownloadingCode(null);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-[#0F172A]">My Digital Tickets</h1>
        <p className="mt-1 text-sm text-[#64748B]">
          Present these opaque QR passes at the venue check-in desk. Team registrations generate an individual pass
          for every attendee.
        </p>
      </div>

      {loading ? (
        <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
          {[1, 2].map((i) => (
            <Skeleton key={i} className="h-64 w-full" />
          ))}
        </div>
      ) : tickets.length === 0 ? (
        <EmptyState
          icon={<QrCode className="h-6 w-6" />}
          title="No active tickets yet"
          description="Confirmed individual and team registrations automatically issue QR tickets here."
          action={
            <Link to="/events">
              <Button>Browse Events</Button>
            </Link>
          }
        />
      ) : (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          {tickets.map((t) => (
            <Card key={t.ticketCode} className="overflow-hidden">
              <div className="flex flex-col sm:flex-row">
                {/* Left QR Panel */}
                <div className="flex flex-col items-center justify-center border-b sm:border-b-0 sm:border-r border-dashed border-slate-200 bg-slate-50/70 p-6 sm:w-52 shrink-0">
                  <div className="rounded-xl border border-slate-200 bg-white p-2.5 shadow-sm">
                    <img src={t.qrDataUri} alt={`QR for ${t.attendeeName}`} className="h-36 w-36" />
                  </div>
                  <p className="mt-3 font-mono text-[11px] font-medium text-[#64748B] break-all text-center">
                    {t.ticketCode}
                  </p>
                </div>

                {/* Right Ticket Details */}
                <div className="flex flex-1 flex-col justify-between p-5">
                  <div>
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <Badge variant="accent">
                        {t.registrationType === 'TEAM' ? `Team · ${t.teamName}` : 'Individual'}
                      </Badge>
                      {t.checkedIn ? (
                        <Badge variant="success">
                          <CheckCircle2 className="h-3 w-3" />
                          Checked In
                        </Badge>
                      ) : (
                        <Badge variant="neutral">
                          <Clock className="h-3 w-3" />
                          Ready for Check-In
                        </Badge>
                      )}
                    </div>

                    <h2 className="mt-3 text-base font-bold text-[#0F172A]">{t.eventName}</h2>
                    <p className="mt-1 text-sm font-semibold text-[#635BFF]">{t.attendeeName}</p>
                    <p className="text-xs text-[#64748B]">{t.attendeeEmail}</p>

                    <div className="mt-4 space-y-1.5 text-xs text-[#64748B]">
                      <div className="flex items-center gap-2">
                        <Calendar className="h-3.5 w-3.5 text-slate-400 shrink-0" />
                        <span>{formatDateTime(t.eventStartDateTime)}</span>
                      </div>
                      <div className="flex items-center gap-2">
                        <MapPin className="h-3.5 w-3.5 text-slate-400 shrink-0" />
                        <span>
                          {t.eventVenue} ({modeLabel(t.eventMode)})
                        </span>
                      </div>
                    </div>
                  </div>

                  <div className="mt-5 flex flex-wrap gap-2 border-t border-slate-100 pt-4">
                    <Button
                      size="sm"
                      variant="outline"
                      icon={<Maximize2 className="h-3.5 w-3.5" />}
                      onClick={() => setActiveTicket(t)}
                    >
                      Enlarge
                    </Button>
                    <Button
                      size="sm"
                      loading={downloadingCode === t.ticketCode}
                      icon={<Download className="h-3.5 w-3.5" />}
                      onClick={() => handleDownload(t.ticketCode)}
                    >
                      Download QR
                    </Button>
                  </div>
                </div>
              </div>
            </Card>
          ))}
        </div>
      )}

      <Modal
        open={!!activeTicket}
        onClose={() => setActiveTicket(null)}
        title={activeTicket?.eventName || 'Digital Ticket'}
        subtitle={activeTicket ? `${activeTicket.attendeeName} · ${activeTicket.attendeeEmail}` : undefined}
      >
        {activeTicket && (
          <div className="flex flex-col items-center text-center">
            <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-card">
              <img src={activeTicket.qrDataUri} alt="Ticket QR" className="h-60 w-60" />
            </div>
            <p className="mt-4 font-mono text-sm font-semibold text-[#0F172A]">{activeTicket.ticketCode}</p>
            <p className="mt-1 text-xs text-[#64748B]">
              {activeTicket.registrationType === 'TEAM'
                ? `Team Pass: ${activeTicket.teamName}`
                : 'Individual Pass'}{' '}
              · {activeTicket.eventVenue}
            </p>
            <div className="mt-5 flex gap-2">
              <Button variant="outline" onClick={() => setActiveTicket(null)}>
                Close
              </Button>
              <Button
                icon={<Download className="h-4 w-4" />}
                onClick={() => handleDownload(activeTicket.ticketCode)}
              >
                Download PNG
              </Button>
            </div>
          </div>
        )}
      </Modal>
    </div>
  );
};
