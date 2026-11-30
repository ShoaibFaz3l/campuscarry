import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useCategories } from "@/hooks/useCategories";
import { useAcceptRequest, useRequestFeed } from "@/hooks/useRequests";
import RequestCard from "@/components/request/RequestCard";
import FilterDrawer from "@/components/request/FilterDrawer";
import { toast } from "@/store/toastStore";
import { extractErrorMessage } from "@/lib/errors";
import type { FeedFilters } from "@/types/request";

export default function MarketplaceFeedPage() {
  const navigate = useNavigate();
  const [searchInput, setSearchInput] = useState("");
  const [filters, setFilters] = useState<FeedFilters>({});
  const [draftFilters, setDraftFilters] = useState<FeedFilters>({});
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [page, setPage] = useState(0);

  const { data: categories } = useCategories();
  const activeFilters: FeedFilters = { ...filters, keyword: searchInput || undefined };
  const { data: feed, isLoading, isFetching } = useRequestFeed(activeFilters, page);
  const acceptMutation = useAcceptRequest();

  const handleAccept = (id: string) => {
    acceptMutation.mutate(id, {
      onSuccess: () => {
        toast("success", "Request accepted! Head to the details page to get started.");
      },
      onError: (error) => {
        // Covers the "someone else just claimed it" 409 as well as the
        // "not verified" 403 — both come back as plain problem+json details.
        toast("error", extractErrorMessage(error));
      },
    });
  };

  const openDrawer = () => {
    setDraftFilters(filters);
    setDrawerOpen(true);
  };

  const applyFilters = () => {
    setFilters(draftFilters);
    setPage(0);
  };

  const resetFilters = () => {
    setDraftFilters({});
    setFilters({});
    setPage(0);
  };

  const activeFilterCount = Object.entries(filters).filter(
    ([key, value]) => key !== "keyword" && value !== undefined && value !== "ANYTIME"
  ).length;

  return (
    <div className="mx-auto max-w-6xl px-4 py-8">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-semibold text-gray-900">Active Requests</h1>
          <p className="mt-1 text-sm text-gray-500">Help a fellow student and earn a reward.</p>
        </div>
        <button
          onClick={() => navigate("/requests/new")}
          className="rounded-xl bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-brand-700"
        >
          + New Request
        </button>
      </div>

      <div className="mt-6 flex gap-3">
        <input
          type="search"
          value={searchInput}
          onChange={(e) => {
            setSearchInput(e.target.value);
            setPage(0);
          }}
          placeholder="Search by item, brand, or keyword..."
          className="flex-1 rounded-xl border border-gray-300 px-4 py-2.5 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
        />
        <button
          onClick={openDrawer}
          className="relative flex items-center gap-2 rounded-xl border border-gray-300 px-4 py-2.5 text-sm font-medium text-gray-700 hover:bg-gray-50"
        >
          Filters
          {activeFilterCount > 0 && (
            <span className="flex h-5 w-5 items-center justify-center rounded-full bg-brand-600 text-xs font-semibold text-white">
              {activeFilterCount}
            </span>
          )}
        </button>
      </div>

      {isLoading ? (
        <div className="mt-16 flex justify-center">
          <div className="h-8 w-8 animate-spin rounded-full border-2 border-brand-200 border-t-brand-600" />
        </div>
      ) : feed && feed.content.length > 0 ? (
        <>
          <div className="mt-6 grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-3">
            {feed.content.map((request) => (
              <RequestCard
                key={request.id}
                request={request}
                onAccept={handleAccept}
                accepting={acceptMutation.isPending && acceptMutation.variables === request.id}
              />
            ))}
          </div>

          <div className="mt-8 flex items-center justify-center gap-3">
            <button
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              disabled={feed.first || isFetching}
              className="rounded-lg border border-gray-300 px-3 py-1.5 text-sm font-medium text-gray-700 hover:bg-gray-50 disabled:opacity-50"
            >
              Previous
            </button>
            <span className="text-sm text-gray-500">
              Page {feed.number + 1} of {Math.max(feed.totalPages, 1)}
            </span>
            <button
              onClick={() => setPage((p) => p + 1)}
              disabled={feed.last || isFetching}
              className="rounded-lg border border-gray-300 px-3 py-1.5 text-sm font-medium text-gray-700 hover:bg-gray-50 disabled:opacity-50"
            >
              Next
            </button>
          </div>
        </>
      ) : (
        <div className="mt-16 text-center text-gray-500">
          <p className="text-lg font-medium">No matching requests right now</p>
          <p className="mt-1 text-sm">Try adjusting your filters, or check back soon.</p>
        </div>
      )}

      <FilterDrawer
        open={drawerOpen}
        onClose={() => setDrawerOpen(false)}
        categories={categories ?? []}
        filters={draftFilters}
        onChange={setDraftFilters}
        onApply={applyFilters}
        onReset={resetFilters}
      />
    </div>
  );
}
