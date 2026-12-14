import React, { useEffect, useRef, useState } from 'react';
import { Link, Navigate, useNavigate, useSearchParams } from 'react-router-dom';
import { AlertCircle, ArrowRight, Briefcase, CheckCircle2, User as UserIcon } from 'lucide-react';
import { RoleMismatchError, useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { isSupabaseConfigured, supabase } from '../../services/supabaseClient';
import { OAUTH_INTENT_STORAGE_KEY, OAuthIntent } from '../../components/auth/GoogleAuthButton';
import { User, UserRole } from '../../types';
import { Card } from '../../components/ui/Card';
import { Input } from '../../components/ui/Input';
import { Button } from '../../components/ui/Button';
import { extractErrorMessage } from '../../utils/formatters';

function resolveRedirectPath(role: UserRole, from?: string): string {
  if (role === 'ORGANIZER') {
    if (from && from.startsWith('/organizer')) {
      return from;
    }
    return '/organizer';
  }
  if (from && !from.startsWith('/organizer')) {
    return from;
  }
  return '/dashboard';
}

function readStoredIntent(): OAuthIntent {
  try {
    const raw = sessionStorage.getItem(OAUTH_INTENT_STORAGE_KEY);
    if (!raw) {
      return { mode: 'LOGIN', role: 'PARTICIPANT' };
    }
    const parsed = JSON.parse(raw) as Partial<OAuthIntent>;
    return {
      mode: parsed.mode === 'REGISTER' ? 'REGISTER' : 'LOGIN',
      role: parsed.role === 'ORGANIZER' ? 'ORGANIZER' : 'PARTICIPANT',
      organization: parsed.organization,
      from: parsed.from,
    };
  } catch {
    return { mode: 'LOGIN', role: 'PARTICIPANT' };
  }
}

export const AuthCallbackPage: React.FC = () => {
  const { user: currentUser, loginWithSupabase, acceptAuthenticatedSession } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const handledRef = useRef(false);

  const [statusMessage, setStatusMessage] = useState('Completing Google sign-in...');
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [needsOrganization, setNeedsOrganization] = useState(false);
  const [organization, setOrganization] = useState('');
  const [organizationError, setOrganizationError] = useState<string | null>(null);
  const [submittingOrg, setSubmittingOrg] = useState(false);

  const [supabaseAccessToken, setSupabaseAccessToken] = useState<string | null>(null);
  const [savedIntent, setSavedIntent] = useState<OAuthIntent>({ mode: 'LOGIN', role: 'PARTICIPANT' });
  const [roleMismatchSession, setRoleMismatchSession] = useState<{
    message: string;
    user: User;
    accessToken: string;
  } | null>(null);

  const finalizeExchange = async (
    accessToken: string,
    intent: OAuthIntent,
    overrideRole?: UserRole,
    overrideOrg?: string
  ) => {
    const targetRole = overrideRole ?? intent.role;
    const targetOrg = overrideOrg ?? intent.organization;

    try {
      const authenticatedUser = await loginWithSupabase({
        accessToken,
        role: targetRole,
        organization: targetOrg,
        expectedRole: intent.mode === 'LOGIN' && targetRole === 'ORGANIZER' ? 'ORGANIZER' : undefined,
      });

      showToast({
        type: 'success',
        title: `Welcome, ${authenticatedUser.fullName}`,
        description:
          authenticatedUser.role === 'ORGANIZER'
            ? 'Signed in to Organizer Console with Google.'
            : 'Signed in to Participant Portal with Google.',
      });

      navigate(resolveRedirectPath(authenticatedUser.role, intent.from), { replace: true });
    } catch (err) {
      if (err instanceof RoleMismatchError) {
        setRoleMismatchSession({
          message: err.message,
          user: err.user,
          accessToken: err.accessToken,
        });
        return;
      }

      const msg = extractErrorMessage(err, 'Unable to complete Google sign-in.');
      if (msg.toLowerCase().includes('organization name is required')) {
        setNeedsOrganization(true);
        return;
      }
      setErrorMessage(msg);
    }
  };

  useEffect(() => {
    if (handledRef.current || currentUser) {
      return;
    }
    handledRef.current = true;

    const runCallback = async () => {
      const hashParams = new URLSearchParams(window.location.hash.replace(/^#/, ''));
      const oauthError =
        searchParams.get('error_description') ||
        hashParams.get('error_description') ||
        searchParams.get('error') ||
        hashParams.get('error');

      if (oauthError) {
        sessionStorage.removeItem(OAUTH_INTENT_STORAGE_KEY);
        setErrorMessage(oauthError);
        return;
      }

      if (!isSupabaseConfigured || !supabase) {
        sessionStorage.removeItem(OAUTH_INTENT_STORAGE_KEY);
        setErrorMessage('Supabase is not configured in frontend/.env.');
        return;
      }

      const client = supabase;
      const intent = readStoredIntent();
      setSavedIntent(intent);
      if (intent.organization) {
        setOrganization(intent.organization);
      }

      try {
        let session = (await client.auth.getSession()).data.session;

        const code = searchParams.get('code');
        if (!session && code) {
          const { data, error } = await client.auth.exchangeCodeForSession(code);
          if (error) {
            throw error;
          }
          session = data.session;
        }

        if (!session) {
          session = await new Promise((resolve) => {
            const timeout = window.setTimeout(() => {
              subscription.unsubscribe();
              resolve(null);
            }, 2000);
            const {
              data: { subscription },
            } = client.auth.onAuthStateChange((_event, nextSession) => {
              if (nextSession) {
                window.clearTimeout(timeout);
                subscription.unsubscribe();
                resolve(nextSession);
              }
            });
          });
        }

        if (!session?.access_token) {
          sessionStorage.removeItem(OAUTH_INTENT_STORAGE_KEY);
          setErrorMessage('Google sign-in session could not be verified. Please try signing in again.');
          return;
        }

        sessionStorage.removeItem(OAUTH_INTENT_STORAGE_KEY);
        setSupabaseAccessToken(session.access_token);
        setStatusMessage('Verifying your EventPulse account...');

        await finalizeExchange(session.access_token, intent);
      } catch (err) {
        sessionStorage.removeItem(OAUTH_INTENT_STORAGE_KEY);
        setErrorMessage(extractErrorMessage(err, 'Google authentication failed. Please try again.'));
      }
    };

    runCallback();
  }, [currentUser, searchParams]);

  if (currentUser && !needsOrganization && !roleMismatchSession) {
    return <Navigate to={currentUser.role === 'ORGANIZER' ? '/organizer' : '/dashboard'} replace />;
  }

  const handleOrganizerSetupSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!supabaseAccessToken) return;
    if (organization.trim().length < 2) {
      setOrganizationError('Organization name must be at least 2 characters.');
      return;
    }
    setOrganizationError(null);
    setSubmittingOrg(true);
    try {
      await finalizeExchange(supabaseAccessToken, savedIntent, 'ORGANIZER', organization.trim());
    } finally {
      setSubmittingOrg(false);
    }
  };

  const handleContinueAsParticipant = async () => {
    if (!supabaseAccessToken) return;
    setSubmittingOrg(true);
    setNeedsOrganization(false);
    try {
      await finalizeExchange(supabaseAccessToken, { ...savedIntent, mode: 'REGISTER' }, 'PARTICIPANT', undefined);
    } finally {
      setSubmittingOrg(false);
    }
  };

  const handleAcceptParticipantMismatch = () => {
    if (!roleMismatchSession) return;
    const authenticatedUser = acceptAuthenticatedSession(
      roleMismatchSession.accessToken,
      roleMismatchSession.user
    );
    showToast({
      type: 'success',
      title: `Welcome back, ${authenticatedUser.fullName}`,
      description: 'Signed in to Participant Portal.',
    });
    navigate(resolveRedirectPath(authenticatedUser.role, savedIntent.from), { replace: true });
  };

  return (
    <div className="mx-auto flex min-h-[calc(100vh-14rem)] max-w-md items-center px-4 py-12">
      <Card className="w-full p-6 sm:p-8">
        {needsOrganization ? (
          <div>
            <div className="mb-4 flex h-10 w-10 items-center justify-center rounded-xl bg-[#635BFF]/10 text-[#635BFF]">
              <Briefcase className="h-5 w-5" />
            </div>
            <h1 className="text-xl font-bold text-[#0F172A]">Complete Organizer Setup</h1>
            <p className="mt-1 text-sm text-[#64748B]">
              Enter your college club or organization name to finish creating your EventPulse Organizer account.
            </p>
            <form onSubmit={handleOrganizerSetupSubmit} className="mt-5 space-y-4">
              <Input
                label="Organization / Club Name"
                placeholder="ACM Student Chapter & Tech Guild"
                value={organization}
                onChange={(e) => {
                  setOrganization(e.target.value);
                  setOrganizationError(null);
                }}
                error={organizationError ?? undefined}
                autoFocus
              />
              <Button
                type="submit"
                className="w-full"
                size="lg"
                loading={submittingOrg}
                icon={<CheckCircle2 className="h-4 w-4" />}
              >
                Finish Organizer Sign-Up
              </Button>
              <button
                type="button"
                onClick={handleContinueAsParticipant}
                disabled={submittingOrg}
                className="flex w-full items-center justify-center gap-1.5 rounded-xl border border-slate-200 px-4 py-2 text-xs font-semibold text-[#64748B] hover:bg-slate-50 hover:text-[#0F172A]"
              >
                <UserIcon className="h-3.5 w-3.5" />
                Continue as Participant instead
              </button>
            </form>
          </div>
        ) : roleMismatchSession ? (
          <div>
            <div className="mb-4 flex h-10 w-10 items-center justify-center rounded-xl bg-amber-50 text-amber-600">
              <AlertCircle className="h-5 w-5" />
            </div>
            <h1 className="text-xl font-bold text-[#0F172A]">Participant Account Found</h1>
            <p className="mt-1.5 text-sm text-[#64748B] leading-relaxed">{roleMismatchSession.message}</p>
            <div className="mt-5 space-y-2.5">
              <Button
                type="button"
                className="w-full"
                onClick={handleAcceptParticipantMismatch}
                icon={<ArrowRight className="h-4 w-4" />}
              >
                Continue to Participant Portal
              </Button>
              <Link
                to="/login"
                className="flex w-full items-center justify-center rounded-xl border border-slate-200 px-4 py-2.5 text-sm font-semibold text-[#0F172A] hover:bg-slate-50"
              >
                Back to Sign In
              </Link>
            </div>
          </div>
        ) : errorMessage ? (
          <div>
            <div className="mb-4 flex h-10 w-10 items-center justify-center rounded-xl bg-red-50 text-red-600">
              <AlertCircle className="h-5 w-5" />
            </div>
            <h1 className="text-xl font-bold text-[#0F172A]">Google Sign-In Failed</h1>
            <p className="mt-1.5 text-sm text-red-700 leading-relaxed">{errorMessage}</p>
            <div className="mt-6 flex gap-3">
              <Link
                to="/login"
                className="flex flex-1 items-center justify-center rounded-xl bg-[#635BFF] px-4 py-2.5 text-sm font-semibold text-white hover:bg-[#5249F5]"
              >
                Back to Sign In
              </Link>
            </div>
          </div>
        ) : (
          <div className="flex flex-col items-center py-6 text-center">
            <div className="h-9 w-9 animate-spin rounded-full border-4 border-[#635BFF]/20 border-t-[#635BFF]" />
            <h1 className="mt-4 text-lg font-semibold text-[#0F172A]">{statusMessage}</h1>
            <p className="mt-1 text-xs text-[#64748B]">Please wait while we verify your session.</p>
          </div>
        )}
      </Card>
    </div>
  );
};
