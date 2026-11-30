import { useState } from "react";
import { useSubmitRating } from "@/hooks/useRatings";
import { extractErrorMessage } from "@/lib/errors";
import { toast } from "@/store/toastStore";

interface Props {
  open: boolean;
  requestId: string;
  counterpartName: string;
  onClose: () => void;
  onSubmitted: () => void;
}

export default function RatingModal({ open, requestId, counterpartName, onClose, onSubmitted }: Props) {
  const submitMutation = useSubmitRating(requestId);
  const [stars, setStars] = useState(0);
  const [hoverStars, setHoverStars] = useState(0);
  const [feedback, setFeedback] = useState("");

  if (!open) {
    return null;
  }

  const handleSubmit = () => {
    if (stars < 1) {
      toast("error", "Please select a star rating.");
      return;
    }
    submitMutation.mutate(
      { ratingStars: stars, feedback: feedback.trim() || undefined },
      {
        onSuccess: () => {
          toast("success", "Thanks for your feedback!");
          onSubmitted();
        },
        onError: (error) => toast("error", extractErrorMessage(error)),
      }
    );
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div className="absolute inset-0 bg-black/40" onClick={onClose} />
      <div className="relative w-full max-w-sm rounded-2xl bg-white p-6 shadow-xl">
        <div className="flex items-start justify-between">
          <h2 className="text-lg font-semibold text-gray-900">Rate {counterpartName}</h2>
          <button onClick={onClose} className="text-gray-400 hover:text-gray-600" aria-label="Close">
            ✕
          </button>
        </div>
        <p className="mt-1 text-sm text-gray-500">How was your experience on this task?</p>

        <div className="mt-5 flex justify-center gap-2">
          {[1, 2, 3, 4, 5].map((value) => {
            const filled = (hoverStars || stars) >= value;
            return (
              <button
                key={value}
                type="button"
                onMouseEnter={() => setHoverStars(value)}
                onMouseLeave={() => setHoverStars(0)}
                onClick={() => setStars(value)}
                className={`text-3xl transition ${filled ? "text-warning-500" : "text-gray-300"}`}
                aria-label={`${value} star${value > 1 ? "s" : ""}`}
              >
                {filled ? "★" : "☆"}
              </button>
            );
          })}
        </div>

        <textarea
          value={feedback}
          onChange={(e) => setFeedback(e.target.value)}
          rows={3}
          maxLength={1000}
          placeholder="Optional feedback..."
          className="mt-4 w-full rounded-xl border border-gray-300 px-3 py-2 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
        />

        <button
          onClick={handleSubmit}
          disabled={submitMutation.isPending}
          className="mt-4 w-full rounded-xl bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-brand-700 disabled:cursor-not-allowed disabled:opacity-60"
        >
          {submitMutation.isPending ? "Submitting..." : "Submit Rating"}
        </button>
      </div>
    </div>
  );
}
