import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { authApi } from "@/features/auth/authApi";
import { Alert } from "@/components/Alert";

type Status = "verifying" | "success" | "error";

export function VerifyEmailPage() {
  const [searchParams] = useSearchParams();
  const [status, setStatus] = useState<Status>("verifying");
  const token = searchParams.get("token");

  useEffect(() => {
    if (!token) {
      setStatus("error");
      return;
    }
    authApi
      .verifyEmail(token)
      .then(() => setStatus("success"))
      .catch(() => setStatus("error"));
  }, [token]);

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-50 px-4 dark:bg-slate-900">
      <div className="w-full max-w-sm rounded-xl bg-white p-8 text-center shadow-sm dark:bg-slate-800">
        {status === "verifying" && <p className="text-slate-600 dark:text-slate-300">Verifying your email…</p>}
        {status === "success" && (
          <>
            <Alert kind="success" message="Your email is verified. You can sign in now." />
            <Link to="/login" className="text-brand-600 hover:underline">
              Go to sign in
            </Link>
          </>
        )}
        {status === "error" && (
          <Alert kind="error" message="This verification link is invalid or has expired." />
        )}
      </div>
    </div>
  );
}
