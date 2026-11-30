import { Navigate, Outlet, Route, Routes } from "react-router-dom";
import Navbar from "@/components/layout/Navbar";
import Footer from "@/components/layout/Footer";
import ToastContainer from "@/components/ui/ToastContainer";
import LoginPage from "@/pages/LoginPage";
import RegisterPage from "@/pages/RegisterPage";
import StudentVerificationPage from "@/pages/StudentVerificationPage";
import ProfilePage from "@/pages/ProfilePage";
import MarketplaceFeedPage from "@/pages/MarketplaceFeedPage";
import CreateRequestPage from "@/pages/CreateRequestPage";
import RequestDetailsPage from "@/pages/RequestDetailsPage";
import MyTasksPage from "@/pages/MyTasksPage";
import AdminDashboardPage from "@/pages/AdminDashboardPage";
import PaymentsPage from "@/pages/PaymentsPage";
import TermsPage from "@/pages/TermsPage";
import PrivacyPage from "@/pages/PrivacyPage";
import RefundPage from "@/pages/RefundPage";
import ContactUsPage from "@/pages/ContactUsPage";
import { RequireAdmin, RequireAuth, RedirectIfAuthenticated } from "@/routes/guards";
import { useSessionBootstrap } from "@/hooks/useAuth";

function AppLayout() {
  return (
    <div className="flex min-h-screen flex-col bg-gray-50">
      <Navbar />
      <ToastContainer />
      <main className="flex-1">
        <Outlet />
      </main>
      <Footer />
    </div>
  );
}

export default function App() {
  useSessionBootstrap();

  return (
    <Routes>
      <Route element={<AppLayout />}>
        {/* Auth pages — redirect away if already signed in */}
        <Route element={<RedirectIfAuthenticated />}>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
        </Route>

        {/* Authenticated */}
        <Route element={<RequireAuth />}>
          <Route path="/" element={<MarketplaceFeedPage />} />
          <Route path="/requests/new" element={<CreateRequestPage />} />
          <Route path="/requests/:id" element={<RequestDetailsPage />} />
          <Route path="/my-tasks" element={<MyTasksPage />} />
          <Route path="/payments" element={<PaymentsPage />} />
          <Route path="/verify" element={<StudentVerificationPage />} />
          <Route path="/profile" element={<ProfilePage />} />
        </Route>

        {/* Admin-only */}
        <Route element={<RequireAdmin />}>
          <Route path="/admin" element={<AdminDashboardPage />} />
        </Route>

        {/* Public compliance pages (Razorpay verification) */}
        <Route path="/terms" element={<TermsPage />} />
        <Route path="/privacy" element={<PrivacyPage />} />
        <Route path="/refunds" element={<RefundPage />} />
        <Route path="/contact" element={<ContactUsPage />} />

        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  );
}
