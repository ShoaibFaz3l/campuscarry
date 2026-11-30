import { Link } from "react-router-dom";

export default function PrivacyPage() {
  return (
    <div className="mx-auto max-w-4xl px-4 py-12">
      <div className="rounded-2xl bg-white p-8 shadow-sm">
        <h1 className="text-3xl font-bold text-gray-900">Privacy Policy</h1>
        <p className="mt-2 text-xs text-gray-500">Last updated: November 2026</p>

        <div className="mt-8 space-y-6 text-sm leading-relaxed text-gray-700">
          <section>
            <h2 className="text-lg font-semibold text-gray-900">1. Information We Collect</h2>
            <p className="mt-2">
              We collect information you provide directly, such as your full name, student college email address, phone number,
              campus/hostel information, student ID card photo for verification, and UPI ID for payouts.
            </p>
          </section>

          <section>
            <h2 className="text-lg font-semibold text-gray-900">2. Payment Security</h2>
            <p className="mt-2">
              CampusCarry does NOT store your debit/credit card numbers, CVVs, or UPI PINs. All financial checkout transactions
              are encrypted and handled by PCI-DSS compliant payment gateways (Razorpay).
            </p>
          </section>

          <section>
            <h2 className="text-lg font-semibold text-gray-900">3. How Information is Used</h2>
            <p className="mt-2">
              Your details are used solely to facilitate student identity verification, in-app coordination between requesters
              and helpers, and automated escrow payouts upon task handover.
            </p>
          </section>

          <section>
            <h2 className="text-lg font-semibold text-gray-900">4. Contact & Data Deletion</h2>
            <p className="mt-2">
              Users can request account or verification photo deletion at any time by contacting our support team at{" "}
              <a href="mailto:shaikhshoaibfazal@gmail.com" className="text-brand-600 underline">shaikhshoaibfazal@gmail.com</a>.
            </p>
          </section>
        </div>

        <div className="mt-8 border-t border-gray-100 pt-6">
          <Link to="/" className="text-sm font-semibold text-brand-600 hover:underline">
            ← Return to Marketplace Feed
          </Link>
        </div>
      </div>
    </div>
  );
}
