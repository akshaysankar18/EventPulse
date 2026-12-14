import React, { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Search, SlidersHorizontal, CalendarX, ChevronLeft, ChevronRight } from 'lucide-react';
import { EventCategory, EventItem, EventMode, PageResponse } from '../../types';
import { eventService } from '../../services/eventService';
import { Input } from '../../components/ui/Input';
import { Select } from '../../components/ui/Select';
import { Button } from '../../components/ui/Button';
import { EventCard } from '../../components/events/EventCard';
import { EventCardSkeleton } from '../../components/ui/Skeleton';
import { EmptyState } from '../../components/ui/EmptyState';

export const ExploreEventsPage: React.FC = () => {
  const [searchParams, setSearchParams] = useSearchParams();

  const [search, setSearch] = useState(searchParams.get('search') || '');
  const [category, setCategory] = useState<EventCategory | ''>(
    (searchParams.get('category') as EventCategory) || ''
  );
  const [mode, setMode] = useState<EventMode | ''>((searchParams.get('mode') as EventMode) || '');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');
  const [availableOnly, setAvailableOnly] = useState(false);
  const [page, setPage] = useState(0);

  const [data, setData] = useState<PageResponse<EventItem> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadEvents = async (targetPage = page) => {
    setLoading(true);
    setError(null);
    try {
      const res = await eventService.searchEvents({
        search: search.trim() || undefined,
        category,
        mode,
        fromDate: fromDate || undefined,
        toDate: toDate ? `${toDate}T23:59:59` : undefined,
        availableOnly,
        page: targetPage,
        size: 9,
      });
      setData(res);
    } catch {
      setError('Unable to load events. Please ensure the backend service is running.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadEvents(page);
  }, [category, mode, availableOnly, page]);

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setPage(0);
    const nextParams = new URLSearchParams();
    if (search.trim()) nextParams.set('search', search.trim());
    if (category) nextParams.set('category', category);
    if (mode) nextParams.set('mode', mode);
    setSearchParams(nextParams);
    loadEvents(0);
  };

  const resetFilters = () => {
    setSearch('');
    setCategory('');
    setMode('');
    setFromDate('');
    setToDate('');
    setAvailableOnly(false);
    setPage(0);
    setSearchParams({});
  };

  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
      <div className="mb-8">
        <h1 className="text-3xl font-bold tracking-tight text-[#0F172A]">Explore Events</h1>
        <p className="mt-1.5 text-sm text-[#64748B]">
          Discover upcoming workshops, hackathons, conferences, and community gatherings sorted by start date.
        </p>
      </div>

      {/* Filters Bar */}
      <form
        onSubmit={handleSearchSubmit}
        className="mb-8 rounded-2xl border border-slate-200 bg-white p-4 sm:p-5 shadow-card space-y-4"
      >
        <div className="grid grid-cols-1 gap-3 md:grid-cols-12">
          <div className="md:col-span-5 relative">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-400" />
            <input
              type="text"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search by event name or venue..."
              className="w-full rounded-lg border border-slate-200 bg-white pl-9 pr-3 py-2 text-sm text-[#0F172A] placeholder:text-slate-400 focus:border-[#635BFF] focus:outline-none focus:ring-2 focus:ring-[#635BFF]/20"
            />
          </div>

          <div className="md:col-span-3">
            <Select
              aria-label="Filter by category"
              value={category}
              onChange={(e) => {
                setPage(0);
                setCategory(e.target.value as EventCategory | '');
              }}
              options={[
                { label: 'All Categories', value: '' },
                { label: 'Technology', value: 'TECHNOLOGY' },
                { label: 'Workshops', value: 'WORKSHOPS' },
                { label: 'Hackathons', value: 'HACKATHONS' },
                { label: 'Conferences', value: 'CONFERENCES' },
                { label: 'Cultural', value: 'CULTURAL' },
                { label: 'Sports', value: 'SPORTS' },
              ]}
            />
          </div>

          <div className="md:col-span-2">
            <Select
              aria-label="Filter by mode"
              value={mode}
              onChange={(e) => {
                setPage(0);
                setMode(e.target.value as EventMode | '');
              }}
              options={[
                { label: 'All Modes', value: '' },
                { label: 'In-Person', value: 'OFFLINE' },
                { label: 'Online', value: 'ONLINE' },
                { label: 'Hybrid', value: 'HYBRID' },
              ]}
            />
          </div>

          <div className="md:col-span-2">
            <Button type="submit" className="w-full" icon={<SlidersHorizontal className="h-3.5 w-3.5" />}>
              Apply
            </Button>
          </div>
        </div>

        <div className="flex flex-wrap items-center justify-between gap-4 border-t border-slate-100 pt-3">
          <div className="flex flex-wrap items-center gap-3">
            <div className="flex items-center gap-2">
              <span className="text-xs text-[#64748B]">From</span>
              <Input
                type="date"
                value={fromDate}
                onChange={(e) => setFromDate(e.target.value)}
                className="w-auto py-1 text-xs"
              />
            </div>
            <div className="flex items-center gap-2">
              <span className="text-xs text-[#64748B]">To</span>
              <Input
                type="date"
                value={toDate}
                onChange={(e) => setToDate(e.target.value)}
                className="w-auto py-1 text-xs"
              />
            </div>
            <label className="inline-flex items-center gap-2 cursor-pointer text-xs font-medium text-[#0F172A]">
              <input
                type="checkbox"
                checked={availableOnly}
                onChange={(e) => {
                  setPage(0);
                  setAvailableOnly(e.target.checked);
                }}
                className="h-4 w-4 rounded border-slate-300 text-[#635BFF] focus:ring-[#635BFF]"
              />
              Open seats only
            </label>
          </div>

          <button
            type="button"
            onClick={resetFilters}
            className="text-xs font-medium text-[#64748B] hover:text-[#0F172A]"
          >
            Reset filters
          </button>
        </div>
      </form>

      {/* Results */}
      {error && (
        <div className="mb-6 rounded-xl border border-red-200 bg-red-50 p-4 text-sm text-red-700">{error}</div>
      )}

      {loading ? (
        <div className="grid grid-cols-1 gap-6 md:grid-cols-2 lg:grid-cols-3">
          {[1, 2, 3, 4, 5, 6].map((i) => (
            <EventCardSkeleton key={i} />
          ))}
        </div>
      ) : !data || data.content.length === 0 ? (
        <EmptyState
          icon={<CalendarX className="h-6 w-6" />}
          title="No matching events found"
          description="Try broadening your search terms, clearing date filters, or browsing all categories."
          action={
            <Button variant="outline" onClick={resetFilters}>
              Clear all filters
            </Button>
          }
        />
      ) : (
        <>
          <div className="mb-4 text-xs text-[#64748B]">
            Showing <span className="font-semibold text-[#0F172A]">{data.content.length}</span> of{' '}
            <span className="font-semibold text-[#0F172A]">{data.totalElements}</span> events
          </div>

          <div className="grid grid-cols-1 gap-6 md:grid-cols-2 lg:grid-cols-3">
            {data.content.map((ev) => (
              <EventCard key={ev.id} event={ev} />
            ))}
          </div>

          {data.totalPages > 1 && (
            <div className="mt-10 flex items-center justify-center gap-3">
              <Button
                variant="outline"
                size="sm"
                disabled={data.first}
                onClick={() => setPage((p) => Math.max(0, p - 1))}
                icon={<ChevronLeft className="h-4 w-4" />}
              >
                Previous
              </Button>
              <span className="text-xs font-medium text-[#64748B]">
                Page {data.page + 1} of {data.totalPages}
              </span>
              <Button
                variant="outline"
                size="sm"
                disabled={data.last}
                onClick={() => setPage((p) => p + 1)}
              >
                Next
                <ChevronRight className="h-4 w-4" />
              </Button>
            </div>
          )}
        </>
      )}
    </div>
  );
};
