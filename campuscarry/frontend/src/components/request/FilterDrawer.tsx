import type { Category, FeedFilters, RequestUrgency } from "@/types/request";

interface Props {
  open: boolean;
  onClose: () => void;
  categories: Category[];
  filters: FeedFilters;
  onChange: (filters: FeedFilters) => void;
  onApply: () => void;
  onReset: () => void;
}

const URGENCY_OPTIONS: RequestUrgency[] = ["ANYTIME", "SOON", "URGENT"];

export default function FilterDrawer({ open, onClose, categories, filters, onChange, onApply, onReset }: Props) {
  if (!open) {
    return null;
  }

  return (
    <div className="fixed inset-0 z-40 flex justify-end">
      <div className="absolute inset-0 bg-black/30" onClick={onClose} />
      <div className="relative flex h-full w-full max-w-sm flex-col bg-white p-6 shadow-xl">
        <div className="flex items-center justify-between">
          <h2 className="text-lg font-semibold text-gray-900">Filters</h2>
          <button onClick={onClose} className="text-gray-500 hover:text-gray-700" aria-label="Close filters">
            ✕
          </button>
        </div>

        <div className="mt-6 flex-1 space-y-6 overflow-y-auto">
          <div>
            <label htmlFor="filter-category" className="block text-sm font-medium text-gray-700">
              Category
            </label>
            <select
              id="filter-category"
              value={filters.categoryId ?? ""}
              onChange={(e) =>
                onChange({ ...filters, categoryId: e.target.value ? Number(e.target.value) : undefined })
              }
              className="mt-1 block w-full rounded-xl border border-gray-300 px-3 py-2 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
            >
              <option value="">All categories</option>
              {categories.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.name}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label htmlFor="filter-min-reward" className="block text-sm font-medium text-gray-700">
              Min. total reward
            </label>
            <input
              id="filter-min-reward"
              type="number"
              min={0}
              value={filters.minReward ?? ""}
              onChange={(e) =>
                onChange({ ...filters, minReward: e.target.value ? Number(e.target.value) : undefined })
              }
              placeholder="e.g. 50"
              className="mt-1 block w-full rounded-xl border border-gray-300 px-3 py-2 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
            />
          </div>

          <div>
            <label htmlFor="filter-max-total" className="block text-sm font-medium text-gray-700">
              Max. total budget
            </label>
            <input
              id="filter-max-total"
              type="number"
              min={0}
              value={filters.maxTotal ?? ""}
              onChange={(e) =>
                onChange({ ...filters, maxTotal: e.target.value ? Number(e.target.value) : undefined })
              }
              placeholder="e.g. 500"
              className="mt-1 block w-full rounded-xl border border-gray-300 px-3 py-2 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
            />
          </div>

          <fieldset>
            <legend className="block text-sm font-medium text-gray-700">Urgency</legend>
            <div className="mt-2 flex flex-col gap-2">
              {URGENCY_OPTIONS.map((option) => (
                <label key={option} className="flex items-center gap-2 text-sm text-gray-700">
                  <input
                    type="radio"
                    name="urgency"
                    checked={(filters.urgency ?? "ANYTIME") === option}
                    onChange={() => onChange({ ...filters, urgency: option })}
                    className="text-brand-600 focus:ring-brand-500"
                  />
                  {urgencyLabel(option)}
                </label>
              ))}
            </div>
          </fieldset>
        </div>

        <div className="mt-6 flex gap-3 border-t border-gray-100 pt-4">
          <button
            onClick={onReset}
            className="flex-1 rounded-xl border border-gray-300 px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50"
          >
            Reset
          </button>
          <button
            onClick={() => {
              onApply();
              onClose();
            }}
            className="flex-1 rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700"
          >
            Apply
          </button>
        </div>
      </div>
    </div>
  );
}

function urgencyLabel(option: RequestUrgency): string {
  switch (option) {
    case "URGENT":
      return "Urgent — due within 24 hours";
    case "SOON":
      return "Soon — due within 3 days";
    default:
      return "Anytime";
  }
}
