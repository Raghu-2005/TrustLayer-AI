import { apiClient } from "@/api/client";

export interface Profile {
  userId: string;
  displayName: string;
  timezone: string;
  preferredLocale: string;
  darkModeEnabled: boolean;
}

export interface UpdateProfileInput {
  displayName: string;
  timezone: string;
  preferredLocale: string;
  darkModeEnabled: boolean;
}

export const profileApi = {
  getMe: () => apiClient.get<Profile>("/api/v1/users/me"),
  updateMe: (input: UpdateProfileInput) => apiClient.put<Profile>("/api/v1/users/me", input),
};
