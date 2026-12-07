import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, Routes, Route } from 'react-router-dom';

// --- mocks ---
vi.mock('@monaco-editor/react', () => ({ default: ({ value, onChange }) => (
  <textarea data-testid="editor" value={value} onChange={(e) => onChange?.(e.target.value)} />
) }));
vi.mock('../context/ThemeContext', () => ({ useTheme: () => ({ theme: 'light' }) }));

const mockProblem = {
  id: 7, title: 'Test Question', difficulty: 'EASY', description: 'desc',
  inputFormat: 'a b', outputFormat: 'sum', constraints: '1<=n',
  supportedLanguages: ['PYTHON', 'JAVA', 'C', 'CPP', 'JAVASCRIPT'],
  starterCode: { PYTHON: '# py starter', JAVA: 'public class Main{}', C: 'int main(){}', CPP: 'int main(){}', JAVASCRIPT: 'main()' },
  examples: '',
};
const mockLanguages = [
  { id: 71, name: 'Python (3.8.1)', canonicalKey: 'PYTHON' },
  { id: 62, name: 'Java (OpenJDK 13.0.1)', canonicalKey: 'JAVA' },
];

vi.mock('../services/questionService', () => ({ questionService: { get: vi.fn(async () => ({ data: mockProblem })) } }));
vi.mock('../services/codeService', () => ({
  codeService: {
    languages: vi.fn(async () => ({ data: mockLanguages })),
    run: vi.fn(),
    submit: vi.fn(),
  },
}));
vi.mock('../services/api', () => ({ authHeaders: () => ({}), API_BASE: 'http://localhost:8080' }));

import { questionService } from '../services/questionService';
import { codeService } from '../services/codeService';
import QuestionDetailPage from '../pages/Questions/QuestionDetail';

function renderPage() {
  return render(
    <MemoryRouter initialEntries={['/questions/7']}>
      <Routes><Route path="/questions/:id" element={<QuestionDetailPage />} /></Routes>
    </MemoryRouter>
  );
}

beforeEach(() => { vi.clearAllMocks(); global.fetch = vi.fn(async () => ({ ok: true, json: async () => ({ data: [] }) })); });

describe('QuestionDetail', () => {
  it('loads languages from backend (no hardcoded list)', async () => {
    renderPage();
    await screen.findByText('Test Question');
    await waitFor(() => expect(codeService.languages).toHaveBeenCalled());
    // python option appears
    await waitFor(() => expect(screen.getByText('Python (3.8.1)')).toBeInTheDocument());
  });

  it('Run Code returns ACTUAL output (not hardcoded)', async () => {
    codeService.run.mockResolvedValue({ data: { stdout: '5', stderr: '', compileOutput: '', status: 'Accepted', time: 0.01, memory: 1024 } });
    renderPage();
    await screen.findByText('Test Question');
    fireEvent.click(screen.getByRole('button', { name: /Run Code/i }));
    await waitFor(() => expect(codeService.run).toHaveBeenCalled());
    expect(await screen.findByText('5')).toBeInTheDocument();
    expect(screen.queryByText(/hardcoded success/i)).not.toBeInTheDocument();
  });

  it('Submit Solution displays actual test results', async () => {
    codeService.submit.mockResolvedValue({ data: { verdict: 'WRONG_ANSWER', passedTestCases: 2, totalTestCases: 5, executionTime: 0.02, memoryUsed: 2048 } });
    renderPage();
    await screen.findByText('Test Question');
    fireEvent.click(screen.getByRole('button', { name: /Submit Solution/i }));
    await waitFor(() => expect(codeService.submit).toHaveBeenCalled());
    expect(await screen.findByText('WRONG_ANSWER')).toBeInTheDocument();
    expect(await screen.findByText('2/5')).toBeInTheDocument();
  });

  it('Compilation errors are displayed', async () => {
    codeService.submit.mockResolvedValue({ data: { verdict: 'COMPILATION_ERROR', passedTestCases: 0, totalTestCases: 5, compilationOutput: 'error: expected ;' } });
    renderPage();
    await screen.findByText('Test Question');
    fireEvent.click(screen.getByRole('button', { name: /Submit Solution/i }));
    expect(await screen.findByText('COMPILATION_ERROR')).toBeInTheDocument();
    expect(await screen.findByText('error: expected ;')).toBeInTheDocument();
  });

  it('Loading and failure states work', async () => {
    codeService.run.mockRejectedValue(new Error('Judge0 unavailable'));
    renderPage();
    await screen.findByText('Test Question');
    const btn = screen.getByRole('button', { name: /Run Code/i });
    fireEvent.click(btn);
    // failure message shown
    expect(await screen.findByText('Judge0 unavailable')).toBeInTheDocument();
    // button not stuck loading
    await waitFor(() => expect(screen.getByRole('button', { name: /Run Code/i })).not.toBeDisabled());
  });

  it('Reset Code restores starter code', async () => {
    renderPage();
    await screen.findByText('Test Question');
    const editor = await screen.findByTestId('editor');
    fireEvent.change(editor, { target: { value: 'garbage' } });
    expect(editor.value).toBe('garbage');
    fireEvent.click(screen.getByRole('button', { name: /Reset Code/i }));
    await waitFor(() => expect((screen.getByTestId('editor')).value).toBe('# py starter'));
  });
});
