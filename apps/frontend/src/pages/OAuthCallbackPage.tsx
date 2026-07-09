import { useEffect } from "react";
import { useNavigate } from "react-router-dom";
import { useAppDispatch } from "@/app/hooks";
import { loggedIn } from "@/features/auth/authSlice";

/**
 * auth-service's OAuth2LoginSuccessHandler redirects here with the token
 * pair in the URL *fragment* (never the query string) so tokens never hit
 * server access logs or browser history entries that include query params.
 */
export function OAuthCallbackPage() {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();

  useEffect(() => {
    const fragment = new URLSearchParams(window.location.hash.replace(/^#/, ""));
    const accessToken = fragment.get("access_token");
    const refreshToken = fragment.get("refresh_token");
    const expiresIn = Number(fragment.get("expires_in") ?? "900");

    if (accessToken && refreshToken) {
      dispatch(loggedIn({ accessToken, refreshToken, expiresIn }));
      navigate("/dashboard", { replace: true });
    } else {
      navigate("/login?error=oauth_failed", { replace: true });
    }
  }, [dispatch, navigate]);

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-50 dark:bg-slate-900">
      <p className="text-slate-600 dark:text-slate-300">Signing you in…</p>
    </div>
  );
}
