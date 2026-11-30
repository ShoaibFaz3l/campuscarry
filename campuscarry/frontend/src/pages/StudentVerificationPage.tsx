import { useRef, useState } from "react";
import type { ChangeEvent } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useMyVerificationHistory, useSubmitVerification } from "@/hooks/useVerification";
import { extractErrorMessage } from "@/lib/errors";
import type { StudentVerification } from "@/types/verification";

const MAX_FILE_SIZE_MB = 10;
const ACCEPTED_TYPES = ["image/jpeg", "image/png", "image/webp", "image/heic"];

const verificationSchema = z.object({
  campusName: z.string().min(1, "Campus name is required").max(150, "Campus name is too long"),
});

type VerificationFormValues = z.infer<typeof verificationSchema>;

export default function StudentVerificationPage() {
  const { data: history, isLoading: historyLoading } = useMyVerificationHistory();
  const submitMutation = useSubmitVerification();
  const fileInputRef = useRef<HTMLInputElement>(null);
  const [selectedFile, setSelectedFile] = useState<File | null>(null);
  const [fileError, setFileError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<VerificationFormValues>({ resolver: zodResolver(verificationSchema) });

  const latest = history?.[0];
  const hasPending = latest?.verificationStatus === "PENDING";

  const handleFileChange = (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0] ?? null;
    setFileError(null);

    if (!file) {
      setSelectedFile(null);
      return;
    }
    if (!ACCEPTED_TYPES.includes(file.type)) {
      setFileError("Please upload a JPEG, PNG, WEBP, or HEIC image.");
      setSelectedFile(null);
      return;
    }
    if (file.size > MAX_FILE_SIZE_MB * 1024 * 1024) {
      setFileError(`File must be smaller than ${MAX_FILE_SIZE_MB}MB.`);
      setSelectedFile(null);
      return;
    }
    setSelectedFile(file);
  };

  const onSubmit = (values: VerificationFormValues) => {
    if (!selectedFile) {
      setFileError("A photo of your student ID is required.");
      return;
    }
    submitMutation.mutate(
      { campusName: values.campusName, idPhoto: selectedFile },
      {
        onSuccess: () => {
          reset();
          setSelectedFile(null);
          if (fileInputRef.current) fileInputRef.current.value = "";
        },
      }
    );
  };

  return (
    <div className="mx-auto max-w-2xl px-4 py-10">
      <h1 className="text-2xl font-semibold text-gray-900">Student Verification</h1>
      <p className="mt-1 text-sm text-gray-600">
        Verified students get full access to CampusCarry — requesting items and helping others.
        Upload a clear photo of your student ID along with your campus name.
      </p>

      {hasPending ? (
        <div className="mt-8 rounded-2xl border border-warning-500/30 bg-warning-500/5 p-6">
          <h2 className="font-semibold text-warning-600">Verification pending review</h2>
          <p className="mt-1 text-sm text-gray-600">
            You submitted a verification request for <strong>{latest?.campusName}</strong> on{" "}
            {formatDate(latest?.submittedAt)}. We&apos;ll notify you once it&apos;s reviewed.
          </p>
        </div>
      ) : (
        <form
          className="mt-8 space-y-5 rounded-2xl bg-white p-6 shadow-card"
          onSubmit={handleSubmit(onSubmit)}
          noValidate
        >
          <div>
            <label htmlFor="campusName" className="block text-sm font-medium text-gray-700">
              Campus name
            </label>
            <input
              id="campusName"
              type="text"
              placeholder="e.g. State University of Technology"
              className={inputClasses(Boolean(errors.campusName))}
              {...register("campusName")}
            />
            {errors.campusName && (
              <p className="mt-1 text-sm text-danger-600">{errors.campusName.message}</p>
            )}
          </div>

          <div>
            <label htmlFor="idPhoto" className="block text-sm font-medium text-gray-700">
              Student ID photo
            </label>
            <input
              id="idPhoto"
              ref={fileInputRef}
              type="file"
              accept={ACCEPTED_TYPES.join(",")}
              onChange={handleFileChange}
              className="mt-1 block w-full rounded-xl border border-gray-300 px-3 py-2 text-sm text-gray-700 shadow-sm file:mr-4 file:rounded-lg file:border-0 file:bg-brand-50 file:px-3 file:py-1.5 file:text-sm file:font-medium file:text-brand-700 hover:file:bg-brand-100"
            />
            {fileError && <p className="mt-1 text-sm text-danger-600">{fileError}</p>}
            {selectedFile && !fileError && (
              <p className="mt-1 text-sm text-gray-500">Selected: {selectedFile.name}</p>
            )}
            <p className="mt-1 text-xs text-gray-400">JPEG, PNG, WEBP, or HEIC. Max {MAX_FILE_SIZE_MB}MB.</p>
          </div>

          {submitMutation.isError && (
            <p className="rounded-lg bg-danger-500/10 px-3 py-2 text-sm text-danger-600">
              {extractErrorMessage(submitMutation.error)}
            </p>
          )}

          <button
            type="submit"
            disabled={submitMutation.isPending}
            className="w-full rounded-xl bg-brand-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-700 disabled:cursor-not-allowed disabled:opacity-60"
          >
            {submitMutation.isPending ? "Submitting..." : "Submit for verification"}
          </button>
        </form>
      )}

      <section className="mt-10">
        <h2 className="text-lg font-semibold text-gray-900">Submission history</h2>
        {historyLoading ? (
          <p className="mt-2 text-sm text-gray-500">Loading...</p>
        ) : history && history.length > 0 ? (
          <ul className="mt-3 space-y-3">
            {history.map((item) => (
              <VerificationHistoryRow key={item.id} item={item} />
            ))}
          </ul>
        ) : (
          <p className="mt-2 text-sm text-gray-500">No verification requests yet.</p>
        )}
      </section>
    </div>
  );
}

function VerificationHistoryRow({ item }: { item: StudentVerification }) {
  return (
    <li className="flex items-center justify-between rounded-xl border border-gray-200 bg-white px-4 py-3">
      <div>
        <p className="text-sm font-medium text-gray-900">{item.campusName}</p>
        <p className="text-xs text-gray-500">Submitted {formatDate(item.submittedAt)}</p>
        {item.verificationStatus === "REJECTED" && item.rejectionReason && (
          <p className="mt-1 text-xs text-danger-600">Reason: {item.rejectionReason}</p>
        )}
      </div>
      <StatusPill status={item.verificationStatus} />
    </li>
  );
}

function StatusPill({ status }: { status: StudentVerification["verificationStatus"] }) {
  const styles: Record<StudentVerification["verificationStatus"], string> = {
    PENDING: "bg-warning-500/10 text-warning-600",
    VERIFIED: "bg-success-500/10 text-success-600",
    REJECTED: "bg-danger-500/10 text-danger-600",
    SUSPENDED: "bg-gray-200 text-gray-600",
  };
  return (
    <span className={`rounded-full px-2.5 py-1 text-xs font-semibold ${styles[status]}`}>{status}</span>
  );
}

function formatDate(iso: string | undefined): string {
  if (!iso) return "";
  return new Date(iso).toLocaleDateString(undefined, { year: "numeric", month: "short", day: "numeric" });
}

function inputClasses(hasError: boolean): string {
  return `mt-1 block w-full rounded-xl border px-3 py-2 text-sm shadow-sm focus:outline-none focus:ring-2 ${
    hasError ? "border-danger-500 focus:ring-danger-500" : "border-gray-300 focus:ring-brand-500"
  }`;
}
