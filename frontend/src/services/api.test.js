let axios;

// ─── Mock axios before importing the module under test ──────────────────────
// We extract interceptor handlers registered by api.js so we can invoke them directly.
let requestFulfilled, requestRejected;
let responseFulfilled, responseRejected;

jest.mock("axios", () => {
  const mockApiInstance = Object.assign(jest.fn(), {
    interceptors: {
      request: { use: jest.fn() },
      response: { use: jest.fn() },
    },
  });

  return {
    __esModule: true,
    default: {
      create: jest.fn(() => mockApiInstance),
      get: jest.fn(),
      post: jest.fn(),
    },
  };
});

// (axios.create, interceptors.use) against our mocks.
let setAccessToken, getAccessToken, api, mockApiInstance;

// ─── Helpers ────────────────────────────────────────────────────────────────
const makeConfig = (overrides = {}) => ({
  headers: {},
  url: "/some-endpoint",
  ...overrides,
});

const make401Error = (config = {}) => ({
  config: { headers: {}, _retry: false, ...config },
  response: { status: 401 },
});

const make403Error = (config = {}) => ({
  config: { headers: {}, _retry: false, ...config },
  response: { status: 403 },
});

// ─── Suite ──────────────────────────────────────────────────────────────────

describe("api service", () => {
  const originalLocation = window.location;

  beforeEach(() => {
    jest.resetModules();
    jest.clearAllMocks();
    sessionStorage.clear();

    axios = require("axios").default;

    // Dynamic import so mocks are fresh for each test
    const mod = require("./api");
    setAccessToken = mod.setAccessToken;
    getAccessToken = mod.getAccessToken;
    api = mod.default;
    mockApiInstance = api;

    if (api.interceptors.request.use.mock.calls.length > 0) {
      requestFulfilled = api.interceptors.request.use.mock.calls[0][0];
      requestRejected = api.interceptors.request.use.mock.calls[0][1];
      responseFulfilled = api.interceptors.response.use.mock.calls[0][0];
      responseRejected = api.interceptors.response.use.mock.calls[0][1];
    }

    // Reset the in-memory token via the exported setter
    setAccessToken(null);

    // Make window.location.href writable for redirect tests
    delete window.location;
    window.location = { href: "" };
  });

  afterAll(() => {
    window.location = originalLocation;
  });

  // ── 1. setAccessToken / getAccessToken ────────────────────────────────────

  describe("setAccessToken / getAccessToken", () => {
    it("returns null by default (after reset)", () => {
      setAccessToken(null);
      expect(getAccessToken()).toBeNull();
    });

    it("stores and retrieves a token", () => {
      setAccessToken("my-jwt-token");
      expect(getAccessToken()).toBe("my-jwt-token");
    });

    it("overwrites a previously set token", () => {
      setAccessToken("first");
      setAccessToken("second");
      expect(getAccessToken()).toBe("second");
    });

    it("clears the token when set to null", () => {
      setAccessToken("some-token");
      setAccessToken(null);
      expect(getAccessToken()).toBeNull();
    });

    it("logs token length when setting a token", () => {
      const spy = jest.spyOn(console, "log").mockImplementation();
      setAccessToken("12345");
      expect(spy).toHaveBeenCalledWith(
        expect.stringContaining("setAccessToken"),
        5
      );
      spy.mockRestore();
    });

    it("logs token length 0 when setting null", () => {
      const spy = jest.spyOn(console, "log").mockImplementation();
      setAccessToken(null);
      expect(spy).toHaveBeenCalledWith(
        expect.stringContaining("setAccessToken"),
        0
      );
      spy.mockRestore();
    });
  });

  // ── 2. axios.create configuration ─────────────────────────────────────────

  describe("axios.create configuration", () => {
    it("calls axios.create exactly once", () => {
      expect(axios.create).toHaveBeenCalledTimes(1);
    });

    it('sets baseURL to "/api"', () => {
      expect(axios.create.mock.calls[0][0].baseURL).toBe("/api");
    });

    it("sets Content-Type header to application/json", () => {
      expect(axios.create.mock.calls[0][0].headers["Content-Type"]).toBe("application/json");
    });

    it("sets Accept header to application/json", () => {
      expect(axios.create.mock.calls[0][0].headers.Accept).toBe("application/json");
    });

    it("enables withCredentials", () => {
      expect(axios.create.mock.calls[0][0].withCredentials).toBe(true);
    });

    it("registers a request interceptor", () => {
      expect(mockApiInstance.interceptors.request.use).toHaveBeenCalledTimes(1);
      expect(typeof requestFulfilled).toBe("function");
      expect(typeof requestRejected).toBe("function");
    });

    it("registers a response interceptor", () => {
      expect(mockApiInstance.interceptors.response.use).toHaveBeenCalledTimes(1);
      expect(typeof responseFulfilled).toBe("function");
      expect(typeof responseRejected).toBe("function");
    });
  });

  // ── 3. Request interceptor ────────────────────────────────────────────────

  describe("Request interceptor", () => {
    describe("Authorization header", () => {
      it("attaches Authorization header when access token is set", async () => {
        setAccessToken("test-access-token");
        sessionStorage.setItem("CSRF_TOKEN", "existing-csrf");

        const config = makeConfig();
        const result = await requestFulfilled(config);

        expect(result.headers.Authorization).toBe("Bearer test-access-token");
      });

      it("does NOT attach Authorization header when no token is set", async () => {
        setAccessToken(null);
        sessionStorage.setItem("CSRF_TOKEN", "existing-csrf");

        const config = makeConfig();
        const result = await requestFulfilled(config);

        expect(result.headers.Authorization).toBeUndefined();
      });
    });

    describe("CSRF token handling", () => {
      it("fetches CSRF token from /api/csrf-token when not in sessionStorage", async () => {
        // sessionStorage is empty (cleared in beforeEach)
        axios.get.mockResolvedValueOnce({ data: { token: "fetched-csrf" } });

        const config = makeConfig();
        const result = await requestFulfilled(config);

        expect(axios.get).toHaveBeenCalledWith("/api/csrf-token", {
          withCredentials: true,
        });
        expect(result.headers["X-XSRF-TOKEN"]).toBe("fetched-csrf");
      });

      it("stores fetched CSRF token in sessionStorage", async () => {
        axios.get.mockResolvedValueOnce({ data: { token: "new-csrf-token" } });

        await requestFulfilled(makeConfig());

        expect(sessionStorage.getItem("CSRF_TOKEN")).toBe("new-csrf-token");
      });

      it("uses existing CSRF token from sessionStorage without re-fetching", async () => {
        sessionStorage.setItem("CSRF_TOKEN", "cached-csrf");

        const config = makeConfig();
        const result = await requestFulfilled(config);

        expect(axios.get).not.toHaveBeenCalled();
        expect(result.headers["X-XSRF-TOKEN"]).toBe("cached-csrf");
      });

      it("attaches X-XSRF-TOKEN header when CSRF token is available", async () => {
        sessionStorage.setItem("CSRF_TOKEN", "my-csrf");

        const config = makeConfig();
        const result = await requestFulfilled(config);

        expect(result.headers["X-XSRF-TOKEN"]).toBe("my-csrf");
      });

      it("handles CSRF fetch failure gracefully (no X-XSRF-TOKEN set)", async () => {
        axios.get.mockRejectedValueOnce(new Error("Network error"));
        const consoleSpy = jest.spyOn(console, "error").mockImplementation();

        const config = makeConfig();
        const result = await requestFulfilled(config);

        expect(result.headers["X-XSRF-TOKEN"]).toBeUndefined();
        expect(consoleSpy).toHaveBeenCalledWith(
          "Failed to fetch CSRF token",
          expect.any(Error)
        );
        consoleSpy.mockRestore();
      });

      it("still returns config even when CSRF fetch fails", async () => {
        axios.get.mockRejectedValueOnce(new Error("fail"));
        jest.spyOn(console, "error").mockImplementation();

        const config = makeConfig({ url: "/test" });
        const result = await requestFulfilled(config);

        expect(result).toBe(config);
        expect(result.url).toBe("/test");
        console.error.mockRestore();
      });
    });

    describe("error handler", () => {
      it("rejects with the error on request interceptor error", async () => {
        const err = new Error("request setup failed");
        await expect(requestRejected(err)).rejects.toThrow(
          "request setup failed"
        );
      });
    });
  });

  // ── 4. Response interceptor ───────────────────────────────────────────────

  describe("Response interceptor", () => {
    describe("success handler", () => {
      it("passes through successful responses unchanged", () => {
        const response = { data: { ok: true }, status: 200 };
        expect(responseFulfilled(response)).toBe(response);
      });

      it("passes through any response object shape", () => {
        const response = { data: [1, 2, 3], status: 201, headers: {} };
        expect(responseFulfilled(response)).toBe(response);
      });
    });

    describe("401 handling (silent refresh)", () => {
      it("attempts silent refresh via /api/auth/public/refresh on 401", async () => {
        const newToken = "refreshed-token";
        axios.post.mockResolvedValueOnce({
          data: { jwtToken: newToken },
        });
        mockApiInstance.mockResolvedValueOnce({ data: "retried" });

        const error = make401Error({ url: "/some-endpoint" });
        await responseRejected(error);

        expect(axios.post).toHaveBeenCalledWith(
          "/api/auth/public/refresh",
          {},
          { withCredentials: true }
        );
      });

      it("retries original request with new access token after successful refresh", async () => {
        const newToken = "new-access-token";
        axios.post.mockResolvedValueOnce({
          data: { jwtToken: newToken },
        });
        mockApiInstance.mockResolvedValueOnce({ data: "success" });

        const error = make401Error({ url: "/protected" });
        const result = await responseRejected(error);

        // Verify token was set
        expect(getAccessToken()).toBe(newToken);
        // Verify the original request was retried with new token
        expect(error.config.headers.Authorization).toBe(
          `Bearer ${newToken}`
        );
        expect(mockApiInstance).toHaveBeenCalledWith(error.config);
        expect(result).toEqual({ data: "success" });
      });

      it("sets _retry to true before attempting refresh", async () => {
        axios.post.mockResolvedValueOnce({
          data: { jwtToken: "token" },
        });
        mockApiInstance.mockResolvedValueOnce({ data: "ok" });

        const error = make401Error({ url: "/endpoint" });
        await responseRejected(error);

        expect(error.config._retry).toBe(true);
      });

      it("does NOT retry if original request is the refresh endpoint itself", async () => {
        const error = make401Error({
          url: "/api/auth/public/refresh",
        });

        await expect(responseRejected(error)).rejects.toBe(error);
        expect(axios.post).not.toHaveBeenCalled();
      });

      it("does NOT retry if _retry is already true", async () => {
        const error = {
          config: { headers: {}, _retry: true, url: "/data" },
          response: { status: 401 },
        };

        await expect(responseRejected(error)).rejects.toBe(error);
        expect(axios.post).not.toHaveBeenCalled();
      });

      it("clears access token on refresh failure", async () => {
        setAccessToken("old-token");
        axios.post.mockRejectedValueOnce(new Error("refresh failed"));
        jest.spyOn(console, "log").mockImplementation();

        const error = make401Error({ url: "/data" });

        await expect(responseRejected(error)).rejects.toThrow(
          "refresh failed"
        );
        expect(getAccessToken()).toBeNull();
        console.log.mockRestore();
      });

      it("removes CSRF token from sessionStorage on refresh failure", async () => {
        sessionStorage.setItem("CSRF_TOKEN", "stale-csrf");
        axios.post.mockRejectedValueOnce(new Error("refresh failed"));
        jest.spyOn(console, "log").mockImplementation();

        const error = make401Error({ url: "/data" });
        await expect(responseRejected(error)).rejects.toThrow(
          "refresh failed"
        );

        expect(sessionStorage.getItem("CSRF_TOKEN")).toBeNull();
        console.log.mockRestore();
      });

      it("redirects to /login on refresh failure", async () => {
        axios.post.mockRejectedValueOnce(new Error("refresh failed"));
        jest.spyOn(console, "log").mockImplementation();

        const error = make401Error({ url: "/data" });
        await expect(responseRejected(error)).rejects.toThrow(
          "refresh failed"
        );

        expect(window.location.href).toBe("/login");
        console.log.mockRestore();
      });

      it("rejects with the refresh error (not original) on refresh failure", async () => {
        const refreshErr = new Error("refresh kaboom");
        axios.post.mockRejectedValueOnce(refreshErr);
        jest.spyOn(console, "log").mockImplementation();

        const error = make401Error({ url: "/data" });
        await expect(responseRejected(error)).rejects.toBe(refreshErr);
        console.log.mockRestore();
      });
    });

    describe("403 handling (CSRF refresh)", () => {
      it("fetches fresh CSRF token and retries on 403", async () => {
        axios.get.mockResolvedValueOnce({
          data: { token: "fresh-csrf" },
        });
        mockApiInstance.mockResolvedValueOnce({ data: "retried-403" });

        const error = make403Error({ url: "/update" });
        const result = await responseRejected(error);

        expect(axios.get).toHaveBeenCalledWith("/api/csrf-token", {
          withCredentials: true,
        });
        expect(error.config.headers["X-XSRF-TOKEN"]).toBe("fresh-csrf");
        expect(sessionStorage.getItem("CSRF_TOKEN")).toBe("fresh-csrf");
        expect(mockApiInstance).toHaveBeenCalledWith(error.config);
        expect(result).toEqual({ data: "retried-403" });
      });

      it("sets _retry to true before attempting CSRF refresh", async () => {
        axios.get.mockResolvedValueOnce({
          data: { token: "csrf" },
        });
        mockApiInstance.mockResolvedValueOnce({ data: "ok" });

        const error = make403Error({ url: "/endpoint" });
        await responseRejected(error);

        expect(error.config._retry).toBe(true);
      });

      it("does NOT retry if _retry is already true on 403", async () => {
        const error = {
          config: { headers: {}, _retry: true, url: "/data" },
          response: { status: 403 },
        };

        await expect(responseRejected(error)).rejects.toBe(error);
        expect(axios.get).not.toHaveBeenCalled();
      });

      it("rejects with original error when CSRF refresh fails", async () => {
        axios.get.mockRejectedValueOnce(new Error("csrf fetch failed"));
        jest.spyOn(console, "error").mockImplementation();

        const originalError = make403Error({ url: "/data" });
        await expect(responseRejected(originalError)).rejects.toBe(
          originalError
        );
        console.error.mockRestore();
      });

      it("does NOT redirect on 403 CSRF refresh failure", async () => {
        axios.get.mockRejectedValueOnce(new Error("csrf fetch failed"));
        jest.spyOn(console, "error").mockImplementation();

        const error = make403Error({ url: "/data" });
        try {
          await responseRejected(error);
        } catch {
          // expected
        }

        expect(window.location.href).not.toBe("/login");
        console.error.mockRestore();
      });
    });

    describe("other error statuses", () => {
      it("rejects without retry on 500 error", async () => {
        const error = {
          config: { headers: {}, url: "/data" },
          response: { status: 500 },
        };

        await expect(responseRejected(error)).rejects.toBe(error);
        expect(axios.post).not.toHaveBeenCalled();
        expect(axios.get).not.toHaveBeenCalled();
      });

      it("rejects without retry on 404 error", async () => {
        const error = {
          config: { headers: {}, url: "/missing" },
          response: { status: 404 },
        };

        await expect(responseRejected(error)).rejects.toBe(error);
      });

      it("rejects without retry on 422 error", async () => {
        const error = {
          config: { headers: {}, url: "/validate" },
          response: { status: 422 },
        };

        await expect(responseRejected(error)).rejects.toBe(error);
      });

      it("rejects when error has no response (network error)", async () => {
        const error = {
          config: { headers: {}, url: "/data" },
          response: undefined,
        };

        await expect(responseRejected(error)).rejects.toBe(error);
      });
    });
  });
});
