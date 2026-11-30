import { Link } from "react-router-dom";

export default function TermsPage() {
  return (
    <div className="mx-auto max-w-4xl px-4 py-12">
      <div className="rounded-2xl bg-white p-8 shadow-sm">
        <h1 className="text-3xl font-bold text-gray-900">Terms & Conditions</h1>
        <p className="mt-2 text-xs text-gray-500">Last updated: November 2026</p>

        <div className="mt-8 space-y-6 text-sm leading-relaxed text-gray-700">
          <section>
            <h2 className="text-lg font-semibold text-gray-900">1. About CampusCarry</h2>
            <p className="mt-2">
              CampusCarry is a peer-to-peer student procurement marketplace platform. CampusCarry operates strictly as an
              intermediary technology platform connecting student requesters with verified student helpers for city-to-campus
              deliveries. CampusCarry is not a merchant, manufacturer, or retail seller of goods.
            </p>
          </section>

          <section>
            <h2 className="text-lg font-semibold text-gray-900">2. Eligibility & Student Verification</h2>
            <p className="mt-2">
              To accept tasks or act as a helper on the platform, users must be actively enrolled college students and
              successfully complete student ID verification.
            </p>
          </section>

          <section>
            <h2 className="text-lg font-semibold text-gray-900">3. Escrow Payment & OTP Handover</h2>
            <p className="mt-2">
              When a requester creates a request, the total payment (cost of items + helper delivery reward) is prepaid into
              an escrow hold via our authorized payment partner (Razorpay). Funds are securely held and are NOT released to
              the helper until the requester physically inspects the delivered item and confirms the 6-digit Handover OTP.
            </p>
          </section>

          <section>
            <h2 className="text-lg font-semibold text-gray-900">4. Prohibited Items</h2>
            <p className="mt-2">
              Users are strictly prohibited from requesting or delivering illegal drugs, narcotics, alcohol, tobacco, e-cigarettes,
              weapons, hazardous chemicals, adult products, or any items prohibited by the college administration or Indian law.
            </p>
          </section>

          <section>
            <h2 className="text-lg font-semibold text-gray-900">5. Dispute Resolution</h2>
            <p className="mt-2">
              In case of missing items, damaged products, or disputes prior to OTP handover, either party can raise a dispute.
              Our Admin Dispute Desk reviews receipts and evidence to issue appropriate partial or full refunds.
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
