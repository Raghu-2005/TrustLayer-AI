import { describe, expect, it } from "vitest";
import authReducer, { loggedIn, loggedOut, tokensRefreshed } from "@/features/auth/authSlice";

describe("authSlice", () => {
  const initialState = { accessToken: null, refreshToken: null, expiresAt: null };

  it("starts unauthenticated", () => {
    expect(authReducer(undefined, { type: "@@INIT" })).toEqual(initialState);
  });

  it("loggedIn stores tokens and computes expiresAt", () => {
    const before = Date.now();
    const state = authReducer(
      initialState,
      loggedIn({ accessToken: "a", refreshToken: "r", expiresIn: 900 })
    );
    expect(state.accessToken).toBe("a");
    expect(state.refreshToken).toBe("r");
    expect(state.expiresAt).toBeGreaterThanOrEqual(before + 900 * 1000);
  });

  it("tokensRefreshed replaces both tokens", () => {
    const loggedInState = authReducer(
      initialState,
      loggedIn({ accessToken: "a", refreshToken: "r", expiresIn: 900 })
    );
    const refreshed = authReducer(
      loggedInState,
      tokensRefreshed({ accessToken: "a2", refreshToken: "r2", expiresIn: 900 })
    );
    expect(refreshed.accessToken).toBe("a2");
    expect(refreshed.refreshToken).toBe("r2");
  });

  it("loggedOut clears all token state", () => {
    const loggedInState = authReducer(
      initialState,
      loggedIn({ accessToken: "a", refreshToken: "r", expiresIn: 900 })
    );
    const state = authReducer(loggedInState, loggedOut());
    expect(state).toEqual(initialState);
  });
});
