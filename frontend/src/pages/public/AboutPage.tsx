import React from 'react';
import { ShieldCheck, Mail, FileText, Activity } from 'lucide-react';
import { Card } from '../../components/ui/Card';

export const AboutPage: React.FC = () => {
  return (
    <div className="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8 space-y-10">
      <div>
        <div className="inline-flex items-center gap-2 rounded-full border border-[#635BFF]/20 bg-[#635BFF]/5 px-3 py-1 text-xs font-medium text-[#635BFF]">
          <Activity className="h-3.5 w-3.5" />
          About EventPulse
        </div>
        <h1 className="mt-4 text-3xl font-bold tracking-tight text-[#0F172A]">
          Modern infrastructure for campus and community events
        </h1>
        <p className="mt-3 text-sm text-[#64748B] leading-relaxed">
          EventPulse replaces fragmented registration spreadsheets and manual check-in sheets with a unified,
          transactional event platform. Built with Java, Spring Boot, PostgreSQL, and React, it enforces real
          seat capacity, strict FIFO team & individual waitlists, and cryptographic QR ticketing.
        </p>
      </div>

      <Card id="contact" className="p-6">
        <div className="flex items-center gap-2 mb-2">
          <Mail className="h-4 w-4 text-[#635BFF]" />
          <h2 className="text-base font-semibold text-[#0F172A]">Contact & Support</h2>
        </div>
        <p className="text-sm text-[#64748B]">
          For club onboarding, organizer provisioning, or technical support, reach out to{' '}
          <a href="mailto:hello@eventpulse.io" className="font-medium text-[#635BFF] hover:underline">
            hello@eventpulse.io
          </a>
          .
        </p>
      </Card>

      <Card id="privacy" className="p-6">
        <div className="flex items-center gap-2 mb-2">
          <ShieldCheck className="h-4 w-4 text-[#635BFF]" />
          <h2 className="text-base font-semibold text-[#0F172A]">Privacy Policy</h2>
        </div>
        <p className="text-sm text-[#64748B] leading-relaxed">
          Participant data (name, email, organization) is used strictly for event registration, attendance tracking,
          and organizer communications. Digital QR codes encode an opaque, unguessable ticket identifier without
          exposing personal user details.
        </p>
      </Card>

      <Card id="terms" className="p-6">
        <div className="flex items-center gap-2 mb-2">
          <FileText className="h-4 w-4 text-[#635BFF]" />
          <h2 className="text-base font-semibold text-[#0F172A]">Terms & Conditions</h2>
        </div>
        <p className="text-sm text-[#64748B] leading-relaxed">
          Registrations are subject to event capacity and published deadlines. Waitlisted entries are promoted
          automatically in strict FIFO order only when sufficient seats are available for the full individual or
          team registration.
        </p>
      </Card>
    </div>
  );
};
