import { NavLink } from "react-router-dom";
import { BarChart3, LayoutDashboard, LogOut, Settings, Sparkles } from "lucide-react";
import { useAuth } from "@/context/AuthContext";

const navItems = [
  { to: "/app/dashboard", label: "Dashboard", icon: LayoutDashboard },
  { to: "/app/analytics", label: "Analytics", icon: BarChart3 },
  { to: "/app/settings", label: "Settings", icon: Settings },
];

function AppSidebar() {
  const { user, logout } = useAuth();

  return (
    <aside className="app-sidebar p-5 md:p-6 flex flex-col gap-6 md:min-h-screen">
      <div className="flex items-center justify-between md:justify-start gap-3">
        <div className="h-10 w-10 rounded-xl bg-[var(--accent-main)] text-[var(--surface-0)] grid place-items-center shadow-lg shadow-amber-500/30">
          <Sparkles size={18} />
        </div>
        <div>
          <h1 className="text-lg font-semibold tracking-tight">GitPulse 360</h1>
          <p className="text-xs text-[var(--text-muted)]">Engineering Command Center</p>
        </div>
      </div>

      <nav className="flex md:flex-col gap-2 overflow-x-auto pb-1">
        {navItems.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.to}
              to={item.to}
              className={({ isActive }) =>
                `nav-pill ${isActive ? "nav-pill-active" : ""}`
              }
            >
              <Icon size={16} />
              {item.label}
            </NavLink>
          );
        })}
      </nav>

      <div className="mt-auto panel p-4">
        <p className="text-sm font-medium">{user?.fullName}</p>
        <p className="text-xs text-[var(--text-muted)]">{user?.role}</p>
        <button
          type="button"
          onClick={logout}
          className="mt-3 w-full inline-flex items-center justify-center gap-2 rounded-lg border border-[var(--line)] py-2 text-sm hover:bg-[var(--surface-2)] transition"
        >
          <LogOut size={14} />
          Logout
        </button>
      </div>
    </aside>
  );
}

export default AppSidebar;
