import { useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { useAuth } from "../../context/AuthContext";
import { useTheme } from "../../context/ThemeContext";
import { Icon } from "../common/Icon";

export function TopNav({ onOpenMobile, pageTitle }) {
  const { user } = useAuth();
  const { toggleTheme, theme } = useTheme();
  const location = useLocation();

  const initials = (user?.fullName || user?.username || "?")
    .split(" ").map((n) => n[0]).join("").toUpperCase().slice(0, 2);

  return (
    <header className="topbar">
      <div>
        <button className="mobile-menu" onClick={onOpenMobile} aria-label="Open navigation">
          <Icon name="menu" />
        </button>
        <strong>{pageTitle || titleFor(location.pathname)}</strong>
      </div>
      <div>
        <Link to="/questions" className="search" title="Search">
          <Icon name="search" size={17} />
          <span>Search anything</span>
          <kbd>⌘ K</kbd>
        </Link>
        <button className="icon-btn" onClick={toggleTheme} aria-label="Toggle color theme">
          <Icon name={theme === "dark" ? "sun" : "moon"} />
        </button>
        <Link to="/settings" className="profile">
          <span>{user?.profilePicture ? <img src={user.profilePicture} alt="" className="rounded-full w-full h-full object-cover" /> : initials}</span>
          <div>
            <strong>{user?.fullName || user?.username}</strong>
            <small>{user?.experienceLevel ? capitalize(user.experienceLevel) : "Intermediate"}</small>
          </div>
        </Link>
      </div>
    </header>
  );
}

function titleFor(path) {
  if (path.startsWith("/dashboard")) return "Dashboard";
  if (path.startsWith("/questions")) return "Questions";
  if (path.startsWith("/solved")) return "Solved";
  if (path.startsWith("/challenges")) return "Challenges";
  if (path.startsWith("/settings")) return "Settings";
  if (path.startsWith("/admin")) return "Admin";
  return "DuelCode";
}
function capitalize(s) { return s ? s.charAt(0).toUpperCase() + s.slice(1) : s; }
