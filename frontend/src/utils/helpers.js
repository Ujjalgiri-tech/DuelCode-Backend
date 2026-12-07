export function cn(...classes) {
  return classes.filter(Boolean).join(" ");
}

export function formatDate(dateString) {
  if (!dateString) return "-";
  const d = new Date(dateString);
  return d.toLocaleDateString(undefined, { month: "short", day: "numeric", year: "numeric" });
}

export function formatDateTime(dateString) {
  if (!dateString) return "-";
  const d = new Date(dateString);
  return d.toLocaleString(undefined, { month: "short", day: "numeric", hour: "2-digit", minute: "2-digit" });
}

export function capitalize(str) {
  if (!str) return "";
  return str.charAt(0).toUpperCase() + str.slice(1);
}

export function difficultyColor(difficulty) {
  switch ((difficulty || "").toUpperCase()) {
    case "EASY": return "easy";
    case "MEDIUM": return "medium";
    case "HARD": return "hard";
    default: return "default";
  }
}

export function verdictColor(verdict) {
  switch ((verdict || "").toUpperCase()) {
    case "ACCEPTED": return "accepted";
    case "WRONG_ANSWER": return "rejected";
    case "TIME_LIMIT_EXCEEDED": return "rejected";
      case "MEMORY_LIMIT_EXCEEDED": return "rejected";
      case "INTERNAL_ERROR": return "rejected";
    case "RUNTIME_ERROR": return "rejected";
    case "COMPILATION_ERROR": return "rejected";
    case "PENDING": return "pending";
    case "RUNNING": return "running";
    default: return "default";
  }
}

