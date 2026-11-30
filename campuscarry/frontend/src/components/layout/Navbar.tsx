import { useState } from "react";
import { Link, NavLink, useNavigate } from "react-router-dom";
import { useCurrentUser, useLogout } from "@/hooks/useAuth";
import NotificationDropdown from "@/components/notification/NotificationDropdown";

const navLinkClasses = ({ isActive }: { isActive: boolean }) =>
  `rounded-lg px-3 py-2 text-sm font-medium transition ${
    isActive ? "bg-brand-50 text-brand-700" : "text-gray-600 hover:bg-gray-100 hover:text-gray-900"
  }`;

export default function Navbar() {
  const user = useCurrentUser();
  const logoutMutation = useLogout();
  const navigate = useNavigate();
  const [mobileOpen, setMobileOpen] = useState(false);

  const handleLogout = () => {
    logoutMutation.mutate(undefined, {
      onSuccess: () => navigate("/login", { replace: true }),
    });
  };

  return (
    <nav className="sticky top-0 z-40 border-b border-gray-200 bg-white/95 backdrop-blur">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4">
        <div className="flex items-center gap-6">
          <Link to="/" className="flex items-center gap-2 text-lg font-bold text-brand-700">
            <span className="flex h-8 w-8 items-center justify-center rounded-xl bg-brand-600 text-white">
              CC
            </span>
            CampusCarry
          </Link>

          <div className="hidden items-center gap-1 md:flex">
            <NavLink to="/" className={navLinkClasses} end>
              Active Feed
            </NavLink>
            {user && (
              <NavLink to="/my-tasks" className={navLinkClasses}>
                My Tasks
              </NavLink>
            )}
            {user && (
              <NavLink to="/payments" className={navLinkClasses}>
                Payments
              </NavLink>
            )}
            {user?.roles.includes("ADMIN") && (
              <NavLink to="/admin" className={navLinkClasses}>
                Admin
              </NavLink>
            )}
            {user && (
              <NavLink to="/profile" className={navLinkClasses}>
                Profile
              </NavLink>
            )}
            {user && user.verificationStatus !== "VERIFIED" && (
              <NavLink to="/verify" className={navLinkClasses}>
                Get Verified
              </NavLink>
            )}
          </div>
        </div>

        <div className="hidden items-center gap-3 md:flex">
          {user ? (
            <>
              <NotificationDropdown />
              <VerifiedBadge status={user.verificationStatus} />
              <button
                onClick={handleLogout}
                disabled={logoutMutation.isPending}
                className="rounded-lg border border-gray-300 px-3 py-2 text-sm font-medium text-gray-700 transition hover:bg-gray-50 disabled:opacity-60"
              >
                {logoutMutation.isPending ? "Signing out..." : "Sign out"}
              </button>
            </>
          ) : (
            <>
              <Link
                to="/login"
                className="rounded-lg px-3 py-2 text-sm font-medium text-gray-700 hover:bg-gray-100"
              >
                Sign in
              </Link>
              <Link
                to="/register"
                className="rounded-lg bg-brand-600 px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-brand-700"
              >
                Get started
              </Link>
            </>
          )}
        </div>

        <button
          className="flex h-10 w-10 items-center justify-center rounded-lg text-gray-600 hover:bg-gray-100 md:hidden"
          onClick={() => setMobileOpen((open) => !open)}
          aria-label="Toggle menu"
        >
          {mobileOpen ? "✕" : "☰"}
        </button>
      </div>

      {mobileOpen && (
        <div className="border-t border-gray-200 bg-white px-4 py-3 md:hidden">
          <div className="flex flex-col gap-1">
            <NavLink to="/" className={navLinkClasses} end onClick={() => setMobileOpen(false)}>
              Active Feed
            </NavLink>
            {user && (
              <NavLink to="/my-tasks" className={navLinkClasses} onClick={() => setMobileOpen(false)}>
                My Tasks
              </NavLink>
            )}
            {user && (
              <NavLink to="/payments" className={navLinkClasses} onClick={() => setMobileOpen(false)}>
                Payments
              </NavLink>
            )}
            {user?.roles.includes("ADMIN") && (
              <NavLink to="/admin" className={navLinkClasses} onClick={() => setMobileOpen(false)}>
                Admin
              </NavLink>
            )}
            {user && (
              <NavLink to="/profile" className={navLinkClasses} onClick={() => setMobileOpen(false)}>
                Profile
              </NavLink>
            )}
            {user && user.verificationStatus !== "VERIFIED" && (
              <NavLink to="/verify" className={navLinkClasses} onClick={() => setMobileOpen(false)}>
                Get Verified
              </NavLink>
            )}

            <div className="mt-2 border-t border-gray-100 pt-2">
              {user ? (
                <button
                  onClick={handleLogout}
                  disabled={logoutMutation.isPending}
                  className="w-full rounded-lg border border-gray-300 px-3 py-2 text-left text-sm font-medium text-gray-700 hover:bg-gray-50"
                >
                  {logoutMutation.isPending ? "Signing out..." : "Sign out"}
                </button>
              ) : (
                <div className="flex flex-col gap-2">
                  <Link
                    to="/login"
                    onClick={() => setMobileOpen(false)}
                    className="rounded-lg px-3 py-2 text-sm font-medium text-gray-700 hover:bg-gray-100"
                  >
                    Sign in
                  </Link>
                  <Link
                    to="/register"
                    onClick={() => setMobileOpen(false)}
                    className="rounded-lg bg-brand-600 px-3 py-2 text-center text-sm font-semibold text-white hover:bg-brand-700"
                  >
                    Get started
                  </Link>
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </nav>
  );
}

function VerifiedBadge({ status }: { status: string | null }) {
  if (status === "VERIFIED") {
    return (
      <span className="inline-flex items-center gap-1 rounded-full bg-success-500/10 px-2.5 py-1 text-xs font-semibold text-success-600">
        ✓ Verified Student
      </span>
    );
  }
  if (status === "PENDING") {
    return (
      <span className="inline-flex items-center gap-1 rounded-full bg-warning-500/10 px-2.5 py-1 text-xs font-semibold text-warning-600">
        Verification pending
      </span>
    );
  }
  return (
    <span className="inline-flex items-center gap-1 rounded-full bg-gray-100 px-2.5 py-1 text-xs font-semibold text-gray-500">
      Not verified
    </span>
  );
}
