import { useState } from "react";
import { useRaiseDispute, useUploadEvidence } from "@/hooks/useDisputes";
import { extractErrorMessage } from "@/lib/errors";
import { toast } from "@/store/toastStore";
import type { DisputeReason } from "@/types/dispute";

interface Props {
  open: boolean;
  requestId: string;
  onClose: () => void;
  onRaised: () => void;
}

const REASON_OPTIONS: { value: DisputeReason; label: string }[] = [
  { value: "ITEM_NOT_RECEIVED", label: "Item not received" },
  { value: "WRONG_ITEM", label: "Wrong item" },
  { value: "DAMAGED", label: "Item damaged" },
  { value: "PRICE_MISMATCH", label: "Price mismatch" },
];

export default function RaiseDisputeModal({ open, requestId, onClose, onRaised }: Props) {
  const raiseMutation = useRaiseDispute(requestId);
  const [reason, setReason] = useState<DisputeReason>("ITEM_NOT_RECEIVED");
  const [description, setDescription] = useState("");
  const [evidenceFile, setEvidenceFile] = useState<File | null>(null);
  const [disputeId, setDisputeId] = useState<string | null>(null);
  const uploadMutation = useUploadEvidence(disputeId ?? "");

  if (!open) {
    return null;
  }

  const handleSubmit = () => {
    if (!description.trim()) {
      toast("error", "Please describe what went wrong.");
      return;
    }
    raiseMutation.mutate(
      { reason, description: description.trim() },
      {
        onSuccess: (dispute) => {
          setDisputeId(dispute.id);
          if (evidenceFile) {
            uploadMutation.mutate(
              { file: evidenceFile },
              {
                onSuccess: () => {
                  toast("success", "Dispute raised. Funds are on hold pending admin review.");
                  onRaised();
                },
                onError: (error) => {
                  toast("error", "Dispute raised, but evidence upload failed: " + extractErrorMessage(error));
                  onRaised();
                },
              }
            );
          } else {
            toast("success", "Dispute raised. Funds are on hold pending admin review.");
            onRaised();
          }
        },
        onError: (error) => toast("error", extractErrorMessage(error)),
      }
    );
  };

  const isSubmitting = raiseMutation.isPending || uploadMutation.isPending;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div className="absolute inset-0 bg-black/40" onClick={onClose} />
      <div className="relative w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
        <div className="flex items-start justify-between">
          <h2 className="text-lg font-semibold text-gray-900">Raise a Dispute</h2>
          <button onClick={onClose} className="text-gray-400 hover:text-gray-600" aria-label="Close">
            ✕
          </button>
        </div>
        <p className="mt-1 text-sm text-gray-500">
          Escrow funds will be frozen until an admin reviews and resolves this.
        </p>

        <div className="mt-4">
          <label className="block text-sm font-medium text-gray-700">Reason</label>
          <select
            value={reason}
            onChange={(e) => setReason(e.target.value as DisputeReason)}
            className="mt-1 w-full rounded-xl border border-gray-300 px-3 py-2 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
          >
            {REASON_OPTIONS.map((option) => (
              <option key={option.value} value={option.value}>
                {option.label}
              </option>
            ))}
          </select>
        </div>

        <div className="mt-4">
          <label className="block text-sm font-medium text-gray-700">Description</label>
          <textarea
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            rows={4}
            maxLength={2000}
            placeholder="Explain what happened..."
            className="mt-1 w-full rounded-xl border border-gray-300 px-3 py-2 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
          />
        </div>

        <div className="mt-4">
          <label className="block text-sm font-medium text-gray-700">Evidence (optional)</label>
          <input
            type="file"
            accept="image/*"
            onChange={(e) => setEvidenceFile(e.target.files?.[0] ?? null)}
            className="mt-1 w-full text-xs"
          />
        </div>

        <button
          onClick={handleSubmit}
          disabled={isSubmitting}
          className="mt-5 w-full rounded-xl bg-danger-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm hover:bg-danger-700 disabled:cursor-not-allowed disabled:opacity-60"
        >
          {isSubmitting ? "Submitting..." : "Raise Dispute"}
        </button>
      </div>
    </div>
  );
}
