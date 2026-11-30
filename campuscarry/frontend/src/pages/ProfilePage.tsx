import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useMyProfile, useUpdateMyProfile } from "@/hooks/useProfile";
import { useWithdrawFunds } from "@/hooks/usePayments";
import { extractErrorMessage } from "@/lib/errors";
import { toast } from "@/store/toastStore";
import FullPageSpinner from "@/components/ui/FullPageSpinner";

const profileSchema = z.object({
  fullName: z.string().min(1, "Full name is required").max(150, "Full name is too long"),
  phone: z
    .string()
    .regex(/^\+?[0-9]{7,15}$/, "Enter a valid phone number")
    .optional()
    .or(z.literal("")),
  campusId: z.string().max(100, "Campus name is too long").optional().or(z.literal("")),
  upiId: z.string().max(100, "UPI ID is too long").optional().or(z.literal("")),
  bankAccountNumber: z.string().max(50, "Account number is too long").optional().or(z.literal("")),
  bankIfsc: z.string().max(20, "IFSC is too long").optional().or(z.literal("")),
  accountHolderName: z.string().max(150, "Holder name is too long").optional().or(z.literal("")),
  autoPayoutEnabled: z.boolean().optional(),
});

type ProfileFormValues = z.infer<typeof profileSchema>;

