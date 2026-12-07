/** @type {import('tailwindcss').Config} */
export default {
  content: ["./index.html", "./src/**/*.{js,jsx,ts,tsx}"],
  theme: {
    extend: {
      colors: {
        accent: "#4f46e5",
        "accent-hover": "#4338ca",
        "accent-bg": "rgba(79, 70, 229, 0.12)",
        "accent-border": "rgba(79, 70, 229, 0.4)",
        cyan: "#22d3ee",
        navy: "#0b1220",
        bg: "#f5f7fb",
        surface: "#ffffff",
        muted: "#eef2f8",
        text: "#101828",
        "text-h": "#101828",
        sub: "#5f6b7e",
        border: "#dfe4ec",
        "code-bg": "#0c1422",
      },
      borderRadius: { sm: "8px", md: "8px", lg: "12px", xl: "18px", full: "9999px" },
      boxShadow: {
        card: "0 4px 14px rgba(15, 23, 42, 0.06)",
        "card-lg": "0 12px 30px rgba(15, 23, 42, 0.08)",
      },
    },
  },
  plugins: [],
};
