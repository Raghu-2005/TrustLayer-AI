import { createSlice, PayloadAction } from "@reduxjs/toolkit";

export interface AuthState {
  accessToken: string | null;
  refreshToken: string | null;
  expiresAt: number | null; // epoch millis
}

const initialState: AuthState = {
  accessToken: null,
  refreshToken: null,
  expiresAt: null,
};

interface TokenPairPayload {
  accessToken: string;
  refreshToken: string;
  expiresIn: number; // seconds
}

const authSlice = createSlice({
  name: "auth",
  initialState,
  reducers: {
    loggedIn(state, action: PayloadAction<TokenPairPayload>) {
      state.accessToken = action.payload.accessToken;
      state.refreshToken = action.payload.refreshToken;
      state.expiresAt = Date.now() + action.payload.expiresIn * 1000;
    },
    tokensRefreshed(state, action: PayloadAction<TokenPairPayload>) {
      state.accessToken = action.payload.accessToken;
      state.refreshToken = action.payload.refreshToken;
      state.expiresAt = Date.now() + action.payload.expiresIn * 1000;
    },
    loggedOut(state) {
      state.accessToken = null;
      state.refreshToken = null;
      state.expiresAt = null;
    },
  },
});

export const { loggedIn, tokensRefreshed, loggedOut } = authSlice.actions;
export default authSlice.reducer;

export function selectIsAuthenticated(state: { auth: AuthState }): boolean {
  return Boolean(state.auth.accessToken);
}
