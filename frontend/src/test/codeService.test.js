import { describe, it, expect, vi, beforeEach } from 'vitest';
import { codeService } from '../services/codeService';
import { api } from '../services/api';

vi.mock('../services/api', () => ({
  api: { get: vi.fn(), post: vi.fn() },
}));

describe('codeService', () => {
  beforeEach(() => vi.clearAllMocks());

  it('languages() calls GET /api/languages', async () => {
    api.get.mockResolvedValue({ data: [{ id: 1, name: 'C', canonicalKey: 'C' }] });
    await codeService.languages();
    expect(api.get).toHaveBeenCalledWith('/api/languages');
  });

  it('run() posts sourceCode, languageId, input to /api/code/run (no credentials)', async () => {
    api.post.mockResolvedValue({ data: { stdout: '5' } });
    await codeService.run({ sourceCode: 'print(5)', languageId: 71, input: '1 2' });
    expect(api.post).toHaveBeenCalledWith('/api/code/run', { sourceCode: 'print(5)', languageId: 71, input: '1 2' });
    const body = api.post.mock.calls[0][1];
    expect(JSON.stringify(body)).not.toMatch(/api.?key|RapidAPI/i);
  });

  it('submit() posts questionId, sourceCode, languageId to /api/code/submit', async () => {
    api.post.mockResolvedValue({ data: { verdict: 'ACCEPTED' } });
    await codeService.submit({ questionId: 3, sourceCode: 'x', languageId: 62 });
    expect(api.post).toHaveBeenCalledWith('/api/code/submit', { questionId: 3, sourceCode: 'x', languageId: 62 });
  });
});
