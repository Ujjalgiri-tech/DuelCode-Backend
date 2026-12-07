import { api } from "./api";

export const userService = {
  me() {
    return api.get("/api/users/me");
  },
  updateProfile(payload) {
    return api.put("/api/users/me", payload);
  },
  getById(id) {
    return api.get(`/api/users/${id}`);
  },
  list(params) {
    return api.get("/api/users", params);
  },
  emailExists(email) {
    return api.get("/api/users/exists", { email });
  },
  deactivate(id) {
    return api.del(`/api/users/${id}`);
  },
  preferences() {
    return api.get("/api/users/me/preferences");
  },
  updatePreferences(payload) {
    return api.put("/api/users/me/preferences", payload);
  },
  changePassword(payload) {
    return api.put("/api/users/me/password", payload);
  },
};

export default userService;
