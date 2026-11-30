import { useEffect, useState } from "react";
import { useCheckout, useSimulatePayment, useVerifyRazorpayPayment } from "@/hooks/usePayments";
import { useCurrentUser } from "@/hooks/useAuth";
import { extractErrorMessage } from "@/lib/errors";
import { toast } from "@/store/toastStore";
import type { CheckoutOrder } from "@/types/payment";

interface Props {
  open: boolean;
  requestId: string;
  onClose: () => void;
  onPaid: () => void;
}

export default function CheckoutModal({ open, requestId, onClose, onPaid }: Props) {
  const user = useCurrentUser();
  const checkoutMutation = useCheckout(requestId);
  const verifyRazorpayMutation = useVerifyRazorpayPayment(requestId);
  const simulateMutation = useSimulatePayment(requestId);
  
  const [order, setOrder] = useState<CheckoutOrder | null>(null);
  const [outcomeInFlight, setOutcomeInFlight] = useState<"SUCCESS" | "FAILURE" | null>(null);
  const [isRazorpayLoading, setIsRazorpayLoading] = useState(false);

  useEffect(() => {
    if (!open) {
      setOrder(null);
      return;
    }
    checkoutMutation.mutate(undefined, {
      onSuccess: (data) => setOrder(data),
      onError: (error) => toast("error", extractErrorMessage(error)),
    });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, requestId]);

  // Load Razorpay Checkout JS dynamically
  useEffect(() => {
    if (document.getElementById("razorpay-checkout-script")) return;
    const script = document.createElement("script");
    script.id = "razorpay-checkout-script";
    script.src = "https://checkout.razorpay.com/v1/checkout.js";
    script.async = true;
    document.body.appendChild(script);
  }, []);

  if (!open) {
    return null;
  }

  const handleRazorpayPay = () => {
    if (!order) return;
    if (!order.razorpayKeyId) {
      toast("error", "Razorpay Key ID is not configured on the server.");
      return;
    }

    setIsRazorpayLoading(true);

    const options = {
      key: order.razorpayKeyId,
      amount: order.amountInPaise,
      currency: order.currency || "INR",
      name: "CampusCarry Escrow",
      description: `Marketplace Request Checkout`,
      order_id: order.gatewayOrderId,
      handler: function (response: {
        razorpay_payment_id: string;
        razorpay_order_id: string;
        razorpay_signature: string;
      }) {
        setIsRazorpayLoading(false);
        verifyRazorpayMutation.mutate(
          {
            requestId,
            transactionId: order.transactionId,
            razorpayOrderId: response.razorpay_order_id,
            razorpayPaymentId: response.razorpay_payment_id,
            razorpaySignature: response.razorpay_signature,
          },
          {
            onSuccess: (txn) => {
              toast("success", `Razorpay Payment Verified (${txn.gatewayPaymentId}). Funds held in Escrow.`);
              onPaid();
            },
            onError: (err) => {
              toast("error", extractErrorMessage(err));
            },
          }
        );
      },
      prefill: {
        name: user?.fullName || "",
        email: user?.email || "",
      },
      theme: {
        color: "#4f46e5",
      },
      modal: {
        ondismiss: function () {
          setIsRazorpayLoading(false);
          toast("info", "Razorpay payment popup closed.");
        },
      },
    };

    if (!(window as any).Razorpay) {
      setIsRazorpayLoading(false);
      toast("error", "Razorpay SDK failed to load. Check your internet connection.");
      return;
    }

    const rzp = new (window as any).Razorpay(options);
    rzp.on("payment.failed", function (response: any) {
      setIsRazorpayLoading(false);
      toast("error", `Payment failed: ${response.error?.description || "Transaction failed"}`);
    });
    rzp.open();
  };

  const handleSimulate = (outcome: "SUCCESS" | "FAILURE") => {
    if (!order) return;
    setOutcomeInFlight(outcome);
    simulateMutation.mutate(
      { transactionId: order.transactionId, outcome },
      {
        onSuccess: (txn) => {
          setOutcomeInFlight(null);
          if (txn.escrowStatus === "HELD_IN_ESCROW") {
            toast("success", "Payment confirmed — your money is now held safely in escrow.");
            onPaid();
          } else {
            toast("error", "Simulated payment failed. You can try checkout again.");
          }
        },
        onError: (error) => {
          setOutcomeInFlight(null);
          toast("error", extractErrorMessage(error));
        },
      }
    );
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div className="absolute inset-0 bg-black/40" onClick={onClose} />
      <div className="relative w-full max-w-md rounded-2xl bg-white p-6 shadow-xl">
        <div className="flex items-start justify-between">
          <div>
            <h2 className="text-lg font-semibold text-gray-900">Confirm & Pay</h2>
            <p className="text-xs text-gray-500">Prepay request into CampusCarry Escrow</p>
          </div>
          <button onClick={onClose} className="text-gray-400 hover:text-gray-600" aria-label="Close checkout">
            ✕
          </button>
        </div>

        <div className="mt-4 rounded-xl bg-brand-50 px-4 py-3 text-sm text-brand-800">
          🔒 Your money is safe in CampusCarry Escrow until you verify delivery with OTP.
        </div>

        {checkoutMutation.isPending && !order ? (
          <div className="mt-8 flex justify-center py-6">
            <div className="h-8 w-8 animate-spin rounded-full border-2 border-brand-200 border-t-brand-600" />
          </div>
        ) : order ? (
          <>
            <dl className="mt-5 divide-y divide-gray-100 rounded-xl border border-gray-100">
              <Row label="Item cost" value={formatMoney(order.currency, order.itemAmount)} />
              <Row label="Helper reward" value={formatMoney(order.currency, order.rewardAmount)} />
              <Row
                label="Total to pay"
                value={formatMoney(order.currency, order.totalAmount)}
                emphasize
              />
            </dl>

            <div className="mt-4 rounded-lg bg-gray-50 p-3 text-xs text-gray-600">
              <div className="flex justify-between">
                <span>Order Ref:</span>
                <span className="font-mono font-medium text-gray-900">{order.gatewayOrderId}</span>
              </div>
              <div className="mt-1 flex justify-between">
                <span>Gateway Provider:</span>
                <span className="font-semibold text-brand-700">
                  {order.isRazorpayEnabled ? "Razorpay (Test Mode)" : "Sandbox Simulator"}
                </span>
              </div>
            </div>

            {order.isRazorpayEnabled ? (
              <div className="mt-6 space-y-3">
                <button
                  onClick={handleRazorpayPay}
                  disabled={isRazorpayLoading || verifyRazorpayMutation.isPending}
                  className="flex w-full items-center justify-center gap-2 rounded-xl bg-indigo-600 px-4 py-3 text-sm font-bold text-white shadow-md transition hover:bg-indigo-700 disabled:opacity-60"
                >
                  {isRazorpayLoading || verifyRazorpayMutation.isPending ? (
                    <>
                      <div className="h-4 w-4 animate-spin rounded-full border-2 border-white border-t-transparent" />
                      <span>Verifying Payment...</span>
                    </>
                  ) : (
                    <>
                      <span>Pay with Razorpay (Test Mode)</span>
                      <span>→</span>
                    </>
                  )}
                </button>
                <p className="text-center text-[11px] text-gray-500">
                  Opens official Razorpay Test Checkout popup. Uses Test UPI / Card.
                </p>
              </div>
            ) : (
              <div className="mt-6">
                <p className="mb-2 text-xs font-medium text-gray-600">
                  Razorpay credentials not detected on server. Use Sandbox simulator:
                </p>
                <div className="grid grid-cols-2 gap-3">
                  <button
                    onClick={() => handleSimulate("SUCCESS")}
                    disabled={simulateMutation.isPending}
                    className="rounded-xl bg-success-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-success-500 disabled:opacity-60"
                  >
                    {outcomeInFlight === "SUCCESS" ? "Processing..." : "Simulate Success"}
                  </button>
                  <button
                    onClick={() => handleSimulate("FAILURE")}
                    disabled={simulateMutation.isPending}
                    className="rounded-xl bg-danger-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-danger-500 disabled:opacity-60"
                  >
                    {outcomeInFlight === "FAILURE" ? "Processing..." : "Simulate Fail"}
                  </button>
                </div>
              </div>
            )}
          </>
        ) : (
          <p className="mt-6 text-sm text-danger-600">
            {extractErrorMessage(checkoutMutation.error)}
          </p>
        )}
      </div>
    </div>
  );
}

function Row({ label, value, emphasize }: { label: string; value: string; emphasize?: boolean }) {
  return (
    <div className="flex justify-between px-4 py-3 text-sm">
      <dt className={emphasize ? "font-semibold text-gray-900" : "text-gray-500"}>{label}</dt>
      <dd className={emphasize ? "font-bold text-brand-700" : "font-medium text-gray-900"}>{value}</dd>
    </div>
  );
}

function formatMoney(currency: string, amount: number): string {
  return `${currency || "INR"} ${amount.toFixed(2)}`;
}
