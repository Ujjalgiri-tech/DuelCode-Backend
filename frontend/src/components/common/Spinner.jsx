import { cn } from "../../utils/helpers";

export function Spinner({ size = "sm", className }) {
  const sizes = { sm: "w-4 h-4", md: "w-6 h-6", lg: "w-8 h-8" };
  return (
    <svg
      className={cn("animate-spin rounded-full border-2 border-current border-r-transparent", sizes[size], className)}
      viewBox="0 0 24 24"
      fill="none"
      aria-hidden={true}
    >
      <circle cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4" />
    </svg>
  );
}

export function Loading({ message = "Loading...", className }) {
  return (
    <div className={cn("flex flex-col items-center justify-center gap-3 py-10", className)}>
      <Spinner size="md" />
      <p className="text-sm text-text">{message}</p>
    </div>
  );
}
