export function Badge({ children, variant = "default", className }) {
  // variant maps to Figma .difficulty levels; others get a neutral style
  const diff = variant === "easy" ? "easy" : variant === "medium" ? "medium" : variant === "hard" ? "hard"
    : variant === "accepted" ? "easy" : variant === "rejected" ? "hard" : variant === "running" ? "medium" : "";
  if (diff) {
    return <span className={`difficulty ${diff}${className ? " " + className : ""}`}>{children}</span>;
  }
  return (
    <span
      className={
        "inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium " +
        (className || "")
      }
      style={{ background: "var(--muted)", color: "var(--sub)" }}
    >
      {children}
    </span>
  );
}
