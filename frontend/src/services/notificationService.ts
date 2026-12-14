import { api } from './api';
import { NotificationItem } from '../types';

export const notificationService = {
  async getNotifications(): Promise<NotificationItem[]> {
    const { data } = await api.get<NotificationItem[]>('/notifications');
    return data;
  },

  async getUnreadCount(): Promise<number> {
    const { data } = await api.get<{ unreadCount: number }>('/notifications/unread-count');
    return data.unreadCount;
  },

  async markAsRead(id: number): Promise<NotificationItem> {
    const { data } = await api.patch<NotificationItem>(`/notifications/${id}/read`);
    return data;
  },

  async markAllAsRead(): Promise<void> {
    await api.post('/notifications/read-all');
  },
};
