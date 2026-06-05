import axios from "axios";

// Token lives here in module memory — not localStorage, not accessible by XSS
let accessToken = null;

export const setAccessToken = (token) => {
  accessToken = token;
  console.log("🔑 setAccessToken called, token length:", token ? token.length : 0);
};

export const getAccessToken = () => {
  console.log("🔍 getAccessToken called, has token:", !!accessToken);
  return accessToken;
};

const api = axios.create({
  baseURL: "/api",
  headers: {
    "Content-Type": "application/json",
    Accept: "application/json",
  },
  withCredentials: true, // sends HttpOnly refresh cookie automatically
});

// ── Request interceptor ───────────────────────────────────────────────────────
api.interceptors.request.use(
  async (config) => {
    // Attach access token from memory
    if (accessToken) {
      config.headers.Authorization = `Bearer ${accessToken}`;
      console.log("✅ Access token attached to request:", config.url);
    } else {
      console.warn("⚠️ No access token available for request:", config.url);
    }

    // Attach CSRF token
    let csrfToken = sessionStorage.getItem("CSRF_TOKEN");
    if (!csrfToken) {
      try {
        const response = await axios.get("/api/csrf-token", {
          withCredentials: true,
        });
        csrfToken = response.data.token;
        sessionStorage.setItem("CSRF_TOKEN", csrfToken);
      } catch (error) {
        console.error("Failed to fetch CSRF token", error);
      }
    }
    if (csrfToken) {
      config.headers["X-XSRF-TOKEN"] = csrfToken;
    }

    return config;
  },
  (error) => Promise.reject(error)
);

// ── Response interceptor ──────────────────────────────────────────────────────
api.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;

    // 401 — access token expired, try silent refresh
    if (error.response?.status === 401 && !originalRequest._retry) {
      // Don't try to refresh if the failing request IS the refresh endpoint itself
      if (originalRequest.url?.includes("/auth/public/refresh")) {
        console.log("Refresh endpoint failed - user needs to log in");
        return Promise.reject(error);
      }

      originalRequest._retry = true;

      try {
        // Refresh cookie is sent automatically by browser (HttpOnly)
        const response = await axios.post(
          "/api/auth/public/refresh",
          {},
          { withCredentials: true }
        );

        const newAccessToken = response.data.jwtToken;
        setAccessToken(newAccessToken);

        // Retry original request with new token
        originalRequest.headers.Authorization = `Bearer ${newAccessToken}`;
        return api(originalRequest);
      } catch (refreshError) {
        // Refresh token expired or invalid — force logout
        console.log("Refresh token expired - redirecting to login");
        setAccessToken(null);
        sessionStorage.removeItem("CSRF_TOKEN");
        window.location.href = "/login";
        return Promise.reject(refreshError);
      }
    }

    // 403 — CSRF token stale, fetch fresh and retry once
    if (error.response?.status === 403 && !originalRequest._retry) {
      originalRequest._retry = true;
      try {
        const response = await axios.get("/api/csrf-token", {
          withCredentials: true,
        });
        const newCsrfToken = response.data.token;
        sessionStorage.setItem("CSRF_TOKEN", newCsrfToken);
        originalRequest.headers["X-XSRF-TOKEN"] = newCsrfToken;
        return api(originalRequest);
      } catch (csrfError) {
        console.error("Failed to refresh CSRF token", csrfError);
        return Promise.reject(error);
      }
    }

    return Promise.reject(error);
  }
);

export default api;