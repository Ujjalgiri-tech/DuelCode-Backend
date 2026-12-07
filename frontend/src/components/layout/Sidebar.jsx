import { useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { useAuth } from "../../context/AuthContext";
import { Icon } from "../common/Icon";
import { Logo } from "../common/Logo";

const NAV_ITEMS = [
  { key: "dashboard", label: "Dashboard", href: "/dashboard", icon: "dashboard" },
  { key: "questions", label: "Questions", href: "/questions", icon: "book" },
  { key: "solved", label: "Solved", href: "/solved", icon: "check" },
  { key: "challenges", label: "Challenges", href: "/challenges", icon: "swords" },
  { key: "settings", label: "Settings", href: "/settings", icon: "gear" },
];

export function Sidebar({ mobile, onClose }) {
  const { user, logout, isAdmin } = useAuth();
  const location = useLocation();

  const initials = (user?.fullName || user?.username || "?")
    .split(" ").map((n) => n[0]).join("").toUpperCase().slice(0, 2);

  return (
    <aside className={`sidebar${mobile ? " open" : ""}`}>
      <div className="sidebar-head">
        <Logo />
        <button onClick={onClose} aria-label="Close navigation">
          <Icon name="x" />
        </button>
      </div>
      <nav>
        {NAV_ITEMS.map((item) => {
          const active = location.pathname === item.href || location.pathname.startsWith(item.href + "/");
          return (
            <Link key={item.key} to={item.href} className={active ? "active" : ""} onClick={onClose}>
              <Icon name={item.icon} />
              <span>{item.label}</span>
              {item.key === "challenges" ? <i /> : null}
            </Link>
          );
        })}
        {isAdmin && (
          <Link to="/admin" className={location.pathname.startsWith("/admin") ? "active" : ""} onClick={onClose}>
            <Icon name="gear" />
            <span>Admin</span>
          </Link>
        )}
      </nav>
      <div className="level">
        <span>
          <Icon name="target" />
        </span>
        <div>
          <small>Current level</small>
          <strong>{user?.experienceLevel ? capitalize(user.experienceLevel) : "Intermediate"}</strong>
        </div>
      </div>
      <button className="logout" onClick={logout}>
        <Icon name="logout" /> Log out
      </button>
    </aside>
  );
}

function capitalize(s) {
  return s ? s.charAt(0).toUpperCase() + s.slice(1) : s;
}
