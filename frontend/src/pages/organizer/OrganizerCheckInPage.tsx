import React, { useEffect, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Html5Qrcode } from 'html5-qrcode';
import {
  Camera,
  CameraOff,
  CheckCircle2,
  AlertCircle,
  Search,
  UserCheck,
  QrCode,
} from 'lucide-react';
import { CheckInResult, EventAnalytics, EventItem } from '../../types';
import { organizerService } from '../../services/organizerService';
import { useToast } from '../../context/ToastContext';
import { Card } from '../../components/ui/Card';
import { Select } from '../../components/ui/Select';
import { Input } from '../../components/ui/Input';
import { Button } from '../../components/ui/Button';
import { Badge } from '../../components/ui/Badge';
import { extractErrorMessage, formatDateTime } from '../../utils/formatters';

const READER_ELEMENT_ID = 'eventpulse-qr-reader';

export const OrganizerCheckInPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const { showToast } = useToast();

  const [events, setEvents] = useState<EventItem[]>([]);
  const [selectedEventId, setSelectedEventId] = useState<string>(searchParams.get('eventId') || '');
  const [analytics, setAnalytics] = useState<EventAnalytics | null>(null);

  const [ticketCode, setTicketCode] = useState('');
  const [processing, setProcessing] = useState(false);
  const [result, setResult] = useState<CheckInResult | null>(null);
  const [scanError, setScanError] = useState<string | null>(null);

  const [cameraActive, setCameraActive] = useState(false);
  const scannerRef = useRef<Html5Qrcode | null>(null);
  const lastScannedRef = useRef<string>('');

  useEffect(() => {
    organizerService.getEvents(0, 50).then((res) => {
      setEvents(res.content);
      if (!selectedEventId && res.content.length > 0) {
        const firstActive = res.content.find((e) => e.status === 'PUBLISHED' || e.status === 'REGISTRATION_CLOSED');
        setSelectedEventId(String((firstActive || res.content[0]).id));
      }
    });
  }, []);

  const refreshAnalytics = async (evId: string) => {
    if (!evId) return;
    try {
      const a = await organizerService.getAnalytics(Number(evId));
      setAnalytics(a);
    } catch {
      setAnalytics(null);
    }
  };

  useEffect(() => {
    if (selectedEventId) {
      refreshAnalytics(selectedEventId);
    }
  }, [selectedEventId]);

  const stopCamera = async () => {
    if (scannerRef.current) {
      try {
        await scannerRef.current.stop();
        scannerRef.current.clear();
      } catch {
        // ignore cleanup errors
      }
      scannerRef.current = null;
    }
    setCameraActive(false);
  };

  useEffect(() => {
    return () => {
      stopCamera();
    };
  }, []);

  const handleCheckInCode = async (code: string, verifyOnly = false) => {
    const trimmed = code.trim();
    if (!trimmed) return;
    setProcessing(true);
    setScanError(null);
    try {
      const evId = selectedEventId ? Number(selectedEventId) : undefined;
      const res = verifyOnly
        ? await organizerService.verifyTicket(trimmed, evId)
        : await organizerService.checkInTicket(trimmed, evId);
      setResult(res);
      if (!verifyOnly) {
        showToast({
          type: 'success',
          title: 'Checked in!',
          description: `${res.attendeeName} checked in for ${res.eventName}.`,
        });
        if (selectedEventId) refreshAnalytics(selectedEventId);
      }
    } catch (err) {
      const msg = extractErrorMessage(err);
      setResult(null);
      setScanError(msg);
      showToast({ type: 'error', title: 'Check-in rejected', description: msg });
    } finally {
      setProcessing(false);
    }
  };

  const startCamera = async () => {
    setScanError(null);
    try {
      const scanner = new Html5Qrcode(READER_ELEMENT_ID);
      scannerRef.current = scanner;
      setCameraActive(true);
      await scanner.start(
        { facingMode: 'environment' },
        { fps: 10, qrbox: { width: 240, height: 240 } },
        (decodedText) => {
          if (decodedText && decodedText !== lastScannedRef.current) {
            lastScannedRef.current = decodedText;
            setTicketCode(decodedText);
            handleCheckInCode(decodedText, false);
            setTimeout(() => {
              lastScannedRef.current = '';
            }, 3500);
          }
        },
        () => {
          // ignore per-frame read misses
        }
      );
    } catch {
      setCameraActive(false);
      setScanError('Camera access unavailable or denied. Use the manual ticket-code input below.');
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-[#0F172A]">QR Attendance Check-In</h1>
        <p className="mt-1 text-sm text-[#64748B]">
          Scan participant QR codes using your camera or enter ticket codes manually to record attendance.
        </p>
      </div>

      {/* Event Selector & Live Attendance Stats */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        <Card className="lg:col-span-5 p-6 space-y-4">
          <Select
            label="Select Event for Check-In"
            value={selectedEventId}
            onChange={(e) => {
              setSelectedEventId(e.target.value);
              setResult(null);
              setScanError(null);
            }}
            options={events.map((ev) => ({ label: ev.name, value: String(ev.id) }))}
          />

          {analytics && (
            <div className="rounded-xl border border-slate-200 bg-[#F8FAFC] p-4 space-y-3">
              <div className="flex items-center justify-between text-xs">
                <span className="font-medium text-[#64748B]">Live Attendance</span>
                <span className="font-bold text-[#0F172A]">
                  {analytics.checkedInCount} / {analytics.confirmedSeats} ({analytics.attendanceRatePercent}%)
                </span>
              </div>
              <div className="h-2.5 w-full rounded-full bg-slate-200 overflow-hidden">
                <div
                  className="h-full rounded-full bg-[#10B981] transition-all"
                  style={{ width: `${Math.min(100, analytics.attendanceRatePercent)}%` }}
                />
              </div>
            </div>
          )}

          {/* Manual Fallback */}
          <form
            onSubmit={(e) => {
              e.preventDefault();
              handleCheckInCode(ticketCode, false);
            }}
            className="space-y-3 border-t border-slate-100 pt-4"
          >
            <Input
              label="Manual Ticket Code Input"
              placeholder="EP-xxxxxxxxxxxxxxxxxxxxxxxx"
              value={ticketCode}
              onChange={(e) => setTicketCode(e.target.value)}
            />
            <div className="flex gap-2">
              <Button
                type="button"
                variant="outline"
                className="flex-1"
                disabled={!ticketCode.trim() || processing}
                icon={<Search className="h-4 w-4" />}
                onClick={() => handleCheckInCode(ticketCode, true)}
              >
                Verify
              </Button>
              <Button
                type="submit"
                className="flex-1"
                loading={processing}
                disabled={!ticketCode.trim()}
                icon={<UserCheck className="h-4 w-4" />}
              >
                Check In
              </Button>
            </div>
          </form>
        </Card>

        {/* Camera Scanner + Result */}
        <Card className="lg:col-span-7 p-6 space-y-5">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <QrCode className="h-4 w-4 text-[#635BFF]" />
              <h2 className="text-base font-semibold text-[#0F172A]">Camera QR Scanner</h2>
            </div>
            {cameraActive ? (
              <Button size="sm" variant="danger" icon={<CameraOff className="h-3.5 w-3.5" />} onClick={stopCamera}>
                Stop Camera
              </Button>
            ) : (
              <Button size="sm" variant="outline" icon={<Camera className="h-3.5 w-3.5" />} onClick={startCamera}>
                Start Camera
              </Button>
            )}
          </div>

          <div className="overflow-hidden rounded-xl border border-slate-200 bg-slate-950/95 min-h-[240px] flex items-center justify-center relative">
            <div id={READER_ELEMENT_ID} className="w-full" />
            {!cameraActive && (
              <div className="absolute inset-0 flex flex-col items-center justify-center text-slate-400 p-6 text-center">
                <Camera className="h-8 w-8 mb-2 opacity-70" />
                <p className="text-xs">Click "Start Camera" to scan attendee QR passes, or enter a code manually.</p>
              </div>
            )}
          </div>

          {scanError && (
            <div className="flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-800">
              <AlertCircle className="h-5 w-5 shrink-0 text-[#EF4444]" />
              <div>
                <p className="font-semibold">Verification Failed</p>
                <p className="mt-0.5 text-xs">{scanError}</p>
              </div>
            </div>
          )}

          {result && (
            <div
              className={`rounded-xl border p-4 ${
                result.alreadyCheckedIn
                  ? 'border-amber-200 bg-amber-50'
                  : 'border-emerald-200 bg-emerald-50'
              }`}
            >
              <div className="flex items-start justify-between gap-3">
                <div className="flex items-start gap-2.5">
                  <CheckCircle2
                    className={`h-5 w-5 shrink-0 mt-0.5 ${
                      result.alreadyCheckedIn ? 'text-[#F59E0B]' : 'text-[#10B981]'
                    }`}
                  />
                  <div>
                    <p className="text-sm font-bold text-[#0F172A]">{result.attendeeName}</p>
                    <p className="text-xs text-[#64748B]">{result.attendeeEmail}</p>
                    <p className="mt-1 text-xs font-medium text-[#0F172A]">{result.message}</p>
                    <p className="mt-1 font-mono text-[11px] text-[#64748B]">{result.ticketCode}</p>
                  </div>
                </div>
                <Badge variant={result.registrationType === 'TEAM' ? 'accent' : 'neutral'}>
                  {result.registrationType === 'TEAM' ? `Team: ${result.teamName}` : 'Individual'}
                </Badge>
              </div>
              {result.checkedInAt && (
                <p className="mt-2 text-[11px] text-[#64748B]">
                  Checked in at: {formatDateTime(result.checkedInAt)}
                </p>
              )}
            </div>
          )}
        </Card>
      </div>
    </div>
  );
};
