import { api } from "./api";

export const challengeService = {
  list(params) {
    return api.get("/api/contests", params);
  },
  get(id) {
    return api.get(`/api/contests/${id}`);
  },
  listByStatus(status, params) {
    return api.get("/api/contests", { ...params, status });
  },
  create(payload) {
    return api.post("/api/contests", payload);
  },
  update(id, payload) {
    return api.put(`/api/contests/${id}`, payload);
  },
  updateStatus(id, status) {
    return api.patch(`/api/contests/${id}/status`, null, { params: { status } });
  },
  remove(id) {
    return api.del(`/api/contests/${id}`);
  },
  register(id) {
    return api.post(`/api/contests/${id}/register`);
  },
  unregister(id) {
    return api.post(`/api/contests/${id}/unregister`);
  },
  // Challenge invitations
  listInvitations(params) {
    return api.get("/api/challenges/invitations", params);
  },
  listSentInvitations(params) {
    return api.get("/api/challenges/invitations/sent", params);
  },
  sendInvitation(payload) {
    return api.post("/api/challenges/invitations", payload);
  },
  acceptInvitation(id) {
    return api.post(`/api/challenges/invitations/${id}/accept`);
  },
  rejectInvitation(id) {
    return api.post(`/api/challenges/invitations/${id}/reject`);
  },
};

export default challengeService;
