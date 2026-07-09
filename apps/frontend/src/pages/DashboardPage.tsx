import { useForm } from "react-hook-form";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useEffect } from "react";

import { profileApi, UpdateProfileInput } from "@/features/profile/profileApi";
import { useAppDispatch } from "@/app/hooks";
import { loggedOut } from "@/features/auth/authSlice";
import { FormField } from "@/components/FormField";
import { Button } from "@/components/Button";
import { Alert } from "@/components/Alert";

export function DashboardPage() {
  const dispatch = useAppDispatch();
  const queryClient = useQueryClient();

  const profileQuery = useQuery({
    queryKey: ["profile", "me"],
    queryFn: () => profileApi.getMe().then((r) => r.data),
  });

  const { register, handleSubmit, reset } = useForm<UpdateProfileInput>();

  useEffect(() => {
    if (profileQuery.data) {
      reset(profileQuery.data);
    }
  }, [profileQuery.data, reset]);

  const updateMutation = useMutation({
    mutationFn: profileApi.updateMe,
    onSuccess: (response) => {
      queryClient.setQueryData(["profile", "me"], response.data);
    },
  });

  return (
    <div className="min-h-screen bg-slate-50 dark:bg-slate-900">
      <header className="flex items-center justify-between border-b border-slate-200 bg-white px-6 py-4 dark:border-slate-700 dark:bg-slate-800">
        <h1 className="text-lg font-semibold text-slate-900 dark:text-white">AI Trust Verification Platform</h1>
        <Button variant="secondary" className="w-auto px-4" onClick={() => dispatch(loggedOut())}>
          Sign out
        </Button>
      </header>

      <main className="mx-auto max-w-2xl px-6 py-10">
        <div className="mb-8 rounded-xl border border-dashed border-slate-300 bg-white p-6 text-slate-600 dark:border-slate-600 dark:bg-slate-800 dark:text-slate-300">
          <h2 className="mb-1 text-base font-semibold text-slate-900 dark:text-white">
            Verification workspace — coming in Phase 2
          </h2>
          <p className="text-sm">
            Pasting an AI response for hallucination/trust-score analysis lands here once the
            Verification, Evidence, and AI services are built (see the project roadmap). For now,
            this dashboard demonstrates the real, working identity layer: your session was
            established through the actual Auth Service and Gateway, and the profile below is
            read from and written to the real User Service.
          </p>
        </div>

        <div className="rounded-xl bg-white p-6 shadow-sm dark:bg-slate-800">
          <h2 className="mb-4 text-base font-semibold text-slate-900 dark:text-white">Your profile</h2>

          {profileQuery.isLoading && <p className="text-slate-500">Loading…</p>}
          {profileQuery.isError && <Alert kind="error" message="Could not load your profile." />}

          {profileQuery.data && (
            <form onSubmit={handleSubmit((data) => updateMutation.mutate(data))} noValidate>
              <FormField label="Display name" htmlFor="displayName">
                <input
                  id="displayName"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 focus:border-brand-500 focus:outline-none dark:border-slate-600 dark:bg-slate-700 dark:text-white"
                  {...register("displayName")}
                />
              </FormField>

              <FormField label="Timezone" htmlFor="timezone">
                <input
                  id="timezone"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 focus:border-brand-500 focus:outline-none dark:border-slate-600 dark:bg-slate-700 dark:text-white"
                  {...register("timezone")}
                />
              </FormField>

              <FormField label="Preferred locale" htmlFor="preferredLocale">
                <input
                  id="preferredLocale"
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 focus:border-brand-500 focus:outline-none dark:border-slate-600 dark:bg-slate-700 dark:text-white"
                  {...register("preferredLocale")}
                />
              </FormField>

              <label className="mb-4 flex items-center gap-2 text-sm text-slate-700 dark:text-slate-200">
                <input type="checkbox" {...register("darkModeEnabled")} />
                Dark mode
              </label>

              {updateMutation.isSuccess && <Alert kind="success" message="Profile updated." />}

              <Button type="submit" loading={updateMutation.isPending}>
                Save changes
              </Button>
            </form>
          )}
        </div>
      </main>
    </div>
  );
}
