import { AxiosError } from "axios";

interface ProblemDetailBody {
  title?: string;
  detail?: string;
  errorCode?: string;
  fieldErrors?: Record<string, string>;
}

/**
 * Extracts a user-facing message from an error thrown by the API client.
 * Backend errors follow RFC 7807 (`application/problem+json`) — see
 * GlobalExceptionHandler on the backend — so `detail` is preferred, falling
 * back to `title`, then a generic message.
 */
export function extractErrorMessage(error: unknown): string {
  if (error instanceof AxiosError) {
    const body = error.response?.data as ProblemDetailBody | undefined;
    if (body?.fieldErrors && Object.keys(body.fieldErrors).length > 0) {
      const messages = Object.values(body.fieldErrors).join(". ");
      return body.detail ? `${body.detail}: ${messages}` : messages;
    }
    if (body?.detail) return body.detail;
    if (body?.title) return body.title;
    if (error.message) return error.message;
  }
  if (error instanceof Error) {
    return error.message;
  }
  return "Something went wrong. Please try again.";
}

/** Extracts per-field validation errors (e.g. `{ email: "..." }`) when present. */
export function extractFieldErrors(error: unknown): Record<string, string> | null {
  if (error instanceof AxiosError) {
    const body = error.response?.data as ProblemDetailBody | undefined;
    return body?.fieldErrors ?? null;
  }
  return null;
}
