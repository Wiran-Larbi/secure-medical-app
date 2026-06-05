import { createContext, useContext, useState, useEffect, useCallback, useMemo } from "react";
import api, { setAccessToken, getAccessToken } from "../services/api";
import toast from "react-hot-toast";

const ContextApi = createContext();

export const ContextProvider = ({ children }) => {
  const [currentUser, setCurrentUser]   = useState(null);
  const [isAdmin, setIsAdmin]           = useState(false);
  const [openSidebar, setOpenSidebar]   = useState(true);
  const [isLoading, setIsLoading]       = useState(true); // prevents flash of login page on refresh
  const [refreshAttempted, setRefreshAttempted] = useState(false); // prevent refresh loop

  // ── Derive isAuthenticated from currentUser (stable reference) ─────────────
  const isAuthenticated = useMemo(() => !!currentUser, [currentUser]);

  // ── Derive isAdmin from currentUser — never from localStorage ──────────────
  const applyUserData = (data) => {
    setCurrentUser(data);
    const admin = data?.roles?.includes("ROLE_ADMIN") ?? false;
    setIsAdmin(admin);
  };

  // ── Logout — tells backend to blacklist token and clear Redis ──────────────
  const logout = useCallback(async () => {
    try {
      await api.post("/auth/public/logout");
    } catch (error) {
      // Even if the request fails, clear local state
      console.error("Logout request failed", error);
    } finally {
      setAccessToken(null);
      setCurrentUser(null);
      setIsAdmin(false);
      sessionStorage.removeItem("CSRF_TOKEN");
    }
  }, []);

  // ── Fetch user details after we have a valid access token ──────────────────
  const fetchUser = useCallback(async () => {
    try {
      const { data } = await api.get("/auth/user");
      applyUserData(data);
    } catch (error) {
      console.error("Error fetching current user", error);
      toast.error("Session expired, please log in again");
      logout();
    }
  }, [logout]);

  // ── Silent refresh on app load ─────────────────────────────────────────────
  // If the user refreshes the page, accessToken in memory is gone
  // but the HttpOnly refresh cookie is still there — use it to get a new one
  useEffect(() => {
    const silentRefresh = async () => {
      try {
        const { data } = await api.post("/auth/public/refresh", {});
        setAccessToken(data.jwtToken);
        await fetchUser();
      } catch (error) {
        // No valid refresh cookie — user needs to log in
        // This is expected for first-time visitors or expired sessions
        console.log("Silent refresh failed - user needs to log in");
        setAccessToken(null);
      } finally {
        setRefreshAttempted(true); // mark attempt done regardless of outcome
        setIsLoading(false);
      }
    };

    if (!refreshAttempted) {
      silentRefresh();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []); // Only run once on mount

  // ── Login — called from your login page after successful signin ────────────
  const login = useCallback(async (username, password) => {
    const { data } = await api.post("/auth/public/signin", { username, password });

    // Access token goes into module memory via setAccessToken
    setAccessToken(data.jwtToken);

    // Fetch full user details
    await fetchUser();
  }, [fetchUser]);

  // While silent refresh is running, render nothing to avoid login page flash
  if (isLoading) {
    return null; // or return a <Spinner /> if you have one
  }

  return (
    <ContextApi.Provider
      value={{
        currentUser,
        setCurrentUser,
        isAdmin,
        setIsAdmin,
        openSidebar,
        setOpenSidebar,
        login,
        logout,
        isAuthenticated,
        isLoading, // Export isLoading for ProtectedRoute
      }}
    >
      {children}
    </ContextApi.Provider>
  );
};

export const useMyContext = () => {
  return useContext(ContextApi);
};