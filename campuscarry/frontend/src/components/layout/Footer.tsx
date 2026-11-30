import { Link } from "react-router-dom";

export default function Footer() {
  return (
    <footer className="mt-16 border-t border-gray-200 bg-white">
      <div className="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
        <div className="flex flex-col items-center justify-between gap-4 sm:flex-row">
          <div className="flex items-center gap-2">
            <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-brand-600 text-xs font-bold text-white">
              CC
            </span>
            <span className="text-sm font-semibold text-gray-900">CampusCarry</span>
            <span className="text-xs text-gray-400">· City-to-campus procurement</span>
          </div>

          <div className="flex flex-wrap items-center justify-center gap-6 text-xs text-gray-500">
            <Link to="/terms" className="transition hover:text-gray-900">
              Terms & Conditions
            </Link>
            <Link to="/privacy" className="transition hover:text-gray-900">
              Privacy Policy
            </Link>
            <Link to="/refunds" className="transition hover:text-gray-900">
              Refund Policy
            </Link>
            <Link to="/contact" className="transition hover:text-gray-900">
              Contact Us
            </Link>
          </div>

          <p className="text-xs text-gray-400">
            © {new Date().getFullYear()} CampusCarry. Secured with Escrow.
          </p>
        </div>
      </div>
    </footer>
  );
}
