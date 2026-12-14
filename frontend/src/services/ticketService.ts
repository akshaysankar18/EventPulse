import { api } from './api';
import { Ticket } from '../types';

export const ticketService = {
  async getMyTickets(): Promise<Ticket[]> {
    const { data } = await api.get<Ticket[]>('/tickets/my');
    return data;
  },

  async downloadQrPng(ticketCode: string): Promise<void> {
    const response = await api.get(`/tickets/${ticketCode}/qr`, { responseType: 'blob' });
    const url = window.URL.createObjectURL(new Blob([response.data], { type: 'image/png' }));
    const link = document.createElement('a');
    link.href = url;
    link.setAttribute('download', `${ticketCode}-qr.png`);
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(url);
  },
};
