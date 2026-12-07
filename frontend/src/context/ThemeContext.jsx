import { createContext, useContext, useEffect, useState, useCallback } from "react";

const ThemeContext = createContext(null);

export function ThemeProvider({ children }) {
  const [theme, setThemeState] = useState(() => {
    if (typeof localStorage !== "undefined") {
      return localStorage.getItem("duelcode-theme") || localStorage.getItem("duelcode_theme") || "dark";
    }
    return "dark";
  });

  useEffect(() => {
    const root = document.documentElement;
    // Figma uses data-theme; also keep .dark for any Tailwind dark: usage
    root.dataset.theme = theme;
    root.style.colorScheme = theme;
    root.classList.toggle("dark", theme === "dark");
    root.classList.toggle("light", theme === "light");
    localStorage.setItem("duelcode-theme", theme);
    localStorage.setItem("duelcode_theme", theme);
  }, [theme]);

  const toggle = useCallback(() => setThemeState((t) => (t === "light" ? "dark" : "light")), []);

  const setTheme = useCallback((t) => setThemeState(t), []);

  return (
    <ThemeContext.Provider value={{ theme, toggleTheme: toggle, setTheme }}>
      {children}
    </ThemeContext.Provider>
  );
}

export function useTheme() {
  const ctx = useContext(ThemeContext);
  if (!ctx) {
    throw new Error("useTheme must be used within a ThemeProvider");
  }
  return ctx;
}