export default function ProfilePage() {
  const { data: profile, isLoading } = useMyProfile();
  const updateMutation = useUpdateMyProfile();
  const withdrawMutation = useWithdrawFunds();
  const [editing, setEditing] = useState(false);
  const [showWithdrawModal, setShowWithdrawModal] = useState(false);
  const [withdrawAmount, setWithdrawAmount] = useState<string>("");
  const [withdrawUpi, setWithdrawUpi] = useState<string>("");

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<ProfileFormValues>({ resolver: zodResolver(profileSchema) });

  useEffect(() => {
    if (profile) {
      reset({
        fullName: profile.fullName,
        phone: profile.phone ?? "",
        campusId: profile.campusId ?? "",
        upiId: profile.upiId ?? "",
        bankAccountNumber: profile.bankAccountNumber ?? "",
        bankIfsc: profile.bankIfsc ?? "",
        accountHolderName: profile.accountHolderName ?? "",
        autoPayoutEnabled: profile.autoPayoutEnabled ?? true,
      });
      setWithdrawUpi(profile.upiId ?? "");
    }
  }, [profile, reset]);

  if (isLoading || !profile) {
    return <FullPageSpinner />;
  }

  const onSubmit = (values: ProfileFormValues) => {
    updateMutation.mutate(
      {
        fullName: values.fullName,
        phone: values.phone || undefined,
        campusId: values.campusId || undefined,
        upiId: values.upiId || undefined,
        bankAccountNumber: values.bankAccountNumber || undefined,
        bankIfsc: values.bankIfsc || undefined,
        accountHolderName: values.accountHolderName || undefined,
        autoPayoutEnabled: values.autoPayoutEnabled,
      },
      {
        onSuccess: () => {
          toast("success", "Profile & Payout details updated successfully!");
          setEditing(false);
        },
        onError: (err) => {
          toast("error", extractErrorMessage(err));
        },
      }
    );
  };

  const handleWithdraw = (e: React.FormEvent) => {
    e.preventDefault();
    const amountNum = parseFloat(withdrawAmount);
    if (isNaN(amountNum) || amountNum <= 0) {
      toast("error", "Please enter a valid withdrawal amount.");
      return;
    }
    if (!withdrawUpi.trim()) {
      toast("error", "Please enter a valid UPI ID (e.g. name@upi).");
      return;
    }

    withdrawMutation.mutate(
      { amount: amountNum, upiId: withdrawUpi.trim() },
      {
        onSuccess: (data) => {
          toast("success", `₹${amountNum} successfully transferred to ${data.targetUpiId} (Ref: ${data.payoutId})!`);
          setShowWithdrawModal(false);
          setWithdrawAmount("");
        },
        onError: (err) => {
          toast("error", extractErrorMessage(err));
        },
      }
    );
  };

  const walletBalance = profile.walletBalance ?? 0;

  return (
    <div className="mx-auto max-w-3xl px-4 py-10">
      <div className="flex items-center gap-4">
        <div className="flex h-16 w-16 items-center justify-center overflow-hidden rounded-full bg-brand-100 text-xl font-semibold text-brand-700">
          {profile.avatarUrl ? (
            <img src={profile.avatarUrl} alt={profile.fullName} className="h-full w-full object-cover" />
          ) : (
            initials(profile.fullName)
          )}
        </div>
        <div>
          <div className="flex items-center gap-2">
            <h1 className="text-2xl font-semibold text-gray-900">{profile.fullName}</h1>
            <VerifiedBadge status={profile.verificationStatus} />
          </div>
          <p className="text-sm text-gray-500">{profile.email}</p>
          <p className="text-xs text-gray-400">Member since {formatDate(profile.memberSince)}</p>
        </div>
      </div>

      {/* Wallet Balance & Instant Payout Card */}
      <div className="mt-8 overflow-hidden rounded-2xl border border-indigo-100 bg-gradient-to-r from-indigo-500/10 via-purple-500/10 to-brand-500/10 p-6 shadow-sm">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div>
            <span className="text-xs font-semibold uppercase tracking-wider text-indigo-700">
              💳 CampusCarry Wallet (Refunds & Earnings)
            </span>
            <div className="mt-1 flex items-baseline gap-2">
              <span className="text-3xl font-bold text-gray-900">₹{walletBalance.toFixed(2)}</span>
              <span className="text-xs font-medium text-gray-500">Available balance</span>
            </div>
            <p className="mt-1 text-xs text-gray-600">
              Linked UPI:{" "}
              <span className="font-mono font-medium text-indigo-700">
                {profile.upiId || "Not set (edit profile to add)"}
              </span>
            </p>
          </div>
          <button
            onClick={() => {
              setWithdrawAmount(walletBalance > 0 ? String(walletBalance) : "100");
              setShowWithdrawModal(true);
            }}
            disabled={walletBalance <= 0}
            className="flex items-center justify-center gap-2 rounded-xl bg-indigo-600 px-5 py-2.5 text-sm font-semibold text-white shadow-md transition hover:bg-indigo-700 disabled:cursor-not-allowed disabled:opacity-50"
          >
            <span>💸 Withdraw to UPI</span>
          </button>
        </div>
      </div>

      {/* Stats Cards */}
      <div className="mt-6 grid grid-cols-1 gap-4 sm:grid-cols-3">
        <StatCard label="Trust score" value={profile.trustScore.toFixed(1)} />
        <StatCard label="Tasks completed" value={String(profile.totalTasksCompleted)} />
        <StatCard
          label="Average rating"
          value={profile.averageRating != null ? profile.averageRating.toFixed(1) : "—"}
        />
      </div>

      {/* Account Details & Real Banking / Payout Settings */}
      <div className="mt-8 rounded-2xl bg-white p-6 shadow-card">
        <div className="flex items-center justify-between">
          <div>
            <h2 className="text-lg font-semibold text-gray-900">Account & Payout Details</h2>
            <p className="text-xs text-gray-500">Manage your profile and real UPI/bank receiving credentials.</p>
          </div>
          {!editing && (
            <button
              onClick={() => setEditing(true)}
              className="text-sm font-medium text-brand-600 hover:text-brand-700"
            >
              Edit Details
            </button>
          )}
        </div>

        {editing ? (
          <form className="mt-5 space-y-4" onSubmit={handleSubmit(onSubmit)} noValidate>
            <div>
              <label htmlFor="fullName" className="block text-sm font-medium text-gray-700">
                Full name
              </label>
              <input
                id="fullName"
                type="text"
                className={inputClasses(Boolean(errors.fullName))}
                {...register("fullName")}
              />
              {errors.fullName && <p className="mt-1 text-sm text-danger-600">{errors.fullName.message}</p>}
            </div>

            <div className="grid grid-cols-2 gap-4">
              <div>
                <label htmlFor="phone" className="block text-sm font-medium text-gray-700">
                  Phone (WhatsApp)
                </label>
                <input
                  id="phone"
                  type="tel"
                  className={inputClasses(Boolean(errors.phone))}
                  {...register("phone")}
                />
                {errors.phone && <p className="mt-1 text-sm text-danger-600">{errors.phone.message}</p>}
              </div>

              <div>
                <label htmlFor="campusId" className="block text-sm font-medium text-gray-700">
                  Campus / Hostel
                </label>
                <input
                  id="campusId"
                  type="text"
                  className={inputClasses(Boolean(errors.campusId))}
                  {...register("campusId")}
                />
              </div>
            </div>

            {/* Payout & UPI section */}
            <div className="rounded-xl border border-indigo-100 bg-indigo-50/40 p-4">
              <h3 className="text-sm font-semibold text-indigo-900">⚡ Real Payout & UPI Settings (For Helpers)</h3>
              <p className="mt-0.5 text-xs text-gray-600">
                When you deliver items, earnings will transfer directly to this UPI ID or account.
              </p>

              <div className="mt-4 space-y-3">
                <div>
                  <label htmlFor="upiId" className="block text-xs font-medium text-gray-700">
                    UPI ID / VPA (e.g. username@okaxis, 9876543210@paytm)
                  </label>
                  <input
                    id="upiId"
                    type="text"
                    placeholder="student@upi"
                    className={inputClasses(Boolean(errors.upiId))}
                    {...register("upiId")}
                  />
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label htmlFor="bankAccountNumber" className="block text-xs font-medium text-gray-700">
                      Bank Account Number (Optional)
                    </label>
                    <input
                      id="bankAccountNumber"
                      type="text"
                      className={inputClasses(false)}
                      {...register("bankAccountNumber")}
                    />
                  </div>
                  <div>
                    <label htmlFor="bankIfsc" className="block text-xs font-medium text-gray-700">
                      Bank IFSC Code (Optional)
                    </label>
                    <input
                      id="bankIfsc"
                      type="text"
                      placeholder="SBIN0001234"
                      className={inputClasses(false)}
                      {...register("bankIfsc")}
                    />
                  </div>
                </div>

                <div className="flex items-center gap-2 pt-1">
                  <input
                    id="autoPayoutEnabled"
                    type="checkbox"
                    className="h-4 w-4 rounded border-gray-300 text-indigo-600 focus:ring-indigo-500"
                    {...register("autoPayoutEnabled")}
                  />
                  <label htmlFor="autoPayoutEnabled" className="text-xs font-medium text-gray-700">
                    Auto-transfer payout to UPI immediately when Requester verifies OTP
                  </label>
                </div>
              </div>
            </div>

            {updateMutation.isError && (
              <p className="rounded-lg bg-danger-500/10 px-3 py-2 text-sm text-danger-600">
                {extractErrorMessage(updateMutation.error)}
              </p>
            )}

            <div className="flex gap-3">
              <button
                type="submit"
                disabled={updateMutation.isPending}
                className="rounded-xl bg-brand-600 px-5 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-brand-700 disabled:opacity-60"
              >
                {updateMutation.isPending ? "Saving..." : "Save details"}
              </button>
              <button
                type="button"
                onClick={() => setEditing(false)}
                className="rounded-xl border border-gray-300 px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50"
              >
                Cancel
              </button>
            </div>
          </form>
        ) : (
          <dl className="mt-4 grid grid-cols-1 gap-4 sm:grid-cols-2">
            <DetailItem label="Phone" value={profile.phone ?? "Not provided"} />
            <DetailItem label="Campus" value={profile.campusId ?? "Not provided"} />
            <DetailItem
              label="Receiving UPI ID"
              value={profile.upiId ? `✓ ${profile.upiId}` : "Not configured (Click Edit to add)"}
            />
            <DetailItem
              label="Auto-Payout on OTP"
              value={profile.autoPayoutEnabled ? "Enabled (Instant UPI Transfer)" : "Disabled (Credits to in-app wallet)"}
            />
            <DetailItem label="Email verified" value={profile.emailVerified ? "Yes" : "No"} />
            <DetailItem label="Account status" value={profile.accountStatus} />
          </dl>
        )}
      </div>

      {/* Withdrawal Modal */}
      {showWithdrawModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
          <div className="absolute inset-0 bg-black/40" onClick={() => setShowWithdrawModal(false)} />
          <div className="relative w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
            <div className="flex items-center justify-between">
              <h3 className="text-lg font-bold text-gray-900">Withdraw to UPI</h3>
              <button
                onClick={() => setShowWithdrawModal(false)}
                className="text-gray-400 hover:text-gray-600"
              >
                ✕
              </button>
            </div>
            <p className="mt-1 text-xs text-gray-500">
              Transfer funds from your CampusCarry wallet to your real bank account / UPI ID.
            </p>

            <form onSubmit={handleWithdraw} className="mt-4 space-y-4">
              <div>
                <label className="block text-xs font-medium text-gray-700">Amount (₹)</label>
                <input
                  type="number"
                  step="0.01"
                  max={walletBalance}
                  min="1"
                  required
                  value={withdrawAmount}
                  onChange={(e) => setWithdrawAmount(e.target.value)}
                  className="mt-1 block w-full rounded-xl border border-gray-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                />
                <span className="text-[11px] text-gray-500">
                  Max available: ₹{walletBalance.toFixed(2)}
                </span>
              </div>

              <div>
                <label className="block text-xs font-medium text-gray-700">Target UPI ID</label>
                <input
                  type="text"
                  required
                  placeholder="e.g. rahul@okaxis"
                  value={withdrawUpi}
                  onChange={(e) => setWithdrawUpi(e.target.value)}
                  className="mt-1 block w-full rounded-xl border border-gray-300 px-3 py-2 text-sm focus:border-indigo-500 focus:outline-none"
                />
              </div>

              <div className="rounded-lg bg-indigo-50 p-3 text-[11px] text-indigo-800">
                ⚡ Processed via RazorpayX Instant UPI Payout. Transfer completes within seconds.
              </div>

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setShowWithdrawModal(false)}
                  className="rounded-xl border border-gray-300 px-4 py-2 text-xs font-medium text-gray-700 hover:bg-gray-50"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  disabled={withdrawMutation.isPending}
                  className="rounded-xl bg-indigo-600 px-5 py-2 text-xs font-semibold text-white shadow-sm hover:bg-indigo-700 disabled:opacity-60"
                >
                  {withdrawMutation.isPending ? "Transferring..." : "Confirm Payout →"}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}

function StatCard({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-2xl bg-white p-5 text-center shadow-card">
      <p className="text-2xl font-bold text-gray-900">{value}</p>
      <p className="mt-1 text-sm text-gray-500">{label}</p>
    </div>
  );
}

function DetailItem({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="text-xs font-medium uppercase tracking-wide text-gray-400">{label}</dt>
      <dd className="mt-1 text-sm text-gray-900">{value}</dd>
    </div>
  );
}

function VerifiedBadge({ status }: { status: string | null }) {
  if (status === "VERIFIED") {
    return (
      <span className="inline-flex items-center gap-1 rounded-full bg-success-500/10 px-2.5 py-1 text-xs font-semibold text-success-600">
        ✓ Verified Student
      </span>
    );
  }
  if (status === "PENDING") {
    return (
      <span className="inline-flex items-center gap-1 rounded-full bg-warning-500/10 px-2.5 py-1 text-xs font-semibold text-warning-600">
        Pending verification
      </span>
    );
  }
  return (
    <span className="inline-flex items-center gap-1 rounded-full bg-gray-100 px-2.5 py-1 text-xs font-semibold text-gray-500">
      Not verified
    </span>
  );
}

function initials(name: string): string {
  return name
    .split(" ")
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase())
    .join("");
}

function formatDate(iso: string): string {
  return new Date(iso).toLocaleDateString(undefined, { year: "numeric", month: "long", day: "numeric" });
}

function inputClasses(hasError: boolean): string {
  return `mt-1 block w-full rounded-xl border px-3 py-2 text-sm shadow-sm focus:outline-none focus:ring-2 ${
    hasError ? "border-danger-500 focus:ring-danger-500" : "border-gray-300 focus:ring-brand-500"
  }`;
}
