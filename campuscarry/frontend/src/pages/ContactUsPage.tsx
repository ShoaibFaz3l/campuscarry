import { Link } from "react-router-dom";

export default function ContactUsPage() {
  return (
    <div className="mx-auto max-w-4xl px-4 py-12">
      <div className="rounded-2xl bg-white p-8 shadow-sm">
        <h1 className="text-3xl font-bold text-gray-900">Contact Us</h1>
        <p className="mt-2 text-xs text-gray-500">We are here to help our student community.</p>

        <div className="mt-8 grid grid-cols-1 gap-6 sm:grid-cols-2">
          <div className="rounded-xl border border-gray-100 bg-gray-50/50 p-5">
            <span className="text-2xl">✉️</span>
            <h3 className="mt-2 font-semibold text-gray-900">Support Email</h3>
            <p className="mt-1 text-sm text-gray-600">
              For account, verification, or payment inquiries:
            </p>
            <a
              href="mailto:shaikhshoaibfazal@gmail.com"
              className="mt-2 inline-block font-medium text-brand-600 hover:underline"
            >
              shaikhshoaibfazal@gmail.com
            </a>
          </div>

          <div className="rounded-xl border border-gray-100 bg-gray-50/50 p-5">
            <span className="text-2xl">📞</span>
            <h3 className="mt-2 font-semibold text-gray-900">Support Helpline</h3>
            <p className="mt-1 text-sm text-gray-600">
              Monday – Saturday, 9:00 AM – 7:00 PM IST
            </p>
            <a
              href="tel:+918261090219"
              className="mt-2 inline-block font-semibold text-gray-900 hover:text-brand-600"
            >
              +91 82610 90219
            </a>
          </div>

          <div className="rounded-xl border border-gray-100 bg-gray-50/50 p-5 sm:col-span-2">
            <span className="text-2xl">🏫</span>
            <h3 className="mt-2 font-semibold text-gray-900">Campus Operating Address</h3>
            <p className="mt-1 text-sm leading-relaxed text-gray-600">
              CampusCarry Student Procurement Hub<br />
              Shri Guru Gobind Singhji Institute of Engineering and Technology (SGGS),<br />
              Vishnupuri, Nanded, Maharashtra — 431606, India
            </p>
          </div>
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
