import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuthStore } from "@/store/authStore";
import FullPageSpinner from "@/components/ui/FullPageSpinner";

/** Blocks access until a session exists; redirects to /login otherwise, preserving the intended destination. */
export function RequireAuth() {
  const user = useAuthStore((s) => s.user);
  const status = useAuthStore((s) => s.status);
  const location = useLocation();

  if (status === "loading") {
    return <FullPageSpinner />;
  }
  if (!user) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }
  return <Outlet />;
}

/**
 * Requires both a session AND a VERIFIED student-verification status.
 * Used to gate flows like creating a request or accepting a task, which
 * should only be available to confirmed students.
 */
export function RequireVerifiedStudent() {
  const user = useAuthStore((s) => s.user);
  const status = useAuthStore((s) => s.status);
  const location = useLocation();

  if (status === "loading") {
    return <FullPageSpinner />;
  }
  if (!user) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }
  if (user.verificationStatus !== "VERIFIED") {
    return <Navigate to="/verify" state={{ from: location }} replace />;
  }
  return <Outlet />;
}

/** Requires a session with the ADMIN role; otherwise redirects to the home feed. */
export function RequireAdmin() {
  const user = useAuthStore((s) => s.user);
  const status = useAuthStore((s) => s.status);
  const location = useLocation();

  if (status === "loading") {
    return <FullPageSpinner />;
  }
  if (!user) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }
  if (!user.roles.includes("ADMIN")) {
    return <Navigate to="/" replace />;
  }
  return <Outlet />;
}

/** Opposite of RequireAuth — for /login and /register, so a signed-in user can't revisit them. */
export function RedirectIfAuthenticated() {
  const user = useAuthStore((s) => s.user);
  const status = useAuthStore((s) => s.status);

  if (status === "loading") {
    return <FullPageSpinner />;
  }
  if (user) {
    return <Navigate to="/" replace />;
  }
  return <Outlet />;
}
