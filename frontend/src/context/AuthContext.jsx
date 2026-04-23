import { createContext, useContext, useEffect, useMemo, useState } from "react";
import { getMe } from "@/api/auth.api";

const AuthContext = createContext(null);

function persistSession(accessToken, user) {
  localStorage.setItem("gitpulse_token", accessToken);
  localStorage.setItem("gitpulse_user", JSON.stringify(user));
}

function clearSession() {
  localStorage.removeItem("gitpulse_token");
  localStorage.removeItem("gitpulse_user");
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const raw = localStorage.getItem("gitpulse_user");
    return raw ? JSON.parse(raw) : null;
  });
  const [isReady, setIsReady] = useState(false);

  useEffect(() => {
    async function bootstrap() {
      const token = localStorage.getItem("gitpulse_token");
      if (!token) {
        setIsReady(true);
        return;
      }

      try {
        const profile = await getMe();
        setUser(profile);
        localStorage.setItem("gitpulse_user", JSON.stringify(profile));
      } catch {
        clearSession();
        setUser(null);
      } finally {
        setIsReady(true);
      }
    }

    bootstrap();
  }, []);

  const value = useMemo(
    () => ({
      user,
      isAuthenticated: Boolean(user),
      isReady,
      setSession: (authResponse) => {
        persistSession(authResponse.accessToken, authResponse.user);
        setUser(authResponse.user);
      },
      logout: () => {
        clearSession();
        setUser(null);
      },
      refreshProfile: async () => {
        const profile = await getMe();
        setUser(profile);
        localStorage.setItem("gitpulse_user", JSON.stringify(profile));
      },
    }),
    [isReady, user],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error("useAuth must be used within AuthProvider");
  }
  return context;
}
