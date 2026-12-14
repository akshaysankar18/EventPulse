import { EventCategory, EventMode, EventRegistrationFeeType, EventStatus, RefundStatus, RegistrationStatus } from '../types';

export function formatDateTime(iso?: string | null): string {
  if (!iso) return '—';
  const d = new Date(iso);
  return new Intl.DateTimeFormat('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  }).format(d);
}

export function formatDateShort(iso?: string | null): string {
  if (!iso) return '—';
  const d = new Date(iso);
  return new Intl.DateTimeFormat('en-US', {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  }).format(d);
}

export function formatTimeOnly(iso?: string | null): string {
  if (!iso) return '—';
  const d = new Date(iso);
  return new Intl.DateTimeFormat('en-US', {
    hour: 'numeric',
    minute: '2-digit',
  }).format(d);
}

export function toLocalDateTimeInput(iso?: string | null): string {
  if (!iso) return '';
  const d = new Date(iso);
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

export function categoryLabel(cat: EventCategory | string): string {
  const map: Record<string, string> = {
    TECHNOLOGY: 'Technology',
    WORKSHOPS: 'Workshops',
    HACKATHONS: 'Hackathons',
    CONFERENCES: 'Conferences',
    CULTURAL: 'Cultural',
    SPORTS: 'Sports',
  };
  return map[cat] ?? cat;
}

export function modeLabel(mode: EventMode | string): string {
  const map: Record<string, string> = {
    ONLINE: 'Online',
    OFFLINE: 'In-Person',
    HYBRID: 'Hybrid',
  };
  return map[mode] ?? mode;
}

export function eventStatusMeta(status: EventStatus): { label: string; variant: 'neutral' | 'success' | 'warning' | 'danger' | 'accent' } {
  switch (status) {
    case 'PUBLISHED':
      return { label: 'Published', variant: 'success' };
    case 'DRAFT':
      return { label: 'Draft', variant: 'neutral' };
    case 'REGISTRATION_CLOSED':
      return { label: 'Reg. Closed', variant: 'warning' };
    case 'COMPLETED':
      return { label: 'Completed', variant: 'accent' };
    case 'CANCELLED':
      return { label: 'Cancelled', variant: 'danger' };
  }
}

export function registrationStatusMeta(status: RegistrationStatus): { label: string; variant: 'success' | 'warning' | 'danger' } {
  switch (status) {
    case 'REGISTERED':
      return { label: 'Confirmed', variant: 'success' };
    case 'WAITLISTED':
      return { label: 'Waitlisted', variant: 'warning' };
    case 'CANCELLED':
      return { label: 'Cancelled', variant: 'danger' };
  }
}

export function refundStatusMeta(status: RefundStatus): { label: string; variant: 'neutral' | 'warning' | 'success' | 'danger' } {
  switch (status) {
    case 'NOT_REQUIRED':
      return { label: 'Not Required', variant: 'neutral' };
    case 'PENDING':
      return { label: 'Refund Pending', variant: 'warning' };
    case 'PROCESSED':
      return { label: 'Refunded', variant: 'success' };
    case 'FAILED':
      return { label: 'Refund Failed', variant: 'danger' };
    default:
      return { label: 'None', variant: 'neutral' };
  }
}

export function formatCurrencyFromPaise(paise: number, currency = 'INR'): string {
  const amount = (paise || 0) / 100;
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: currency || 'INR',
    minimumFractionDigits: amount % 1 === 0 ? 0 : 2,
  }).format(amount);
}

export function formatEventFee(
  registrationType: EventRegistrationFeeType | undefined,
  registrationFee: number | undefined,
  currency = 'INR'
): string {
  if (!registrationType || registrationType === 'FREE' || !registrationFee || registrationFee <= 0) {
    return 'FREE';
  }
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: currency || 'INR',
    minimumFractionDigits: registrationFee % 1 === 0 ? 0 : 2,
  }).format(registrationFee);
}

export function extractErrorMessage(err: unknown, fallback = 'Something went wrong. Please try again.'): string {
  if (err && typeof err === 'object' && 'response' in err) {
    const resp = (err as { response?: { data?: { message?: string; fieldErrors?: Record<string, string> } } }).response;
    if (resp?.data?.fieldErrors) {
      const first = Object.values(resp.data.fieldErrors)[0];
      if (first) return first;
    }
    if (resp?.data?.message) return resp.data.message;
  }
  if (err instanceof Error && err.message) return err.message;
  return fallback;
}
