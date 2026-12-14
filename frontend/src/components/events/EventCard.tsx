import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { Calendar, MapPin, Users, ArrowRight, Globe } from 'lucide-react';
import { EventItem } from '../../types';
import { Card } from '../ui/Card';
import { Badge } from '../ui/Badge';
import { categoryLabel, formatDateTime, formatEventFee, modeLabel } from '../../utils/formatters';

interface EventCardProps {
  event: EventItem;
}

export const EventCard: React.FC<EventCardProps> = ({ event }) => {
  const [imgFailed, setImgFailed] = useState(false);
  const deadlinePassed = new Date(event.registrationDeadline).getTime() < Date.now();
  const isClosed = event.status !== 'PUBLISHED' || deadlinePassed;
  const isFull = event.availableSeats <= 0;

  return (
    <Card hover className="flex flex-col overflow-hidden h-full">
      <div className="relative h-44 w-full bg-slate-100 overflow-hidden">
        {event.bannerUrl && !imgFailed ? (
          <img
            src={event.bannerUrl}
            alt={event.name}
            onError={() => setImgFailed(true)}
            className="h-full w-full object-cover transition-transform duration-300 hover:scale-105"
          />
        ) : (
          <div className="flex h-full w-full items-center justify-center bg-slate-900 text-slate-400">
            <Calendar className="h-10 w-10" />
          </div>
        )}
        <div className="absolute top-3 left-3 flex flex-wrap gap-1.5">
          <Badge variant="accent" className="bg-white/95 backdrop-blur-sm">
            {categoryLabel(event.category)}
          </Badge>
          <Badge variant="neutral" className="bg-white/95 backdrop-blur-sm">
            <Globe className="h-3 w-3" />
            {modeLabel(event.eventMode)}
          </Badge>
          <Badge
            variant={event.registrationType === 'PAID' ? 'accent' : 'success'}
            className="bg-white/95 backdrop-blur-sm"
          >
            {formatEventFee(event.registrationType, event.registrationFee, event.currency)}
          </Badge>
        </div>
      </div>

      <div className="flex flex-1 flex-col p-5">
        <div className="flex items-center justify-between gap-2 mb-2">
          {isClosed ? (
            <Badge variant="danger">Registration Closed</Badge>
          ) : isFull ? (
            <Badge variant="warning">Waitlist Open ({event.waitlistedCount})</Badge>
          ) : (
            <Badge variant="success">{event.availableSeats} seats left</Badge>
          )}
          <span className="text-xs font-medium text-[#64748B]">
            {event.allowTeam && event.allowIndividual
              ? 'Individual / Team'
              : event.allowTeam
              ? `Team (${event.minTeamSize}-${event.maxTeamSize})`
              : 'Individual'}
          </span>
        </div>

        <h3 className="text-base font-semibold text-[#0F172A] line-clamp-2 leading-snug">
          {event.name}
        </h3>

        <div className="mt-3 space-y-1.5 text-xs text-[#64748B]">
          <div className="flex items-center gap-2">
            <Calendar className="h-3.5 w-3.5 text-slate-400 shrink-0" />
            <span className="truncate">{formatDateTime(event.startDateTime)}</span>
          </div>
          <div className="flex items-center gap-2">
            <MapPin className="h-3.5 w-3.5 text-slate-400 shrink-0" />
            <span className="truncate">{event.venue}</span>
          </div>
          <div className="flex items-center gap-2">
            <Users className="h-3.5 w-3.5 text-slate-400 shrink-0" />
            <span>
              {event.confirmedSeats} / {event.maxParticipants} registered
            </span>
          </div>
        </div>

        <div className="mt-auto pt-4 border-t border-slate-100 mt-4">
          <Link
            to={`/events/${event.slug || event.id}`}
            className="inline-flex w-full items-center justify-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2 text-sm font-medium text-[#0F172A] hover:border-[#635BFF] hover:text-[#635BFF] transition-colors"
          >
            View Details
            <ArrowRight className="h-3.5 w-3.5" />
          </Link>
        </div>
      </div>
    </Card>
  );
};
