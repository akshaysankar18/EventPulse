import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { ProtectedRoute } from './components/common/ProtectedRoute';
import { PublicLayout } from './layouts/PublicLayout';
import { DashboardLayout } from './layouts/DashboardLayout';

import { LandingPage } from './pages/public/LandingPage';
import { ExploreEventsPage } from './pages/public/ExploreEventsPage';
import { EventDetailsPage } from './pages/public/EventDetailsPage';
import { AboutPage } from './pages/public/AboutPage';
import { LoginPage } from './pages/public/LoginPage';
import { RegisterPage } from './pages/public/RegisterPage';
import { AuthCallbackPage } from './pages/public/AuthCallbackPage';

import { ParticipantOverviewPage } from './pages/participant/ParticipantOverviewPage';
import { MyEventsPage } from './pages/participant/MyEventsPage';
import { MyTicketsPage } from './pages/participant/MyTicketsPage';
import { ProfilePage } from './pages/participant/ProfilePage';

import { OrganizerOverviewPage } from './pages/organizer/OrganizerOverviewPage';
import { OrganizerEventsPage } from './pages/organizer/OrganizerEventsPage';
import { OrganizerEventFormPage } from './pages/organizer/OrganizerEventFormPage';
import { OrganizerEventManagePage } from './pages/organizer/OrganizerEventManagePage';
import { OrganizerCheckInPage } from './pages/organizer/OrganizerCheckInPage';

export function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <ToastProvider>
          <Routes>
            {/* Public Website */}
            <Route element={<PublicLayout />}>
              <Route path="/" element={<LandingPage />} />
              <Route path="/events" element={<ExploreEventsPage />} />
              <Route path="/events/:idOrSlug" element={<EventDetailsPage />} />
              <Route path="/about" element={<AboutPage />} />
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route path="/auth/callback" element={<AuthCallbackPage />} />
            </Route>

            {/* Participant Dashboard */}
            <Route
              path="/dashboard"
              element={
                <ProtectedRoute allowedRoles={['PARTICIPANT']}>
                  <DashboardLayout />
                </ProtectedRoute>
              }
            >
              <Route index element={<ParticipantOverviewPage />} />
              <Route path="events" element={<MyEventsPage />} />
              <Route path="tickets" element={<MyTicketsPage />} />
              <Route path="profile" element={<ProfilePage />} />
            </Route>

            {/* Organizer Dashboard */}
            <Route
              path="/organizer"
              element={
                <ProtectedRoute allowedRoles={['ORGANIZER']}>
                  <DashboardLayout />
                </ProtectedRoute>
              }
            >
              <Route index element={<OrganizerOverviewPage />} />
              <Route path="events" element={<OrganizerEventsPage />} />
              <Route path="events/new" element={<OrganizerEventFormPage />} />
              <Route path="events/:id/edit" element={<OrganizerEventFormPage />} />
              <Route path="events/:id/manage" element={<OrganizerEventManagePage />} />
              <Route path="check-in" element={<OrganizerCheckInPage />} />
              <Route path="profile" element={<ProfilePage />} />
            </Route>

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </ToastProvider>
      </AuthProvider>
    </BrowserRouter>
  );
}

export default App;
