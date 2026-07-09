import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import { Link, useNavigate } from "react-router-dom";
import { AxiosError } from "axios";

import { authApi, loginSchema, LoginInput } from "@/features/auth/authApi";
import { useAppDispatch } from "@/app/hooks";
import { loggedIn } from "@/features/auth/authSlice";
import { FormField } from "@/components/FormField";
import { Button } from "@/components/Button";
import { Alert } from "@/components/Alert";

export function LoginPage() {
  const dispatch = useAppDispatch();
  const navigate = useNavigate();
  const [mfaRequired, setMfaRequired] = useState(false);
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<LoginInput>({ resolver: zodResolver(loginSchema) });

  const mutation = useMutation({
    mutationFn: authApi.login,
    onSuccess: (response) => {
      setServerError(null);
      if (response.data.mfaRequired) {
        setMfaRequired(true);
        return;
      }
      if (response.data.tokens) {
        dispatch(loggedIn(response.data.tokens));
        navigate("/dashboard");
      }
    },
    onError: (error: AxiosError<{ detail?: string }>) => {
      setServerError(error.response?.data?.detail ?? "Login failed. Please check your credentials.");
    },
  });

  const onSubmit = (data: LoginInput) => mutation.mutate(data);

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-50 px-4 dark:bg-slate-900">
      <div className="w-full max-w-sm rounded-xl bg-white p-8 shadow-sm dark:bg-slate-800">
        <h1 className="mb-1 text-2xl font-semibold text-slate-900 dark:text-white">Welcome back</h1>
        <p className="mb-6 text-sm text-slate-500 dark:text-slate-400">
          Verify every AI response before you trust it.
        </p>

        {serverError && <Alert kind="error" message={serverError} />}

        <form onSubmit={handleSubmit(onSubmit)} noValidate>
          <FormField label="Email" htmlFor="email" error={errors.email?.message}>
            <input
              id="email"
              type="email"
              autoComplete="email"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 focus:border-brand-500 focus:outline-none dark:border-slate-600 dark:bg-slate-700 dark:text-white"
              {...register("email")}
            />
          </FormField>

          <FormField label="Password" htmlFor="password" error={errors.password?.message}>
            <input
              id="password"
              type="password"
              autoComplete="current-password"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 focus:border-brand-500 focus:outline-none dark:border-slate-600 dark:bg-slate-700 dark:text-white"
              {...register("password")}
            />
          </FormField>

          {mfaRequired && (
            <FormField label="6-digit authentication code" htmlFor="mfaCode" error={errors.mfaCode?.message}>
              <input
                id="mfaCode"
                type="text"
                inputMode="numeric"
                maxLength={6}
                autoFocus
                className="w-full rounded-lg border border-slate-300 px-3 py-2 tracking-widest focus:border-brand-500 focus:outline-none dark:border-slate-600 dark:bg-slate-700 dark:text-white"
                {...register("mfaCode")}
              />
            </FormField>
          )}

          <Button type="submit" loading={mutation.isPending} className="mt-2">
            {mfaRequired ? "Verify and sign in" : "Sign in"}
          </Button>
        </form>

        <div className="mt-6 flex items-center justify-between text-sm">
          <Link to="/forgot-password" className="text-brand-600 hover:underline">
            Forgot password?
          </Link>
          <Link to="/register" className="text-brand-600 hover:underline">
            Create account
          </Link>
        </div>

        <div className="mt-6 border-t border-slate-200 pt-4 dark:border-slate-700">
          <p className="mb-2 text-center text-xs uppercase tracking-wide text-slate-400">Or continue with</p>
          <div className="flex gap-2">
            <a
              href={`${import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080"}/oauth2/authorization/google`}
              className="flex-1 rounded-lg border border-slate-300 py-2 text-center text-sm hover:bg-slate-50 dark:border-slate-600 dark:hover:bg-slate-700"
            >
              Google
            </a>
            <a
              href={`${import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080"}/oauth2/authorization/github`}
              className="flex-1 rounded-lg border border-slate-300 py-2 text-center text-sm hover:bg-slate-50 dark:border-slate-600 dark:hover:bg-slate-700"
            >
              GitHub
            </a>
            <a
              href={`${import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080"}/oauth2/authorization/microsoft`}
              className="flex-1 rounded-lg border border-slate-300 py-2 text-center text-sm hover:bg-slate-50 dark:border-slate-600 dark:hover:bg-slate-700"
            >
              Microsoft
            </a>
          </div>
        </div>
      </div>
    </div>
  );
}
