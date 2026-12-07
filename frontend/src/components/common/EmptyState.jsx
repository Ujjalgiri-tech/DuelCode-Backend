import { cn } from "../../utils/helpers";

export function EmptyState({ title, description, icon, action, className }) {
  return (
    <div className={cn("flex flex-col items-center justify-center gap-3 py-12 text-center", className)}>
      {icon && <div className="text-2xl opacity-50">{icon}</div>}
      <h3 className="text-base font-semibold text-text-h">{title}</h3>
      {description && <p className="text-sm text-text max-w-xs">{description}</p>}
      {action && <div className="mt-2">{action}</div>}
    </div>
  );
}

export function Alert({ type = "info", children, className }) {
  const styles = {
    success: "bg-[#ecfdf5] border-[#a7f3d0] text-[#065f46]",
    error: "bg-[#fef2f2] border-[#fecaca] text-[#991b1b]",
    warn: "bg-[#fffbeb] border-[#fcd34d] text-[#713f12]",
    info: "bg-[#eff6ff] border-[#bfdbfe] text-[#1e3a8a]",
  };
  return (
    <div className={cn("rounded-lg border px-4 py-3 text-sm", styles[type], className)}>{children}</div>
  );
}
