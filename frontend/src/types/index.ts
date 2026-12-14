export type UserRole = 'PARTICIPANT' | 'ORGANIZER';

export type EventCategory =
  | 'TECHNOLOGY'
  | 'WORKSHOPS'
  | 'HACKATHONS'
  | 'CONFERENCES'
  | 'CULTURAL'
  | 'SPORTS';

export type EventMode = 'ONLINE' | 'OFFLINE' | 'HYBRID';

export type EventStatus =
  | 'DRAFT'
  | 'PUBLISHED'
  | 'REGISTRATION_CLOSED'
  | 'COMPLETED'
  | 'CANCELLED';

export type RegistrationType = 'INDIVIDUAL' | 'TEAM';

export type EventRegistrationFeeType = 'FREE' | 'PAID';

export type RegistrationStatus = 'REGISTERED' | 'WAITLISTED' | 'CANCELLED';

export type RefundStatus = 'NONE' | 'NOT_REQUIRED' | 'PENDING' | 'PROCESSED' | 'FAILED';

export type CancellationSource = 'PARTICIPANT' | 'EVENT_CANCELLED';

export type NotificationType =
  | 'REGISTRATION_CONFIRMED'
  | 'WAITLIST_JOINED'
  | 'WAITLIST_PROMOTED'
  | 'REGISTRATION_CANCELLED'
  | 'ANNOUNCEMENT'
  | 'EVENT_CANCELLED';

export interface User {
  id: number;
  fullName: string;
  email: string;
  role: UserRole;
  organization?: string | null;
  phone?: string | null;
  bio?: string | null;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInMs: number;
  user: User;
}

export interface SpeakerInfo {
  name: string;
  role?: string;
  company?: string;
  bio?: string;
}

export interface SponsorInfo {
  name: string;
  tier?: string;
  websiteUrl?: string;
}

export interface TrackInfo {
  title: string;
  description?: string;
}

export interface FaqItem {
  question: string;
  answer: string;
}

export interface EventItem {
  id: number;
  name: string;
  slug: string;
  description: string;
  category: EventCategory;
  bannerUrl?: string | null;
  startDateTime: string;
  endDateTime: string;
  venue: string;
  eventMode: EventMode;
  maxParticipants: number;
  confirmedSeats: number;
  availableSeats: number;
  waitlistedCount: number;
  registrationDeadline: string;
  allowIndividual: boolean;
  allowTeam: boolean;
  minTeamSize: number;
  maxTeamSize: number;
  status: EventStatus;
  featured: boolean;
  registrationType: EventRegistrationFeeType;
  registrationFee: number;
  currency: string;
  cancellationReason?: string | null;
  cancelledAt?: string | null;
  organizerId: number;
  organizerName: string;
  organizerOrganization?: string | null;
  speakers: SpeakerInfo[];
  sponsors: SponsorInfo[];
  tracks: TrackInfo[];
  faqs: FaqItem[];
  createdAt: string;
  updatedAt: string;
}

export interface EventSession {
  id: number;
  eventId: number;
  title: string;
  description?: string;
  speakerName: string;
  startTime: string;
  endTime: string;
  venue: string;
  trackCategory?: string;
}

export interface Announcement {
  id: number;
  eventId: number;
  eventName: string;
  title: string;
  message: string;
  published: boolean;
  publishedAt?: string | null;
  createdAt: string;
}

export interface Attendee {
  id: number;
  fullName: string;
  email: string;
  ticketCode?: string | null;
  checkedInAt?: string | null;
}

export interface Registration {
  id: number;
  eventId: number;
  eventName: string;
  eventSlug: string;
  eventStartDateTime: string;
  eventEndDateTime: string;
  eventVenue: string;
  eventCategory: string;
  eventPaid: boolean;
  eventStatus: EventStatus;
  eventCancellationReason?: string | null;
  userId: number;
  captainName: string;
  captainEmail: string;
  registrationType: RegistrationType;
  teamName?: string | null;
  status: RegistrationStatus;
  cancellationSource?: CancellationSource | null;
  cancelledAt?: string | null;
  refundStatus: RefundStatus;
  refundAmountPaise: number;
  refundCurrency: string;
  refundReference?: string | null;
  refundReason?: string | null;
  refundRequestedAt?: string | null;
  refundUpdatedAt?: string | null;
  waitlistPosition?: number | null;
  seatCount: number;
  attendees: Attendee[];
  createdAt: string;
  updatedAt: string;
}

export interface Ticket {
  attendeeId: number;
  registrationId: number;
  eventId: number;
  eventName: string;
  eventSlug: string;
  eventStartDateTime: string;
  eventEndDateTime: string;
  eventVenue: string;
  eventMode: EventMode;
  attendeeName: string;
  attendeeEmail: string;
  ticketCode: string;
  qrDataUri: string;
  registrationType: RegistrationType;
  teamName?: string | null;
  checkedIn: boolean;
  checkedInAt?: string | null;
}

export interface WaitlistStatus {
  eventId: number;
  eventName: string;
  maxParticipants: number;
  confirmedSeats: number;
  availableSeats: number;
  totalWaitlistedEntries: number;
  totalWaitlistedSeats: number;
  userOnWaitlist: boolean;
  userRegistrationStatus?: RegistrationStatus | null;
  waitlistPosition?: number | null;
  promotionPolicy: string;
}

export interface CheckInResult {
  valid: boolean;
  alreadyCheckedIn: boolean;
  message: string;
  ticketCode: string;
  eventId: number;
  eventName: string;
  attendeeName: string;
  attendeeEmail: string;
  registrationType: RegistrationType;
  teamName?: string | null;
  checkedInAt?: string | null;
  totalConfirmedAttendees: number;
  totalCheckedInAttendees: number;
}

export interface NotificationItem {
  id: number;
  eventId?: number | null;
  title: string;
  message: string;
  type: NotificationType;
  read: boolean;
  createdAt: string;
}

export interface ParticipantOverview {
  user: User;
  totalRegistrations: number;
  confirmedRegistrations: number;
  waitlistedRegistrations: number;
  activeTicketsCount: number;
  unreadNotificationsCount: number;
  upcomingRegistrations: Registration[];
  recentAnnouncements: Announcement[];
}

export interface OrganizerOverview {
  totalEvents: number;
  publishedEvents: number;
  cancelledEvents: number;
  totalRegistrations: number;
  confirmedParticipants: number;
  waitlistedParticipants: number;
  cancelledRegistrations: number;
  attendanceCount: number;
  cancellationSummary: {
    cancelledEventsCount: number;
    cancelledRegistrationsCount: number;
    refundsNotRequiredCount: number;
    refundsPendingCount: number;
    refundsProcessedCount: number;
    pendingRefundAmountPaise: number;
  };
  eventComparisons: {
    eventId: number;
    eventName: string;
    maxParticipants: number;
    confirmedSeats: number;
    waitlistedSeats: number;
    checkedInCount: number;
  }[];
  registrationActivity: {
    date: string;
    registrations: number;
    attendees: number;
  }[];
  upcomingEvents: EventItem[];
  recentRegistrations: Registration[];
}

export interface EventAnalytics {
  eventId: number;
  eventName: string;
  maxParticipants: number;
  confirmedSeats: number;
  availableSeats: number;
  waitlistedEntries: number;
  waitlistedSeats: number;
  cancelledRegistrations: number;
  individualRegistrations: number;
  teamRegistrations: number;
  checkedInCount: number;
  attendanceRatePercent: number;
  refundsNotRequired: number;
  refundsPending: number;
  refundsProcessed: number;
  pendingRefundAmountPaise: number;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}
