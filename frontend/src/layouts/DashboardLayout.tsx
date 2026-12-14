import React, { useState } from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  Calendar,
  Ticket,
  User as UserIcon,
  PlusCircle,
  QrCode,
  Compass,
  LogOut,
  Menu,
  X,
} from 'lucide-react';
import { BrandLogo } from '../components/common/BrandLogo';
import { NotificationBell } from '../components/common/NotificationBell';
import { Badge } from '../components/ui/Badge';
import { useAuth } from '../context/AuthContext';

export const DashboardLayout: React.FC = () => {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const isOrganizer = user?.role === 'ORGANIZER';

  const navItems = isOrganizer
    ? [
        { to: '/organizer', label: 'Overview', icon: LayoutDashboard, end: true },
        { to: '/organizer/events', label: 'Manage Events', icon: Calendar, end: true },
        { to: '/organizer/events/new', label: 'Create Event', icon: PlusCircle, end: true },
        { to: '/organizer/check-in', label: 'QR Check-In', icon: QrCode, end: true },
        { to: '/organizer/profile', label: 'Profile', icon: UserIcon, end: true },
      ]
    : [
        { to: '/dashboard', label: 'Overview', icon: LayoutDashboard, end: true },
        { to: '/dashboard/events', label: 'My Events', icon: Calendar, end: true },
        { to: '/dashboard/tickets', label: 'My Tickets', icon: Ticket, end: true },
        { to: '/dashboard/profile', label: 'Profile', icon: UserIcon, end: true },
      ];

  const linkClass = ({ isActive }: { isActive: boolean }) =>
    `flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
      isActive
        ? 'bg-[#635BFF]/10 text-[#635BFF]'
        : 'text-[#64748B] hover:bg-slate-100 hover:text-[#0F172A]'
    }`;

  const SidebarContent = (
    <div className="flex h-full flex-col justify-between p-4">
      <div>
        <div className="flex items-center justify-between px-2 pb-6">
          <BrandLogo />
          <button
            onClick={() => setSidebarOpen(false)}
            className="lg:hidden rounded-lg p-1 text-slate-400 hover:bg-slate-100"
            aria-label="Close sidebar"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <div className="mb-4 px-2">
          <Badge variant={isOrganizer ? 'accent' : 'success'}>
            {isOrganizer ? 'Organizer Workspace' : 'Participant Portal'}
          </Badge>
        </div>

        <nav className="space-y-1">
          {navItems.map((item) => {
            const Icon = item.icon;
            return (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                onClick={() => setSidebarOpen(false)}
                className={linkClass}
              >
                <Icon className="h-4 w-4 shrink-0" />
                {item.label}
              </NavLink>
            );
          })}
        </nav>

        <div className="mt-6 border-t border-slate-100 pt-4">
          <Link
            to="/events"
            className="flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium text-[#64748B] hover:bg-slate-100 hover:text-[#0F172A] transition-colors"
          >
            <Compass className="h-4 w-4" />
            Explore Public Events
          </Link>
        </div>
      </div>

      <div className="border-t border-slate-100 pt-4">
        <div className="mb-3 px-2">
          <p className="truncate text-sm font-semibold text-[#0F172A]">{user?.fullName}</p>
          <p className="truncate text-xs text-[#64748B]">{user?.email}</p>
        </div>
        <button
          onClick={() => {
            logout();
            navigate('/');
          }}
          className="flex w-full items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium text-red-600 hover:bg-red-50 transition-colors"
        >
          <LogOut className="h-4 w-4" />
          Sign Out
        </button>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen bg-[#F8FAFC] flex">
      {/* Desktop Sidebar */}
      <aside className="hidden lg:block w-64 shrink-0 border-r border-slate-200 bg-white">
        <div className="sticky top-0 h-screen">{SidebarContent}</div>
      </aside>

      {/* Mobile Drawer */}
      {sidebarOpen && (
        <div className="fixed inset-0 z-40 lg:hidden flex">
          <div className="fixed inset-0 bg-slate-900/40" onClick={() => setSidebarOpen(false)} />
          <aside className="relative z-50 w-64 bg-white h-full border-r border-slate-200">
            {SidebarContent}
          </aside>
        </div>
      )}

      <div className="flex-1 flex flex-col min-w-0">
        <header className="sticky top-0 z-20 flex h-16 items-center justify-between border-b border-slate-200 bg-white/95 backdrop-blur-sm px-4 sm:px-6 lg:px-8">
          <div className="flex items-center gap-3">
            <button
              onClick={() => setSidebarOpen(true)}
              className="lg:hidden rounded-lg p-2 text-[#64748B] hover:bg-slate-100"
              aria-label="Open menu"
            >
              <Menu className="h-5 w-5" />
            </button>
            <span className="text-sm font-medium text-[#64748B] hidden sm:inline">
              {isOrganizer ? 'EventPulse Organizer Console' : 'EventPulse Participant Dashboard'}
            </span>
          </div>

          <div className="flex items-center gap-3">
            <NotificationBell />
            <div className="hidden sm:flex items-center gap-2 rounded-lg border border-slate-200 bg-slate-50 px-3 py-1.5">
              <div className="flex h-6 w-6 items-center justify-center rounded-full bg-[#635BFF] text-xs font-semibold text-white">
                {user?.fullName?.charAt(0).toUpperCase()}
              </div>
              <span className="text-xs font-medium text-[#0F172A]">{user?.fullName}</span>
            </div>
          </div>
        </header>

        <main className="flex-1 p-4 sm:p-6 lg:p-8 max-w-7xl w-full mx-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
};
