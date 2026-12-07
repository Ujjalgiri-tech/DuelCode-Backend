import { api } from "./api";

/**
 * Code execution API. All execution happens on the backend via Judge0;
 * no Judge0 credentials are ever sent to or stored in the frontend.
 */
export const codeService = {
  /** GET /api/languages -> supported languages with real Judge0 ids */
  languages() {
    return api.get("/api/languages");
  },
  /** POST /api/code/run -> execute against custom input only */
  run({ sourceCode, languageId, input }) {
    return api.post("/api/code/run", { sourceCode, languageId, input: input ?? "" });
  },
  /** POST /api/code/submit -> judge against visible+hidden tests; returns final verdict */
  submit({ questionId, sourceCode, languageId }) {
    return api.post("/api/code/submit", { questionId, sourceCode, languageId });
  },
};

export default codeService;
