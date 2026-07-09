import { configureStore } from "@reduxjs/toolkit";
import authReducer from "@/features/auth/authSlice";

/**
 * Tokens are kept in memory only (Redux state), never in localStorage or
 * sessionStorage — deliberate, to avoid handing a refresh token to any
 * successful XSS. The tradeoff: a full page reload logs the user out
 * (refresh token is gone), same as GitHub/GitLab's session behavior when
 * using in-memory tokens. Moving refresh-token issuance to an httpOnly
 * cookie set directly by auth-service is the natural next hardening step
 * once the frontend has a same-site deployment story (tracked as a
 * Phase 2+ consideration, not required for Phase 1 to be "real").
 */
export const store = configureStore({
  reducer: {
    auth: authReducer,
  },
});

export type RootState = ReturnType<typeof store.getState>;
export type AppDispatch = typeof store.dispatch;
