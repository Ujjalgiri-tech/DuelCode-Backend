import { cn } from "../../utils/helpers";

export function Input({ id, label, type = "text", value, onChange, placeholder, required, error, disabled, className, leftIcon, ...props }) {
  return (
    <div className="flex flex-col gap-1.5">
      {label && (
        <label htmlFor={id} className="text-sm font-medium text-text-h">
          {label} {required && <span className="text-accent">*</span>}
        </label>
      )}
      <div className="relative">
        {leftIcon && (
          <div className="absolute left-3 top-1/2 -translate-y-1/2 text-text/50">
            {leftIcon}
          </div>
        )}
        <input
          id={id}
          type={type}
          value={value ?? ""}
          onChange={onChange}
          placeholder={placeholder}
          required={required}
          disabled={disabled}
          className={cn(
            "flex h-10 w-full rounded-md border border-border bg-bg px-3 py-2 text-sm text-text-h placeholder:text-[#94a3b8] focus:dc-focus focus:outline-none transition-colors disabled:bg-[#f3f3ef] disabled:text-[#6b7280] pl-9",
            error && "border-red-500 focus:ring-1 focus:ring-red-500",
            className
          )}
          {...props}
        />
      </div>
      {error && <p className="text-xs text-red-600">{error}</p>}
    </div>
  );
}

export function Textarea({ id, label, value, onChange, placeholder, rows = 6, error, disabled, className, ...props }) {
  return (
    <div className="flex flex-col gap-1.5">
      {label && <label htmlFor={id} className="text-sm font-medium text-text-h">{label}</label>}
      <textarea
        id={id}
        value={value ?? ""}
        onChange={onChange}
        placeholder={placeholder}
        rows={rows}
        disabled={disabled}
        className={cn(
          "flex w-full rounded-md border border-border bg-bg px-3 py-2 text-sm text-text-h placeholder:text-[#94a3b8] focus:dc-focus focus:outline-none transition-colors disabled:bg-[#f3f3ef]",
          error && "border-red-500",
          className
        )}
        {...props}
      />
      {error && <p className="text-xs text-red-600">{error}</p>}
    </div>
  );
}

export function Select({ id, label, value, onChange, options, placeholder, required, error, disabled, className, ...props }) {
  return (
    <div className="flex flex-col gap-1.5">
      {label && <label htmlFor={id} className="text-sm font-medium text-text-h">{label}</label>}
      <select
        id={id}
        value={value ?? ""}
        onChange={onChange}
        required={required}
        disabled={disabled}
        className={cn(
          "flex h-10 w-full rounded-md border border-border bg-bg px-3 py-2 text-sm text-text-h focus:dc-focus focus:outline-none disabled:bg-[#f3f3ef]",
          className
        )}
        {...props}
      >
        {placeholder && <option value="" disabled>{placeholder}</option>}
        {options.map((opt) => (
          <option key={opt.value} value={opt.value}>
            {opt.label}
          </option>
        ))}
      </select>
      {error && <p className="text-xs text-red-600">{error}</p>}
    </div>
  );
}
