import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { AxiosError } from "axios";

import { authApi, registerSchema, RegisterInput } from "@/features/auth/authApi";
import { FormField } from "@/components/FormField";
import { Button } from "@/components/Button";
import { Alert } from "@/components/Alert";

export function RegisterPage() {
  const [done, setDone] = useState(false);
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<RegisterInput>({ resolver: zodResolver(registerSchema) });

  const mutation = useMutation({
    mutationFn: authApi.register,
    onSuccess: () => setDone(true),
    onError: (error: AxiosError<{ detail?: string }>) => {
      setServerError(error.response?.data?.detail ?? "Registration failed. Please try again.");
    },
  });

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-50 px-4 dark:bg-slate-900">
      <div className="w-full max-w-sm rounded-xl bg-white p-8 shadow-sm dark:bg-slate-800">
        <h1 className="mb-1 text-2xl font-semibold text-slate-900 dark:text-white">Create your account</h1>
        <p className="mb-6 text-sm text-slate-500 dark:text-slate-400">
          Start verifying AI responses in minutes.
        </p>

        {done ? (
          <Alert
            kind="success"
            message="Check your inbox for a verification link before signing in."
          />
        ) : (
          <>
            {serverError && <Alert kind="error" message={serverError} />}
            <form onSubmit={handleSubmit((data) => mutation.mutate(data))} noValidate>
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
                  autoComplete="new-password"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 focus:border-brand-500 focus:outline-none dark:border-slate-600 dark:bg-slate-700 dark:text-white"
                  {...register("password")}
                />
              </FormField>

              <Button type="submit" loading={mutation.isPending} className="mt-2">
                Create account
              </Button>
            </form>
          </>
        )}

        <p className="mt-6 text-center text-sm">
          Already have an account?{" "}
          <Link to="/login" className="text-brand-600 hover:underline">
            Sign in
          </Link>
        </p>
      </div>
    </div>
  );
}
