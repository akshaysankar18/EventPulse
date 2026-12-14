import { api } from './api';
import {
  Announcement,
  EventCategory,
  EventItem,
  EventMode,
  EventSession,
  PageResponse,
  WaitlistStatus,
} from '../types';

export const eventService = {
  async searchEvents(params: {
    search?: string;
    category?: EventCategory | '';
    mode?: EventMode | '';
    fromDate?: string;
    toDate?: string;
    availableOnly?: boolean;
    page?: number;
    size?: number;
  }): Promise<PageResponse<EventItem>> {
    const cleaned: Record<string, string | number | boolean> = {
      page: params.page ?? 0,
      size: params.size ?? 9,
    };
    if (params.search) cleaned.search = params.search;
    if (params.category) cleaned.category = params.category;
    if (params.mode) cleaned.mode = params.mode;
    if (params.fromDate) cleaned.fromDate = new Date(params.fromDate).toISOString();
    if (params.toDate) cleaned.toDate = new Date(params.toDate).toISOString();
    if (params.availableOnly) cleaned.availableOnly = true;

    const { data } = await api.get<PageResponse<EventItem>>('/events', { params: cleaned });
    return data;
  },

  async getFeaturedEvents(): Promise<EventItem[]> {
    const { data } = await api.get<EventItem[]>('/events/featured');
    return data;
  },

  async getEvent(idOrSlug: string | number): Promise<EventItem> {
    const { data } = await api.get<EventItem>(`/events/${idOrSlug}`);
    return data;
  },

  async getSchedule(eventId: number): Promise<EventSession[]> {
    const { data } = await api.get<EventSession[]>(`/events/${eventId}/schedule`);
    return data;
  },

  async getAnnouncements(eventId: number): Promise<Announcement[]> {
    const { data } = await api.get<Announcement[]>(`/events/${eventId}/announcements`);
    return data;
  },

  async getWaitlistStatus(eventId: number): Promise<WaitlistStatus> {
    const { data } = await api.get<WaitlistStatus>(`/events/${eventId}/waitlist/status`);
    return data;
  },
};
