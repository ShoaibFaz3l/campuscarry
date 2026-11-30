import { useState } from "react";
import type { ReactNode } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { z } from "zod";
import { useNavigate } from "react-router-dom";
import { useCategories } from "@/hooks/useCategories";
import { useCreateRequest } from "@/hooks/useRequests";
import { extractErrorMessage, extractFieldErrors } from "@/lib/errors";
import { toast } from "@/store/toastStore";
import CheckoutModal from "@/components/payment/CheckoutModal";

const createRequestSchema = z.object({
  categoryId: z
    .number({
      required_error: "Please select a category",
      invalid_type_error: "Please select a category",
    })
    .int()
    .positive("Please select a category"),
  title: z.string().min(1, "Title is required").max(150, "Title is too long"),
  description: z.string().min(1, "Description is required").max(4000, "Description is too long"),
  brandModel: z.string().max(150, "Too long").optional().or(z.literal("")),
  maxItemBudget: z.coerce.number({ required_error: "Budget is required" }).min(1, "Must be at least 1"),
  helperReward: z.coerce.number({ required_error: "Reward is required" }).min(0, "Cannot be negative"),
  preferredShop: z.string().max(150, "Too long").optional().or(z.literal("")),
  campusHandoverLocation: z.string().min(1, "Handover location is required").max(255, "Too long"),
  deadline: z
    .string()
    .min(1, "Deadline is required")
    .refine((val) => !val || new Date(val) > new Date(), {
      message: "Deadline must be in the future",
    }),
  paymentMethod: z.enum(["ONLINE_ESCROW", "CASH_ON_HANDOVER"]).default("ONLINE_ESCROW"),
  receiptRequired: z.boolean().default(true),
});

type CreateRequestFormValues = z.infer<typeof createRequestSchema>;

const STEPS = ["Category", "Item & Budget", "Handover & Preferences", "Review & Submit"] as const;

const STEP_FIELDS: Record<number, (keyof CreateRequestFormValues)[]> = {
  0: ["categoryId"],
  1: ["title", "description", "brandModel", "maxItemBudget", "helperReward", "preferredShop"],
  2: ["campusHandoverLocation", "deadline", "paymentMethod", "receiptRequired"],
  3: [],
};

const CAMPUS_SPOTS = [
  "Central Library Entrance",
  "Main Gate Security Cabin",
  "College Canteen",
  "Boys Hostel 1 Gate",
  "Girls Hostel Gate",
  "Admin Building Porch",
];

