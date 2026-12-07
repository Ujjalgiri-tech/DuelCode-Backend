import { api } from "./api";

export const adminService = {
  // Dashboard / analytics
  stats() {
    return api.get("/api/admin/stats");
  },
  recentActivity() {
    return api.get("/api/admin/recent-activity");
  },
  // Users
  listUsers(params) {
    return api.get("/api/users", params);
  },
  getUser(id) {
    return api.get(`/api/users/${id}`);
  },
  deactivateUser(id) {
    return api.del(`/api/users/${id}`);
  },
  // Questions
  listQuestions(params) {
    return api.get("/api/problems", params);
  },
  createQuestion(payload) {
    return api.post("/api/problems", payload);
  },
  updateQuestion(id, payload) {
    return api.put(`/api/problems/${id}`, payload);
  },
  deleteQuestion(id) {
    return api.del(`/api/problems/${id}`);
  },
  // Modules
  listModules(params) {
    return api.get("/api/admin/modules", params);
  },
  createModule(payload) {
    return api.post("/api/admin/modules", payload);
  },
  updateModule(id, payload) {
    return api.put(`/api/admin/modules/${id}`, payload);
  },
  deleteModule(id) {
    return api.del(`/api/admin/modules/${id}`);
  },
  // Test cases
  listTestCases(problemId) {
    return api.get(`/api/testcases/problem/${problemId}/all`);
  },
  createTestCase(payload) {
    return api.post("/api/testcases", payload);
  },
  updateTestCase(id, payload) {
    return api.put(`/api/testcases/${id}`, payload);
  },
  deleteTestCase(id) {
    return api.del(`/api/testcases/${id}`);
  },
  // Contests / challenges
  listContests(params) {
    return api.get("/api/contests", params);
  },
  createContest(payload) {
    return api.post("/api/contests", payload);
  },
  updateContest(id, payload) {
    return api.put(`/api/contests/${id}`, payload);
  },
  deleteContest(id) {
    return api.del(`/api/contests/${id}`);
  },
  // Recommendations
  recommendations() {
    return api.get("/api/recommendations/next");
  },
};

export default adminService;
