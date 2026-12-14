import { api } from './api';
import { ParticipantOverview, Registration } from '../types';

export const registrationService = {
  async registerIndividual(payload: {
    eventId: number;
    attendeeName?: string;
    attendeeEmail?: string;
    joinWaitlist: boolean;
  }): Promise<Registration> {
    const { data } = await api.post<Registration>('/registrations/individual', payload);
    return data;
  },

  async registerTeam(payload: {
    eventId: number;
    teamName: string;
    members: { fullName: string; email: string }[];
    joinWaitlist: boolean;
  }): Promise<Registration> {
    const { data } = await api.post<Registration>('/registrations/team', payload);
    return data;
  },

  async getMyRegistrations(): Promise<Registration[]> {
    const { data } = await api.get<Registration[]>('/registrations/my');
    return data;
  },

  async cancelRegistration(id: number): Promise<Registration> {
    const { data } = await api.post<Registration>(`/registrations/${id}/cancel`);
    return data;
  },

  async getParticipantOverview(): Promise<ParticipantOverview> {
    const { data } = await api.get<ParticipantOverview>('/participant/overview');
    return data;
  },
};
