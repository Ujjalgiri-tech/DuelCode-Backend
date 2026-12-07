import { api, setToken, setUser, clearAuth, getToken } from "./api";

export const authService = {
  register(payload) {
    return api.post("/api/auth/register", payload).then((res) => {
      const data = res.data || res;
      if (data.token) {
        setToken(data.token);
        if (data.user) setUser(data.user);
      }
      return data;
    });
  },

  login(payload) {
    return api.post("/api/auth/login", payload).then((res) => {
      const data = res.data || res;
      if (data.token) {
        setToken(data.token);
        if (data.user) setUser(data.user);
      }
      return data;
    });
  },

  logout() {
    return api
      .post("/api/auth/logout")
      .finally(() => {
        clearAuth();
      })
      .catch(() => {
        clearAuth();
      });
  },

  me() {
    return api.get("/api/auth/me").then((res) => {
      const data = res.data || res;
      if (data) setUser(data);
      return data;
    });
  },

  updateProfile(payload) {
    return api.put("/api/users/me", payload).then((res) => {
      const data = res.data || res;
      if (data) setUser(data);
      return data;
    });
  },

  isAuthenticated() {
    return !!getToken();
  },
};

export default authService;
