import { useState } from "react";
import { Link } from "react-router-dom";
import { useMyTasksAsHelper, useMyTasksAsRequester } from "@/hooks/useTasks";
import StatusBadge from "@/components/request/StatusBadge";
import FullPageSpinner from "@/components/ui/FullPageSpinner";
import type { TaskProgress, TaskViewerRole } from "@/types/task";

export default function MyTasksPage() {
  const [tab, setTab] = useState<TaskViewerRole>("REQUESTER");
  const requesterTasks = useMyTasksAsRequester();
  const helperTasks = useMyTasksAsHelper();

  const activeQuery = tab === "REQUESTER" ? requesterTasks : helperTasks;

  return (
    <div className="mx-auto max-w-4xl px-4 py-8">
      <h1 className="text-2xl font-semibold text-gray-900">My Tasks</h1>
      <p className="mt-1 text-sm text-gray-500">Track your requests and the errands you're helping with.</p>

      <div className="mt-6 inline-flex rounded-xl border border-gray-200 bg-white p-1">
        <TabButton active={tab === "REQUESTER"} onClick={() => setTab("REQUESTER")}>
          As Requester
        </TabButton>
        <TabButton active={tab === "HELPER"} onClick={() => setTab("HELPER")}>
          As Helper
        </TabButton>
      </div>

      <div className="mt-6">
        {activeQuery.isLoading ? (
          <FullPageSpinner />
        ) : activeQuery.data && activeQuery.data.length > 0 ? (
          <div className="space-y-4">
            {activeQuery.data.map((task) => (
              <TaskCard key={task.requestId} task={task} viewerRole={tab} />
            ))}
          </div>
        ) : (
          <div className="mt-12 text-center text-gray-500">
            <p className="text-lg font-medium">
              {tab === "REQUESTER" ? "You haven't made any requests yet." : "You haven't accepted any tasks yet."}
            </p>
            <Link
              to={tab === "REQUESTER" ? "/requests/new" : "/"}
              className="mt-3 inline-block rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700"
            >
              {tab === "REQUESTER" ? "Create a request" : "Browse the marketplace"}
            </Link>
          </div>
        )}
      </div>
    </div>
  );
}

function TabButton({
  active,
  onClick,
  children,
}: {
  active: boolean;
  onClick: () => void;
  children: string;
}) {
  return (
    <button
      onClick={onClick}
      className={`rounded-lg px-4 py-2 text-sm font-medium transition ${
        active ? "bg-brand-600 text-white shadow-sm" : "text-gray-600 hover:text-gray-900"
      }`}
    >
      {children}
    </button>
  );
}

function TaskCard({ task, viewerRole }: { task: TaskProgress; viewerRole: TaskViewerRole }) {
  const amount = `${task.currency} ${task.totalAmount.toFixed(2)}`;

  return (
    <Link
      to={`/requests/${task.requestId}`}
      className="block rounded-2xl bg-white p-5 shadow-card transition hover:shadow-lg"
    >
      <div className="flex items-start justify-between gap-3">
        <div>
          <h3 className="text-base font-semibold text-gray-900">{task.title}</h3>
          <p className="mt-1 flex items-center gap-1 text-sm text-gray-500">
            <span aria-hidden>📍</span> {task.campusHandoverLocation}
          </p>
        </div>
        <StatusBadge status={task.status} />
      </div>

      <div className="mt-4 rounded-xl bg-brand-50 px-4 py-3 text-sm text-brand-800">
        {viewerRole === "REQUESTER" ? (
          <>🔒 {amount} Protected in Escrow</>
        ) : (
          <>💰 Guaranteed Payout on Handover: {amount} (item cost reimbursement + reward)</>
        )}
      </div>

      <MiniProgress status={task.status} />

      <div className="mt-4 flex items-center justify-between text-xs text-gray-500">
        <span>
          {viewerRole === "REQUESTER"
            ? task.helperName
              ? `Helper: ${task.helperName}`
              : "No helper assigned yet"
            : `Requester: ${task.requesterName}`}
        </span>
        {task.deadline && <span>Due {formatDeadline(task.deadline)}</span>}
      </div>
    </Link>
  );
}

const STEPS: TaskProgress["status"][] = [
  "OPEN",
  "ACCEPTED",
  "PURCHASED",
  "IN_TRANSIT",
  "READY_FOR_HANDOVER",
  "COMPLETED",
];

function MiniProgress({ status }: { status: TaskProgress["status"] }) {
  if (status === "PENDING_PAYMENT" || status === "CANCELLED" || status === "DISPUTED" || status === "EXPIRED") {
    return null;
  }

  const currentIndex = STEPS.indexOf(status);

  return (
    <div className="mt-3 flex gap-1">
      {STEPS.map((step, index) => (
        <div
          key={step}
          className={`h-1.5 flex-1 rounded-full ${index <= currentIndex ? "bg-brand-600" : "bg-gray-200"}`}
        />
      ))}
    </div>
  );
}

function formatDeadline(iso: string): string {
  return new Date(iso).toLocaleString(undefined, { month: "short", day: "numeric", hour: "numeric", minute: "2-digit" });
}