export default function CreateRequestPage() {
  const navigate = useNavigate();
  const { data: categories, isLoading: categoriesLoading } = useCategories();
  const createMutation = useCreateRequest();
  const [step, setStep] = useState(0);
  const [checkoutRequestId, setCheckoutRequestId] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    trigger,
    watch,
    setValue,
    clearErrors,
    setError,
    formState: { errors },
  } = useForm<CreateRequestFormValues>({
    resolver: zodResolver(createRequestSchema),
    mode: "onChange",
    defaultValues: {
      categoryId: undefined,
      title: "",
      description: "",
      brandModel: "",
      preferredShop: "",
      campusHandoverLocation: "",
      deadline: "",
      helperReward: 0,
      paymentMethod: "ONLINE_ESCROW",
      receiptRequired: true,
    },
  });

  const values = watch();

  const goNext = async () => {
    const fields = STEP_FIELDS[step];
    const valid = fields.length === 0 || (await trigger(fields));
    if (valid) {
      setStep((s) => Math.min(s + 1, STEPS.length - 1));
    }
  };

  const goBack = () => setStep((s) => Math.max(s - 1, 0));

  const onSubmit = (formValues: CreateRequestFormValues) => {
    const deadlineIso = new Date(formValues.deadline).toISOString();

    createMutation.mutate(
      {
        categoryId: formValues.categoryId,
        title: formValues.title.trim(),
        description: formValues.description.trim(),
        brandModel: formValues.brandModel || undefined,
        maxItemBudget: formValues.maxItemBudget,
        helperReward: formValues.helperReward,
        preferredShop: formValues.preferredShop || undefined,
        campusHandoverLocation: formValues.campusHandoverLocation.trim(),
        deadline: deadlineIso,
        paymentMethod: formValues.paymentMethod,
        receiptRequired: formValues.receiptRequired,
      },
      {
        onSuccess: (created) => {
          if (created.paymentMethod === "CASH_ON_HANDOVER") {
            toast("success", "Request published directly to the active feed! (Pay in person at handover)");
            navigate(`/requests/${created.id}`);
          } else {
            toast("info", "Request created — complete payment to hold funds in escrow and publish.");
            setCheckoutRequestId(created.id);
          }
        },
        onError: (error) => {
          const fieldErrs = extractFieldErrors(error);
          if (fieldErrs) {
            Object.entries(fieldErrs).forEach(([field, message]) => {
              setError(field as keyof CreateRequestFormValues, { message });
            });
          }
          toast("error", extractErrorMessage(error));
        },
      }
    );
  };

  const selectedCategory = categories?.find((c) => c.id === values.categoryId);

  return (
    <div className="mx-auto max-w-2xl px-4 py-10">
      <h1 className="text-2xl font-semibold text-gray-900">Create a Request</h1>
      <p className="mt-1 text-sm text-gray-600">
        Specify what you need from the city, choose your payment mode, and reward your fellow student helper.
      </p>

      <Stepper currentStep={step} />

      <form onSubmit={handleSubmit(onSubmit)} className="mt-8" noValidate>
        {step === 0 && (
          <fieldset>
            <legend className="text-lg font-semibold text-gray-900">Choose a category</legend>
            <p className="mt-1 text-sm text-gray-500">Pick the best match for the item you need.</p>

            {categoriesLoading ? (
              <div className="mt-6 flex justify-center py-8">
                <div className="h-8 w-8 animate-spin rounded-full border-2 border-brand-200 border-t-brand-600" />
              </div>
            ) : (
              <div className="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-3">
                {categories?.map((category) => {
                  const selected = values.categoryId === category.id;
                  return (
                    <button
                      key={category.id}
                      type="button"
                      onClick={() => {
                        setValue("categoryId", category.id, {
                          shouldValidate: true,
                          shouldDirty: true,
                          shouldTouch: true,
                        });
                        clearErrors("categoryId");
                        // If food/snacks or stationery, suggest receipt optional by default
                        if (
                          category.name.toLowerCase().includes("food") ||
                          category.name.toLowerCase().includes("snack") ||
                          category.name.toLowerCase().includes("stationery")
                        ) {
                          setValue("receiptRequired", false);
                        }
                      }}
                      className={`flex items-center justify-between rounded-xl border p-3.5 text-left transition-all ${
                        selected
                          ? "border-brand-600 bg-brand-50 text-brand-900 ring-2 ring-brand-500/20 font-semibold shadow-xs"
                          : "border-gray-200 bg-white text-gray-700 hover:border-brand-300 hover:bg-gray-50"
                      }`}
                    >
                      <span className="text-sm">{category.name}</span>
                      {selected && (
                        <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-brand-600 text-[10px] font-bold text-white shadow-xs">
                          ✓
                        </span>
                      )}
                    </button>
                  );
                })}
              </div>
            )}
            {errors.categoryId && <p className="mt-2 text-sm text-danger-600">{errors.categoryId.message}</p>}
          </fieldset>
        )}

        {step === 1 && (
          <div className="space-y-4">
            <h2 className="text-lg font-semibold text-gray-900">Item specs & budget</h2>

            <Field label="Title" error={errors.title?.message}>
              <input
                type="text"
                placeholder="e.g. Samosas from City Sweet Home, or Arduino Uno kit"
                className={inputClasses(Boolean(errors.title))}
                {...register("title")}
              />
            </Field>

            <Field label="Description" error={errors.description?.message}>
              <textarea
                rows={4}
                placeholder="Any specifics — quantity, color, spicy/normal, acceptable substitutions..."
                className={inputClasses(Boolean(errors.description))}
                {...register("description")}
              />
            </Field>

            <Field label="Brand / model (optional)" error={errors.brandModel?.message}>
              <input type="text" className={inputClasses(Boolean(errors.brandModel))} {...register("brandModel")} />
            </Field>

            <div className="grid grid-cols-2 gap-4">
              <Field label="Max item budget (₹)" error={errors.maxItemBudget?.message}>
                <input
                  type="number"
                  min={1}
                  step="0.01"
                  className={inputClasses(Boolean(errors.maxItemBudget))}
                  {...register("maxItemBudget", { valueAsNumber: true })}
                />
              </Field>
              <Field label="Helper reward (₹)" error={errors.helperReward?.message}>
                <input
                  type="number"
                  min={0}
                  step="0.01"
                  className={inputClasses(Boolean(errors.helperReward))}
                  {...register("helperReward", { valueAsNumber: true })}
                />
              </Field>
            </div>

            <Field label="Preferred shop (optional)" error={errors.preferredShop?.message}>
              <input
                type="text"
                placeholder="e.g. City Market, Station Road, or specific shop"
                className={inputClasses(Boolean(errors.preferredShop))}
                {...register("preferredShop")}
              />
            </Field>
          </div>
        )}

        {step === 2 && (
          <div className="space-y-6">
            <div>
              <h2 className="text-lg font-semibold text-gray-900">Campus handover spot & deadline</h2>
              <p className="text-xs text-gray-500">Pick a safe meeting point and when you need it delivered.</p>
            </div>

            <Field label="Campus handover location" error={errors.campusHandoverLocation?.message}>
              <input
                type="text"
                placeholder="e.g. Central Library Entrance, Main Gate"
                className={inputClasses(Boolean(errors.campusHandoverLocation))}
                {...register("campusHandoverLocation")}
              />
              <div className="mt-2 flex flex-wrap gap-1.5">
                <span className="text-[11px] text-gray-400 self-center mr-1">Quick pick:</span>
                {CAMPUS_SPOTS.map((spot) => (
                  <button
                    key={spot}
                    type="button"
                    onClick={() => setValue("campusHandoverLocation", spot, { shouldValidate: true })}
                    className="rounded-lg border border-gray-200 bg-gray-50 px-2 py-1 text-[11px] font-medium text-gray-600 hover:border-brand-500 hover:bg-brand-50 hover:text-brand-700"
                  >
                    {spot}
                  </button>
                ))}
              </div>
            </Field>

            <Field label="Deadline" error={errors.deadline?.message}>
              <input
                type="datetime-local"
                className={inputClasses(Boolean(errors.deadline))}
                {...register("deadline")}
              />
            </Field>

            {/* Payment Method Selector (Escrow vs Cash on Handover) */}
            <div className="rounded-xl border border-indigo-100 bg-indigo-50/30 p-4">
              <label className="block text-sm font-semibold text-gray-900">💳 Payment Mode</label>
              <p className="text-xs text-gray-500">Choose how the helper gets paid.</p>

              <div className="mt-3 grid grid-cols-1 gap-3 sm:grid-cols-2">
                <label
                  className={`cursor-pointer rounded-xl border p-3 transition ${
                    values.paymentMethod === "ONLINE_ESCROW"
                      ? "border-indigo-600 bg-indigo-50/80 ring-2 ring-indigo-500"
                      : "border-gray-200 bg-white hover:border-gray-300"
                  }`}
                >
                  <div className="flex items-start gap-2">
                    <input
                      type="radio"
                      value="ONLINE_ESCROW"
                      className="mt-0.5 text-indigo-600 focus:ring-indigo-500"
                      {...register("paymentMethod")}
                    />
                    <div>
                      <div className="flex items-center gap-1 font-semibold text-xs text-indigo-950">
                        <span>🔒 Online Escrow</span>
                        <span className="rounded bg-indigo-200/60 px-1 py-0.2 text-[10px] text-indigo-800">
                          Recommended
                        </span>
                      </div>
                      <p className="mt-1 text-[11px] leading-relaxed text-gray-600">
                        Prepaid online. Held securely in escrow until you verify delivery with OTP.
                      </p>
                    </div>
                  </div>
                </label>

                <label
                  className={`cursor-pointer rounded-xl border p-3 transition ${
                    values.paymentMethod === "CASH_ON_HANDOVER"
                      ? "border-emerald-600 bg-emerald-50/80 ring-2 ring-emerald-500"
                      : "border-gray-200 bg-white hover:border-gray-300"
                  }`}
                >
                  <div className="flex items-start gap-2">
                    <input
                      type="radio"
                      value="CASH_ON_HANDOVER"
                      className="mt-0.5 text-emerald-600 focus:ring-emerald-500"
                      {...register("paymentMethod")}
                    />
                    <div>
                      <div className="flex items-center gap-1 font-semibold text-xs text-emerald-950">
                        <span>🤝 Pay on Handover</span>
                        <span className="rounded bg-emerald-200/60 px-1 py-0.2 text-[10px] text-emerald-800">
                          Zero Fees
                        </span>
                      </div>
                      <p className="mt-1 text-[11px] leading-relaxed text-gray-600">
                        Pay in cash or direct UPI (GPay/PhonePe) directly to the helper when you meet.
                      </p>
                    </div>
                  </div>
                </label>
              </div>
            </div>

            {/* Receipt / Bill Requirement Choice */}
            <div className="rounded-xl border border-gray-200 bg-white p-4">
              <label className="block text-sm font-semibold text-gray-900">🧾 Shop Bill / Receipt Requirement</label>
              <p className="text-xs text-gray-500">
                Street food, canteen items, or small stationery usually do not have printed receipts.
              </p>

              <div className="mt-3 flex flex-col gap-2.5 sm:flex-row">
                <label
                  className={`flex flex-1 cursor-pointer items-start gap-2 rounded-xl border p-3 transition ${
                    !values.receiptRequired
                      ? "border-amber-500 bg-amber-50/60 ring-2 ring-amber-400"
                      : "border-gray-200 hover:border-gray-300"
                  }`}
                >
                  <input
                    type="radio"
                    name="receiptRequiredRadio"
                    checked={values.receiptRequired === false}
                    onChange={() => setValue("receiptRequired", false)}
                    className="mt-0.5 text-amber-600 focus:ring-amber-500"
                  />
                  <div>
                    <span className="font-semibold text-xs text-amber-950">⚡ Receipt Optional (Skip Bill)</span>
                    <p className="mt-0.5 text-[11px] text-gray-600">
                      Best for samosas, snacks, tea, pens, and street vendors where bills are unavailable.
                    </p>
                  </div>
                </label>

                <label
                  className={`flex flex-1 cursor-pointer items-start gap-2 rounded-xl border p-3 transition ${
                    values.receiptRequired === true
                      ? "border-brand-600 bg-brand-50/60 ring-2 ring-brand-500"
                      : "border-gray-200 hover:border-gray-300"
                  }`}
                >
                  <input
                    type="radio"
                    name="receiptRequiredRadio"
                    checked={values.receiptRequired === true}
                    onChange={() => setValue("receiptRequired", true)}
                    className="mt-0.5 text-brand-600 focus:ring-brand-500"
                  />
                  <div>
                    <span className="font-semibold text-xs text-brand-950">🧾 Bill Photo Mandatory</span>
                    <p className="mt-0.5 text-[11px] text-gray-600">
                      Helper must upload a photo of the shop receipt (ideal for electronics, books, medicines).
                    </p>
                  </div>
                </label>
              </div>
            </div>
          </div>
        )}

        {step === 3 && (
          <div>
            <h2 className="text-lg font-semibold text-gray-900">Review & submit</h2>
            <dl className="mt-4 divide-y divide-gray-100 rounded-xl border border-gray-100">
              <ReviewRow label="Category" value={selectedCategory?.name ?? "—"} />
              <ReviewRow label="Title" value={values.title} />
              <ReviewRow label="Description" value={values.description} />
              {values.brandModel && <ReviewRow label="Brand / model" value={values.brandModel} />}
              <ReviewRow label="Max item budget" value={formatCurrency(values.maxItemBudget)} />
              <ReviewRow label="Helper reward" value={formatCurrency(values.helperReward)} />
              <ReviewRow
                label="Total"
                value={formatCurrency((values.maxItemBudget || 0) + (values.helperReward || 0))}
              />
              <ReviewRow
                label="Payment Mode"
                value={
                  values.paymentMethod === "ONLINE_ESCROW"
                    ? "🔒 Online Escrow (Prepaid hold)"
                    : "🤝 Pay on Handover (Cash / Direct UPI in person)"
                }
              />
              <ReviewRow
                label="Receipt Requirement"
                value={values.receiptRequired ? "🧾 Bill photo mandatory" : "⚡ Optional (No bill required)"}
              />
              {values.preferredShop && <ReviewRow label="Preferred shop" value={values.preferredShop} />}
              <ReviewRow label="Handover location" value={values.campusHandoverLocation} />
              <ReviewRow label="Deadline" value={formatDeadline(values.deadline)} />
            </dl>

            {createMutation.isError && (
              <p className="mt-4 rounded-lg bg-danger-500/10 px-3 py-2 text-sm text-danger-600">
                {extractErrorMessage(createMutation.error)}
              </p>
            )}
          </div>
        )}

        <div className="mt-8 flex justify-between border-t border-gray-100 pt-5">
          <button
            type="button"
            onClick={goBack}
            disabled={step === 0}
            className="rounded-xl border border-gray-300 px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 disabled:cursor-not-allowed disabled:opacity-50"
          >
            Back
          </button>

          {step < STEPS.length - 1 ? (
            <button
              type="button"
              onClick={goNext}
              className="rounded-xl bg-brand-600 px-5 py-2 text-sm font-semibold text-white hover:bg-brand-700"
            >
              Next
            </button>
          ) : (
            <button
              type="submit"
              disabled={createMutation.isPending}
              className="rounded-xl bg-brand-600 px-5 py-2 text-sm font-semibold text-white hover:bg-brand-700 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {createMutation.isPending
                ? "Submitting..."
                : values.paymentMethod === "CASH_ON_HANDOVER"
                ? "Publish Request directly (Pay in Person) →"
                : "Submit & Proceed to Checkout →"}
            </button>
          )}
        </div>
      </form>

      {checkoutRequestId && (
        <CheckoutModal
          open={Boolean(checkoutRequestId)}
          requestId={checkoutRequestId}
          onClose={() => setCheckoutRequestId(null)}
          onPaid={() => {
            const id = checkoutRequestId;
            setCheckoutRequestId(null);
            navigate(`/requests/${id}`);
          }}
        />
      )}
    </div>
  );
}

