import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import { Link } from "react-router-dom";

import { authApi, forgotPasswordSchema, ForgotPasswordInput } from "@/features/auth/authApi";
import { FormField } from "@/components/FormField";
import { Button } from "@/components/Button";
import { Alert } from "@/components/Alert";

export function ForgotPasswordPage() {
  const [sent, setSent] = useState(false);
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<ForgotPasswordInput>({ resolver: zodResolver(forgotPasswordSchema) });

  const mutation = useMutation({
    mutationFn: authApi.forgotPassword,
    onSuccess: () => setSent(true),
    // Deliberately treat errors the same as success in the UI (see
    // ForgotPasswordHandler on the backend) — never reveal whether an
    // email is registered.
    onError: () => setSent(true),
  });

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-50 px-4 dark:bg-slate-900">
      <div className="w-full max-w-sm rounded-xl bg-white p-8 shadow-sm dark:bg-slate-800">
        <h1 className="mb-1 text-2xl font-semibold text-slate-900 dark:text-white">Reset your password</h1>
        <p className="mb-6 text-sm text-slate-500 dark:text-slate-400">
          We'll email you a link if an account matches.
        </p>

        {sent ? (
          <Alert kind="info" message="If that email is registered, a reset link is on its way." />
        ) : (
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
            <Button type="submit" loading={mutation.isPending} className="mt-2">
              Send reset link
            </Button>
          </form>
        )}

        <p className="mt-6 text-center text-sm">
          <Link to="/login" className="text-brand-600 hover:underline">
            Back to sign in
          </Link>
        </p>
      </div>
    </div>
  );
}
