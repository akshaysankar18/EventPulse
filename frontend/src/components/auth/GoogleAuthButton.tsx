import React, { useState } from 'react';
import { isSupabaseConfigured, supabase } from '../../services/supabaseClient';
import { useToast } from '../../context/ToastContext';
import { UserRole } from '../../types';

export const OAUTH_INTENT_STORAGE_KEY = 'eventpulse_oauth_intent';

export interface OAuthIntent {
  mode: 'LOGIN' | 'REGISTER';
  role: UserRole;
  organization?: string;
  from?: string;
}

interface GoogleAuthButtonProps {
  mode: 'LOGIN' | 'REGISTER';
  role: UserRole;
  organization?: string;
  from?: string;
  label?: string;
  disabled?: boolean;
}

export const GoogleAuthButton: React.FC<GoogleAuthButtonProps> = ({
  mode,
  role,
  organization,
  from,
  label = 'Continue with Google',
  disabled = false,
}) => {
  const { showToast } = useToast();
  const [redirecting, setRedirecting] = useState(false);

  const handleGoogleSignIn = async () => {
    if (!isSupabaseConfigured || !supabase) {
      showToast({
        type: 'error',
        title: 'Supabase is not configured',
        description: 'Set VITE_SUPABASE_URL and VITE_SUPABASE_ANON_KEY in frontend/.env first.',
      });
      return;
    }

    setRedirecting(true);
    try {
      const intent: OAuthIntent = {
        mode,
        role,
        organization: organization?.trim() || undefined,
        from,
      };
      sessionStorage.setItem(OAUTH_INTENT_STORAGE_KEY, JSON.stringify(intent));

      const { error } = await supabase.auth.signInWithOAuth({
        provider: 'google',
        options: {
          redirectTo: `${window.location.origin}/auth/callback`,
        },
      });

      if (error) {
        throw error;
      }
    } catch (err) {
      sessionStorage.removeItem(OAUTH_INTENT_STORAGE_KEY);
      const message =
        err instanceof Error ? err.message : 'Unable to start Google Sign-In. Check Supabase Google provider settings.';
      showToast({
        type: 'error',
        title: 'Google Sign-In unavailable',
        description: message,
      });
      setRedirecting(false);
    }
  };

  return (
    <button
      type="button"
      onClick={handleGoogleSignIn}
      disabled={disabled || redirecting}
      className="flex w-full items-center justify-center gap-2.5 rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-[#0F172A] shadow-sm transition-all hover:bg-slate-50 hover:border-slate-300 disabled:cursor-not-allowed disabled:opacity-60"
    >
      {redirecting ? (
        <span className="h-4 w-4 animate-spin rounded-full border-2 border-slate-300 border-t-[#635BFF]" />
      ) : (
        <svg className="h-4 w-4 shrink-0" viewBox="0 0 24 24" aria-hidden="true">
          <path
            d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"
            fill="#4285F4"
          />
          <path
            d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"
            fill="#34A853"
          />
          <path
            d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z"
            fill="#FBBC05"
          />
          <path
            d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z"
            fill="#EA4335"
          />
        </svg>
      )}
      <span>{redirecting ? 'Redirecting to Google...' : label}</span>
    </button>
  );
};