function Stepper({ currentStep }: { currentStep: number }) {
  return (
    <ol className="mt-6 flex items-center gap-2">
      {STEPS.map((label, index) => (
        <li key={label} className="flex flex-1 items-center gap-2">
          <div
            className={`flex h-7 w-7 shrink-0 items-center justify-center rounded-full text-xs font-semibold ${
              index <= currentStep ? "bg-brand-600 text-white" : "bg-gray-200 text-gray-500"
            }`}
          >
            {index + 1}
          </div>
          <span
            className={`hidden text-xs font-medium sm:block ${
              index <= currentStep ? "text-gray-900" : "text-gray-400"
            }`}
          >
            {label}
          </span>
          {index < STEPS.length - 1 && <div className="h-px flex-1 bg-gray-200" />}
        </li>
      ))}
    </ol>
  );
}

function Field({
  label,
  error,
  children,
}: {
  label: string;
  error?: string;
  children: ReactNode;
}) {
  return (
    <div>
      <label className="block text-sm font-medium text-gray-700">{label}</label>
      <div className="mt-1">{children}</div>
      {error && <p className="mt-1 text-sm text-danger-600">{error}</p>}
    </div>
  );
}

function ReviewRow({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex justify-between px-4 py-2.5 text-sm">
      <dt className="text-gray-500">{label}</dt>
      <dd className="font-medium text-gray-900">{value}</dd>
    </div>
  );
}

function formatCurrency(amount: number | undefined): string {
  if (amount === undefined || isNaN(amount)) return "₹0.00";
  return `₹${amount.toFixed(2)}`;
}

function formatDeadline(iso: string | undefined): string {
  if (!iso) return "—";
  const date = new Date(iso);
  if (isNaN(date.getTime())) return "—";
  return date.toLocaleString();
}

function inputClasses(hasError: boolean): string {
  return `block w-full rounded-xl border px-3 py-2 text-sm shadow-sm focus:outline-none focus:ring-2 ${
    hasError ? "border-danger-500 focus:ring-danger-500" : "border-gray-300 focus:ring-brand-500"
  }`;
}
