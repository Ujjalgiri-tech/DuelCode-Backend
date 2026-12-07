import { api } from "./api";

export const submissionService = {
  submit(payload) {
    return api.post("/api/submissions", payload);
  },
  history(params) {
    return api.get("/api/submissions", params);
  },
  get(id) {
    return api.get(`/api/submissions/${id}`);
  },
  getUserSubmissions(userId, params) {
    return api.get(`/api/submissions/user/${userId}`, params);
  },
  getProblemSubmissions(problemId, params) {
    return api.get(`/api/submissions/problem/${problemId}`, params);
  },
};

export default submissionService;
