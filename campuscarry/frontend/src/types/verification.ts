import type { VerificationStatus } from "./user";

export interface StudentVerification {
  id: string;
  campusName: string;
  studentIdDocumentUrl: string;
  verificationStatus: VerificationStatus;
  rejectionReason: string | null;
  submittedAt: string;
  verifiedAt: string | null;
}
