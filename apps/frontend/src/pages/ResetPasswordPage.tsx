import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation } from "@tanstack/react-query";
import { Link, useNavigate, useSearchParams } from "react-router-dom";
import { AxiosError } from "axios";

import { authApi, resetPasswordSchema, ResetPasswordInput } from "@/features/auth/authApi";
import { FormField } from "@/components/FormField";
import { Button } from "@/components/Button";
import { Alert } from "@/components/Alert";

export function ResetPasswordPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const token = searchParams.get("token") ?? "";
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<ResetPasswordInput>({
    resolver: zodResolver(resetPasswordSchema),
    defaultValues: { token },
  });

  const mutation = useMutation({
    mutationFn: authApi.resetPassword,
    onSuccess: () => navigate("/login"),
    onError: (error: AxiosError<{ detail?: string }>) => {
      setServerError(error.response?.data?.detail ?? "This reset link is invalid or has expired.");
    },
  });

  if (!token) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-50 px-4 dark:bg-slate-900">
        <Alert kind="error" message="Missing reset token. Please use the link from your email." />
      </div>
    );
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-50 px-4 dark:bg-slate-900">
      <div className="w-full max-w-sm rounded-xl bg-white p-8 shadow-sm dark:bg-slate-800">
        <h1 className="mb-6 text-2xl font-semibold text-slate-900 dark:text-white">Choose a new password</h1>

        {serverError && <Alert kind="error" message={serverError} />}

        <form
          onSubmit={handleSubmit((data) => mutation.mutate({ ...data, token }))}
          noValidate
        >
          <input type="hidden" {...register("token")} value={token} />
          <FormField label="New password" htmlFor="newPassword" error={errors.newPassword?.message}>
            <input
              id="newPassword"
              type="password"
              autoComplete="new-password"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 focus:border-brand-500 focus:outline-none dark:border-slate-600 dark:bg-slate-700 dark:text-white"
              {...register("newPassword")}
            />
          </FormField>
          <Button type="submit" loading={mutation.isPending} className="mt-2">
            Update password
          </Button>
        </form>

        <p className="mt-6 text-center text-sm">
          <Link to="/login" className="text-brand-600 hover:underline">
            Back to sign in
          </Link>
        </p>
      </div>
    </div>
  );
}
