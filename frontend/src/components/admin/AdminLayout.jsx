import { Link } from "react-router-dom";
import { useAuth } from "../../context/AuthContext";
import { useTheme } from "../../context/ThemeContext";
import { Button } from "../../components/common/Button";
import { Moon, Sun, LogOut, Shield } from "lucide-react";

const NAV = [
  { key: "dashboard", label: "Dashboard", href: "/admin" },
  { key: "questions", label: "Total Questions", href: "/admin/questions" },
  { key: "advertisement", label: "Advertisement", href: "/admin/advertisement" },
  { key: "revenue", label: "Revenue", href: "/admin/revenue" },
  { key: "users", label: "Users", href: "/admin/users" },
  { key: "challenges", label: "Challenges", href: "/admin/challenges" },
  { key: "settings", label: "Settings", href: "/admin/settings" },
];

export function AdminLayout({ children, activeKey }) {
  const { logout } = useAuth();
  const { toggleTheme, theme } = useTheme();

  return (
    <div className="min-h-screen bg-bg flex">
      <aside className="fixed left-0 top-0 h-screen border-r border-border bg-bg w-64 z-20 flex flex-col">
        <div className="flex h-16 items-center gap-2 px-6 border-b border-border">
          <div className="w-7 h-7 rounded-md bg-accent flex items-center justify-center text-white font-bold">DC</div>
          <div className="flex flex-col">
            <span className="font-bold text-text-h tracking-tighter">Duel<span className="text-accent">Code</span></span>
            <span className="text-[10px] uppercase tracking-wider text-text/60">Admin</span>
          </div>
        </div>
        <nav className="flex-1 px-4 py-4 space-y-1 overflow-y-auto">
          {NAV.map((n) => (
            <Link
              key={n.key}
              to={n.href}
              className={`flex items-center gap-3 px-4 py-2.5 rounded-lg text-sm font-medium transition-colors ${
                activeKey === n.key ? "bg-accent-bg text-accent" : "text-text hover:bg-[#f3f3ef] hover:text-accent"
              }`}
            >
              <Shield size={16} /> {n.label}
            </Link>
          ))}
        </nav>
        <div className="p-4 border-t border-border flex flex-col gap-2">
          <Button variant="ghost" size="sm" onClick={() => toggleTheme()} className="justify-start gap-2">
            {theme === "dark" ? <Sun size={16} /> : <Moon size={16} />} Toggle theme
          </Button>
          <Button variant="outline" size="sm" onClick={logout} className="w-full gap-2">
            <LogOut size={16} /> Logout
          </Button>
        </div>
      </aside>
      <div className="ml-64 flex-1">
        <header className="sticky top-0 z-10 flex h-16 items-center justify-between border-b border-border bg-bg/95 backdrop-blur px-6">
          <h2 className="text-base font-semibold text-text-h">Admin panel</h2>
        </header>
        <main className="mx-auto max-w-7xl px-6 py-6">{children}</main>
      </div>
    </div>
  );
}
