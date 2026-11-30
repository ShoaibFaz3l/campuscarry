import { Link } from "react-router-dom";

export default function RefundPage() {
  return (
    <div className="mx-auto max-w-4xl px-4 py-12">
      <div className="rounded-2xl bg-white p-8 shadow-sm">
        <h1 className="text-3xl font-bold text-gray-900">Cancellation & Refund Policy</h1>
        <p className="mt-2 text-xs text-gray-500">Last updated: November 2026</p>

        <div className="mt-8 space-y-6 text-sm leading-relaxed text-gray-700">
          <section>
            <h2 className="text-lg font-semibold text-gray-900">1. Escrow Protection Guarantee</h2>
            <p className="mt-2">
              All payments made on CampusCarry are protected under our Escrow Protection Guarantee. Your prepaid funds are held
              safely in escrow and are never released to the helper until you verify the item and give the handover OTP.
            </p>
          </section>

          <section>
            <h2 className="text-lg font-semibold text-gray-900">2. Cancellation Before Acceptance</h2>
            <p className="mt-2">
              If you cancel an open request before any student helper has accepted it, a <strong>100% full refund</strong> is
              automatically processed immediately to your original payment method (Bank/UPI).
            </p>
          </section>

          <section>
            <h2 className="text-lg font-semibold text-gray-900">3. Disputes & Damaged Items</h2>
            <p className="mt-2">
              If an item is damaged, wrong, or not delivered, do NOT share your OTP. Raise a dispute through the task details
              page. The dispute resolution desk will review purchase receipts and photos to issue a full or partial refund.
            </p>
          </section>

          <section>
            <h2 className="text-lg font-semibold text-gray-900">4. Refund Processing Time</h2>
            <p className="mt-2">
              Approved refunds are credited back to the original source account (UPI / Debit Card / Netbanking) within 5 to 7
              business days, subject to standard banking clearing times.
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
