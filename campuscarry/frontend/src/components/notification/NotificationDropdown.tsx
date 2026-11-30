import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { useMarkAllAsRead, useMarkAsRead, useNotifications, useUnreadCount } from "@/hooks/useNotifications";
import type { AppNotification } from "@/types/notification";

export default function NotificationDropdown() {
  const [open, setOpen] = useState(false);
  const containerRef = useRef<HTMLDivElement>(null);
  const { data: unreadCount } = useUnreadCount();
  const { data: page } = useNotifications();
  const markAsRead = useMarkAsRead();
  const markAllAsRead = useMarkAllAsRead();

  useEffect(() => {
    function handleClickOutside(event: MouseEvent) {
      if (containerRef.current && !containerRef.current.contains(event.target as Node)) {
        setOpen(false);
      }
    }
    document.addEventListener("mousedown", handleClickOutside);
    return () => document.removeEventListener("mousedown", handleClickOutside);
  }, []);

  const notifications = page?.content ?? [];
  const count = unreadCount ?? 0;

  return (
    <div className="relative" ref={containerRef}>
      <button
        onClick={() => setOpen((o) => !o)}
        className="relative flex h-10 w-10 items-center justify-center rounded-lg text-gray-600 hover:bg-gray-100"
        aria-label="Notifications"
      >
        <span aria-hidden className="text-lg">
          🔔
        </span>
        {count > 0 && (
          <span className="absolute -right-0.5 -top-0.5 flex h-4 min-w-4 items-center justify-center rounded-full bg-danger-600 px-1 text-[10px] font-bold text-white">
            {count > 9 ? "9+" : count}
          </span>
        )}
      </button>

      {open && (
        <div className="absolute right-0 z-50 mt-2 w-80 rounded-xl border border-gray-200 bg-white shadow-xl">
          <div className="flex items-center justify-between border-b border-gray-100 px-4 py-3">
            <h3 className="text-sm font-semibold text-gray-900">Notifications</h3>
            {count > 0 && (
              <button
                onClick={() => markAllAsRead.mutate()}
                className="text-xs font-medium text-brand-600 hover:text-brand-700"
              >
                Mark all read
              </button>
            )}
          </div>

          <div className="max-h-96 overflow-y-auto">
            {notifications.length === 0 ? (
              <p className="px-4 py-6 text-center text-sm text-gray-400">You're all caught up.</p>
            ) : (
              notifications.map((n) => (
                <NotificationRow key={n.id} notification={n} onRead={() => markAsRead.mutate(n.id)} />
              ))
            )}
          </div>
        </div>
      )}
    </div>
  );
}

function NotificationRow({ notification, onRead }: { notification: AppNotification; onRead: () => void }) {
  const body = (
    <div
      className={`border-b border-gray-50 px-4 py-3 transition hover:bg-gray-50 ${
        notification.read ? "" : "bg-brand-50/40"
      }`}
      onClick={() => {
        if (!notification.read) onRead();
      }}
    >
      <div className="flex items-start justify-between gap-2">
        <p className="text-sm font-medium text-gray-900">{notification.title}</p>
        {!notification.read && <span className="mt-1 h-2 w-2 shrink-0 rounded-full bg-brand-600" />}
      </div>
      <p className="mt-0.5 text-xs text-gray-500">{notification.message}</p>
      <p className="mt-1 text-[10px] text-gray-400">{formatTime(notification.createdAt)}</p>
    </div>
  );

  if (notification.relatedEntityType === "REQUEST" && notification.relatedEntityId) {
    return (
      <Link to={`/requests/${notification.relatedEntityId}`} className="block cursor-pointer">
        {body}
      </Link>
    );
  }
  return <div className="cursor-pointer">{body}</div>;
}

function formatTime(iso: string): string {
  return new Date(iso).toLocaleString(undefined, { month: "short", day: "numeric", hour: "numeric", minute: "2-digit" });
}
