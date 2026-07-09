import { apiClient } from "@/api/client";
import { z } from "zod";

export const registerSchema = z.object({
  email: z.string().email("Enter a valid email address"),
  password: z.string().min(12, "Must be at least 12 characters"),
});
export type RegisterInput = z.infer<typeof registerSchema>;

export const loginSchema = z.object({
  email: z.string().email("Enter a valid email address"),
  password: z.string().min(1, "Password is required"),
  mfaCode: z.string().optional(),
});
export type LoginInput = z.infer<typeof loginSchema>;

export const forgotPasswordSchema = z.object({
  email: z.string().email("Enter a valid email address"),
});
export type ForgotPasswordInput = z.infer<typeof forgotPasswordSchema>;

export const resetPasswordSchema = z.object({
  token: z.string().min(1),
  newPassword: z.string().min(12, "Must be at least 12 characters"),
});
export type ResetPasswordInput = z.infer<typeof resetPasswordSchema>;

export interface TokenPairResponse {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
}

export interface LoginResponse {
  mfaRequired: boolean;
  tokens: TokenPairResponse | null;
}

export const authApi = {
  register: (input: RegisterInput) => apiClient.post<void>("/api/v1/auth/register", input),

  verifyEmail: (token: string) => apiClient.post<void>("/api/v1/auth/verify-email", { token }),

  login: (input: LoginInput) => apiClient.post<LoginResponse>("/api/v1/auth/login", input),

  forgotPassword: (input: ForgotPasswordInput) =>
    apiClient.post<void>("/api/v1/auth/forgot-password", input),

  resetPassword: (input: ResetPasswordInput) =>
    apiClient.post<void>("/api/v1/auth/reset-password", input),

  enableMfa: () => apiClient.post<{ secret: string; otpAuthUri: string }>("/api/v1/auth/mfa/enable"),

  verifyMfa: (code: string) => apiClient.post<void>("/api/v1/auth/mfa/verify", { code }),
};
