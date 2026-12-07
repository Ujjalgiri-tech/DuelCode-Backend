export function Avatar({ src, name, size = "md", className }) {
  const sizes = { sm: "w-8 h-8 text-xs", md: "w-10 h-10 text-sm", lg: "w-12 h-12 text-base" };
  const initials = name
    ? name
        .split(" ")
        .map((n) => n[0])
        .join("")
        .toUpperCase()
        .slice(0, 2)
    : "?";
  return (
    <div className={cn("flex shrink-0 items-center justify-center rounded-full border border-border bg-accent-bg text-accent font-semibold", sizes[size], className)}>
      {src ? <img src={src} alt={name} className="rounded-full w-full h-full object-cover" /> : initials}
    </div>
  );
}
