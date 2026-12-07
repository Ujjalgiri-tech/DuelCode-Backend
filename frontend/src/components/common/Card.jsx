export function Card({ children, className, onClick }) {
  return (
    <div className={`card${className ? " " + className : ""}`} onClick={onClick}>
      {children}
    </div>
  );
}

export function CardHeader({ children, className }) {
  return <header className={className || ""}>{children}</header>;
}

export function CardTitle({ children, className }) {
  return <h2 className={className || ""}>{children}</h2>;
}

export function CardContent({ children, className }) {
  return <div className={className || ""}>{children}</div>;
}

export function CardFooter({ children, className }) {
  return <footer className={className || ""}>{children}</footer>;
}
