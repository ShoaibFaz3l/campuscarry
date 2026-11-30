import { useEffect, useRef, useState } from "react";
import { useChatMessages, useSendMessage } from "@/hooks/useChat";
import { useCurrentUser } from "@/hooks/useAuth";
import { extractErrorMessage } from "@/lib/errors";
import { toast } from "@/store/toastStore";
import type { ChatMessage } from "@/types/chat";

interface Props {
  requestId: string;
}

export default function TaskChatBox({ requestId }: Props) {
  const currentUser = useCurrentUser();
  const { data: messages, isLoading } = useChatMessages(requestId);
  const sendMutation = useSendMessage(requestId);
  const [draft, setDraft] = useState("");
  const bottomRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages?.length]);

  const handleSend = () => {
    if (!draft.trim()) return;
    sendMutation.mutate(
      { content: draft.trim() },
      {
        onSuccess: () => setDraft(""),
        onError: (error) => toast("error", extractErrorMessage(error)),
      }
    );
  };

  return (
    <section className="mt-4 flex h-96 flex-col rounded-2xl bg-white shadow-card">
      <div className="border-b border-gray-100 px-5 py-3">
        <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">Chat</h2>
      </div>

      <div className="flex-1 space-y-2 overflow-y-auto px-4 py-3">
        {isLoading ? (
          <p className="text-center text-sm text-gray-400">Loading messages...</p>
        ) : messages && messages.length > 0 ? (
          messages.map((message) => (
            <MessageBubble key={message.id} message={message} isOwn={message.senderId === currentUser?.id} />
          ))
        ) : (
          <p className="text-center text-sm text-gray-400">No messages yet — say hello!</p>
        )}
        <div ref={bottomRef} />
      </div>

      <div className="flex gap-2 border-t border-gray-100 p-3">
        <input
          type="text"
          value={draft}
          onChange={(e) => setDraft(e.target.value)}
          onKeyDown={(e) => {
            if (e.key === "Enter") handleSend();
          }}
          placeholder="Type a message..."
          className="flex-1 rounded-xl border border-gray-300 px-3 py-2 text-sm shadow-sm focus:outline-none focus:ring-2 focus:ring-brand-500"
        />
        <button
          onClick={handleSend}
          disabled={sendMutation.isPending || !draft.trim()}
          className="rounded-xl bg-brand-600 px-4 py-2 text-sm font-semibold text-white hover:bg-brand-700 disabled:cursor-not-allowed disabled:opacity-60"
        >
          Send
        </button>
      </div>
    </section>
  );
}

function MessageBubble({ message, isOwn }: { message: ChatMessage; isOwn: boolean }) {
  if (message.messageType === "SYSTEM") {
    return (
      <div className="flex justify-center">
        <span className="rounded-full bg-gray-100 px-3 py-1 text-xs text-gray-500">{message.content}</span>
      </div>
    );
  }

  return (
    <div className={`flex ${isOwn ? "justify-end" : "justify-start"}`}>
      <div
        className={`max-w-[75%] rounded-2xl px-3 py-2 text-sm ${
          isOwn ? "bg-brand-600 text-white" : "bg-gray-100 text-gray-800"
        }`}
      >
        {!isOwn && <p className="mb-0.5 text-xs font-semibold opacity-70">{message.senderName}</p>}
        {message.attachmentUrl && (
          <img
            src={message.attachmentUrl}
            alt="Attachment"
            className="mb-1 max-h-48 rounded-lg object-cover"
          />
        )}
        {message.content && <p className="whitespace-pre-wrap">{message.content}</p>}
        <p className={`mt-1 text-[10px] ${isOwn ? "text-white/70" : "text-gray-400"}`}>
          {formatTime(message.createdAt)}
        </p>
      </div>
    </div>
  );
}

function formatTime(iso: string): string {
  return new Date(iso).toLocaleTimeString(undefined, { hour: "numeric", minute: "2-digit" });
}
