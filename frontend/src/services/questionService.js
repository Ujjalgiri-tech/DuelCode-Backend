import { api } from "./api";

export const questionService = {
  list(params) {
    return api.get("/api/problems", params);
  },
  get(id) {
    return api.get(`/api/problems/${id}`);
  },
  create(payload) {
    return api.post("/api/problems", payload);
  },
  update(id, payload) {
    return api.put(`/api/problems/${id}`, payload);
  },
  remove(id) {
    return api.del(`/api/problems/${id}`);
  },
};

export default questionService;
