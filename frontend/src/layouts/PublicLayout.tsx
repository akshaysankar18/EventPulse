import React, { useState } from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { Menu, X, LayoutDashboard, LogOut, Github, Twitter, Linkedin, Mail } from 'lucide-react';
import { BrandLogo } from '../components/common/BrandLogo';
import { Button } from '../components/ui/Button';
import { useAuth } from '../context/AuthContext';

export const PublicLayout: React.FC = () => {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [mobileOpen, setMobileOpen] = useState(false);

  const dashboardPath = user?.role === 'ORGANIZER' ? '/organizer' : '/dashboard';

  const navLinkClass = ({ isActive }: { isActive: boolean }) =>
    `text-sm font-medium transition-colors ${
      isActive ? 'text-[#635BFF]' : 'text-[#64748B] hover:text-[#0F172A]'
    }`;

  return (
    <div className="min-h-screen flex flex-col bg-[#F8FAFC]">
      <header className="sticky top-0 z-30 border-b border-slate-200/80 bg-white/95 backdrop-blur-sm">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
          <div className="flex items-center gap-8">
            <BrandLogo />
            <nav className="hidden md:flex items-center gap-6">
              <NavLink to="/" end className={navLinkClass}>
                Home
              </NavLink>
              <NavLink to="/events" className={navLinkClass}>
                Explore Events
              </NavLink>
              <NavLink to="/about" className={navLinkClass}>
                About
              </NavLink>
            </nav>
          </div>

          <div className="hidden md:flex items-center gap-3">
            {user ? (
              <>
                <Button
                  variant="outline"
                  size="sm"
                  icon={<LayoutDashboard className="h-3.5 w-3.5" />}
                  onClick={() => navigate(dashboardPath)}
                >
                  {user.role === 'ORGANIZER' ? 'Organizer Console' : 'My Dashboard'}
                </Button>
                <Button
                  variant="ghost"
                  size="sm"
                  icon={<LogOut className="h-3.5 w-3.5" />}
                  onClick={() => {
                    logout();
                    navigate('/');
                  }}
                >
                  Logout
                </Button>
              </>
            ) : (
              <>
                <Link
                  to="/login"
                  className="text-sm font-medium text-[#64748B] hover:text-[#0F172A] px-3 py-2 transition-colors"
                >
                  Login
                </Link>
                <Button size="sm" onClick={() => navigate('/register')}>
                  Get Started
                </Button>
              </>
            )}
          </div>

          <button
            className="md:hidden rounded-lg p-2 text-[#64748B] hover:bg-slate-100"
            onClick={() => setMobileOpen((v) => !v)}
            aria-label="Toggle menu"
          >
            {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
          </button>
        </div>

        {mobileOpen && (
          <div className="md:hidden border-t border-slate-100 bg-white px-4 py-4 space-y-3">
            <div className="flex flex-col space-y-2">
              <Link to="/" onClick={() => setMobileOpen(false)} className="text-sm font-medium text-[#0F172A] py-1">
                Home
              </Link>
              <Link to="/events" onClick={() => setMobileOpen(false)} className="text-sm font-medium text-[#0F172A] py-1">
                Explore Events
              </Link>
              <Link to="/about" onClick={() => setMobileOpen(false)} className="text-sm font-medium text-[#0F172A] py-1">
                About
              </Link>
            </div>
            <div className="pt-2 border-t border-slate-100 flex flex-col gap-2">
              {user ? (
                <>
                  <Button
                    onClick={() => {
                      setMobileOpen(false);
                      navigate(dashboardPath);
                    }}
                  >
                    {user.role === 'ORGANIZER' ? 'Organizer Console' : 'My Dashboard'}
                  </Button>
                  <Button
                    variant="outline"
                    onClick={() => {
                      logout();
                      setMobileOpen(false);
                      navigate('/');
                    }}
                  >
                    Logout
                  </Button>
                </>
              ) : (
                <>
                  <Button
                    variant="outline"
                    onClick={() => {
                      setMobileOpen(false);
                      navigate('/login');
                    }}
                  >
                    Login
                  </Button>
                  <Button
                    onClick={() => {
                      setMobileOpen(false);
                      navigate('/register');
                    }}
                  >
                    Get Started
                  </Button>
                </>
              )}
            </div>
          </div>
        )}
      </header>

      <main className="flex-1">
        <Outlet />
      </main>

      <footer className="border-t border-slate-200 bg-white">
        <div className="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
          <div className="grid grid-cols-1 gap-8 md:grid-cols-4">
            <div className="md:col-span-2">
              <BrandLogo />
              <p className="mt-3 max-w-sm text-sm text-[#64748B] leading-relaxed">
                EventPulse is a centralized event management and registration platform built for college clubs,
                developer communities, and technical organizations.
              </p>
              <div className="mt-4 flex items-center gap-3">
                <a href="https://github.com" target="_blank" rel="noreferrer" className="rounded-lg border border-slate-200 p-2 text-[#64748B] hover:text-[#0F172A] hover:border-slate-300 transition-colors" aria-label="GitHub">
                  <Github className="h-4 w-4" />
                </a>
                <a href="https://twitter.com" target="_blank" rel="noreferrer" className="rounded-lg border border-slate-200 p-2 text-[#64748B] hover:text-[#0F172A] hover:border-slate-300 transition-colors" aria-label="Twitter">
                  <Twitter className="h-4 w-4" />
                </a>
                <a href="https://linkedin.com" target="_blank" rel="noreferrer" className="rounded-lg border border-slate-200 p-2 text-[#64748B] hover:text-[#0F172A] hover:border-slate-300 transition-colors" aria-label="LinkedIn">
                  <Linkedin className="h-4 w-4" />
                </a>
                <a href="mailto:hello@eventpulse.io" className="rounded-lg border border-slate-200 p-2 text-[#64748B] hover:text-[#0F172A] hover:border-slate-300 transition-colors" aria-label="Email">
                  <Mail className="h-4 w-4" />
                </a>
              </div>
            </div>

            <div>
              <h4 className="text-xs font-semibold uppercase tracking-wider text-[#0F172A]">Platform</h4>
              <ul className="mt-3 space-y-2 text-sm text-[#64748B]">
                <li><Link to="/events" className="hover:text-[#0F172A]">Explore Events</Link></li>
                <li><Link to="/about" className="hover:text-[#0F172A]">About EventPulse</Link></li>
                <li><Link to="/login" className="hover:text-[#0F172A]">Sign In</Link></li>
                <li><Link to="/register" className="hover:text-[#0F172A]">Create Account</Link></li>
              </ul>
            </div>

            <div>
              <h4 className="text-xs font-semibold uppercase tracking-wider text-[#0F172A]">Legal & Contact</h4>
              <ul className="mt-3 space-y-2 text-sm text-[#64748B]">
                <li><Link to="/about#contact" className="hover:text-[#0F172A]">Contact Support</Link></li>
                <li><Link to="/about#privacy" className="hover:text-[#0F172A]">Privacy Policy</Link></li>
                <li><Link to="/about#terms" className="hover:text-[#0F172A]">Terms & Conditions</Link></li>
              </ul>
            </div>
          </div>

          <div className="mt-10 border-t border-slate-100 pt-6 flex flex-col sm:flex-row items-center justify-between gap-2 text-xs text-[#64748B]">
            <p>© {new Date().getFullYear()} EventPulse Platform. All rights reserved.</p>
            <p>Built with Spring Boot, PostgreSQL, and React.</p>
          </div>
        </div>
      </footer>
    </div>
  );
};
