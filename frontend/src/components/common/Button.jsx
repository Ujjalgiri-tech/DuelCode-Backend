import { Spinner } from "./Spinner";

const variantMap = {
  primary: "primary",
  secondary: "secondary",
  outline: "secondary",
  ghost: "ghost",
  link: "ghost",
  danger: "danger",
};

export function Button({ children, type = "button", variant = "primary", size = "md", disabled, loading, className, onClick, icon, ...props }) {
  const v = variantMap[variant] || "primary";
  const isDisabled = disabled || loading;
  return (
    <button
      type={type}
      disabled={isDisabled}
      onClick={onClick}
      className={`btn ${v}${size === "sm" ? " btn-sm" : ""}${size === "lg" ? " btn-lg" : ""}${className ? " " + className : ""}`}
      {...props}
    >
      {loading ? <Spinner size="sm" /> : null}
      {children}
    </button>
  );
}

export function IconButton({ icon, variant = "ghost", className, ...props }) {
  return (
    <button type="button" className={`icon-btn${className ? " " + className : ""}`} {...props}>
      {icon}
    </button>
  );
}
