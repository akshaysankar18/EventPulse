import { api } from './api';
import {
  Announcement,
  CheckInResult,
  EventAnalytics,
  EventCategory,
  EventItem,
  EventMode,
  EventRegistrationFeeType,
  EventSession,
  EventStatus,
  FaqItem,
  OrganizerOverview,
  PageResponse,
  Registration,
  SpeakerInfo,
  SponsorInfo,
  TrackInfo,
} from '../types';

export interface EventUpsertPayload {
  name: string;
  description: string;
  category: EventCategory;
  bannerUrl?: string;
  startDateTime: string;
  endDateTime: string;
  venue: string;
  eventMode: EventMode;
  maxParticipants: number;
  registrationDeadline: string;
  allowIndividual: boolean;
  allowTeam: boolean;
  minTeamSize: number;
  maxTeamSize: number;
  featured: boolean;
  registrationType: EventRegistrationFeeType;
  registrationFee: number;
  speakers: SpeakerInfo[];
  sponsors: SponsorInfo[];
  tracks: TrackInfo[];
  faqs: FaqItem[];
}

export const organizerService = {
  async getOverview(): Promise<OrganizerOverview> {
    const { data } = await api.get<OrganizerOverview>('/organizer/overview');
    return data;
  },

  async getEvents(page = 0, size = 20): Promise<PageResponse<EventItem>> {
    const { data } = await api.get<PageResponse<EventItem>>('/organizer/events', { params: { page, size } });
    return data;
  },

  async getEvent(id: number): Promise<EventItem> {
    const { data } = await api.get<EventItem>(`/organizer/events/${id}`);
    return data;
  },

  async createEvent(payload: EventUpsertPayload): Promise<EventItem> {
    const { data } = await api.post<EventItem>('/organizer/events', payload);
    return data;
  },

  async updateEvent(id: number, payload: EventUpsertPayload): Promise<EventItem> {
    const { data } = await api.put<EventItem>(`/organizer/events/${id}`, payload);
    return data;
  },

  async deleteDraftEvent(id: number): Promise<void> {
    await api.delete(`/organizer/events/${id}`);
  },

  async updateEventStatus(id: number, status: EventStatus, cancellationReason?: string): Promise<EventItem> {
    const { data } = await api.patch<EventItem>(`/organizer/events/${id}/status`, {
      status,
      cancellationReason,
    });
    return data;
  },

  async cancelEvent(id: number, reason: string): Promise<EventItem> {
    const { data } = await api.post<EventItem>(`/organizer/events/${id}/cancel`, { reason });
    return data;
  },

  async getAnalytics(id: number): Promise<EventAnalytics> {
    const { data } = await api.get<EventAnalytics>(`/organizer/events/${id}/analytics`);
    return data;
  },

  async getRegistrations(id: number, params?: { status?: string; type?: string; search?: string }): Promise<Registration[]> {
    const { data } = await api.get<Registration[]>(`/organizer/events/${id}/registrations`, { params });
    return data;
  },

  async exportCsv(id: number): Promise<void> {
    const response = await api.get(`/organizer/events/${id}/registrations/export`, { responseType: 'blob' });
    const url = window.URL.createObjectURL(new Blob([response.data], { type: 'text/csv;charset=utf-8;' }));
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', `event-${id}-participants.csv`);
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(url);
  },

  async getWaitlist(id: number): Promise<Registration[]> {
    const { data } = await api.get<Registration[]>(`/organizer/events/${id}/waitlist`);
    return data;
  },

  async createSession(
    eventId: number,
    payload: {
      title: string;
      description?: string;
      speakerName: string;
      startTime: string;
      endTime: string;
      venue: string;
      trackCategory?: string;
    }
  ): Promise<EventSession> {
    const { data } = await api.post<EventSession>(`/organizer/events/${eventId}/sessions`, payload);
    return data;
  },

  async deleteSession(eventId: number, sessionId: number): Promise<void> {
    await api.delete(`/organizer/events/${eventId}/sessions/${sessionId}`);
  },

  async getAnnouncements(eventId: number): Promise<Announcement[]> {
    const { data } = await api.get<Announcement[]>(`/organizer/events/${eventId}/announcements`);
    return data;
  },

  async createAnnouncement(eventId: number, payload: { title: string; message: string; published: boolean }): Promise<Announcement> {
    const { data } = await api.post<Announcement>(`/organizer/events/${eventId}/announcements`, payload);
    return data;
  },

  async updateAnnouncement(
    eventId: number,
    announcementId: number,
    payload: { title: string; message: string; published: boolean }
  ): Promise<Announcement> {
    const { data } = await api.put<Announcement>(`/organizer/events/${eventId}/announcements/${announcementId}`, payload);
    return data;
  },

  async deleteAnnouncement(eventId: number, announcementId: number): Promise<void> {
    await api.delete(`/organizer/events/${eventId}/announcements/${announcementId}`);
  },

  async verifyTicket(ticketCode: string, eventId?: number): Promise<CheckInResult> {
    const { data } = await api.post<CheckInResult>('/organizer/check-in/verify', { ticketCode, eventId });
    return data;
  },

  async checkInTicket(ticketCode: string, eventId?: number): Promise<CheckInResult> {
    const { data } = await api.post<CheckInResult>(`/organizer/check-in/${encodeURIComponent(ticketCode)}`, null, {
      params: eventId ? { eventId } : undefined,
    });
    return data;
  },
};
