import axios, { AxiosError, InternalAxiosRequestConfig } from "axios";
import { store } from "@/app/store";
import { tokensRefreshed, loggedOut } from "@/features/auth/authSlice";

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080";

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: { "Content-Type": "application/json" },
});

apiClient.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const accessToken = store.getState().auth.accessToken;
  if (accessToken) {
    config.headers.Authorization = `Bearer ${accessToken}`;
  }
  return config;
});

let refreshInFlight: Promise<string | null> | null = null;

async function refreshAccessToken(): Promise<string | null> {
  const refreshToken = store.getState().auth.refreshToken;
  if (!refreshToken) {
    return null;
  }
  try {
    const response = await axios.post(`${API_BASE_URL}/api/v1/auth/refresh`, { refreshToken });
    const { accessToken, refreshToken: nextRefreshToken, expiresIn } = response.data;
    store.dispatch(tokensRefreshed({ accessToken, refreshToken: nextRefreshToken, expiresIn }));
    return accessToken;
  } catch {
    store.dispatch(loggedOut());
    return null;
  }
}

// Any 401 (other than on the auth endpoints themselves) triggers exactly one
// in-flight refresh attempt, shared across concurrently-failing requests, so
// a burst of requests doesn't hammer /refresh with N parallel calls.
apiClient.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const original = error.config as (InternalAxiosRequestConfig & { _retry?: boolean }) | undefined;
    const isAuthEndpoint = original?.url?.includes("/api/v1/auth/");

    if (error.response?.status === 401 && original && !original._retry && !isAuthEndpoint) {
      original._retry = true;
      refreshInFlight = refreshInFlight ?? refreshAccessToken().finally(() => {
        refreshInFlight = null;
      });
      const newAccessToken = await refreshInFlight;
      if (newAccessToken) {
        original.headers.Authorization = `Bearer ${newAccessToken}`;
        return apiClient(original);
      }
    }
    return Promise.reject(error);
  }
);
