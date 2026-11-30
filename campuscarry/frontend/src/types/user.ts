export type AccountStatus = "ACTIVE" | "PENDING_VERIFICATION" | "LOCKED" | "SUSPENDED";

export type VerificationStatus = "PENDING" | "VERIFIED" | "REJECTED" | "SUSPENDED";

export interface UserProfile {
  id: string;
  email: string;
  phone: string | null;
  fullName: string;
  campusId: string | null;
  studentIdNumber: string | null;
  avatarUrl: string | null;
  emailVerified: boolean;
  phoneVerified: boolean;
  accountStatus: AccountStatus;
  verificationStatus: VerificationStatus | null;
  roles: string[];
  trustScore: number;
  totalTasksCompleted: number;
  totalTasksCancelled: number;
  averageRating: number | null;
  walletBalance?: number;
  upiId?: string | null;
  bankAccountNumber?: string | null;
  bankIfsc?: string | null;
  accountHolderName?: string | null;
  autoPayoutEnabled?: boolean;
  memberSince: string;
}

export interface PublicProfile {
  id: string;
  fullName: string;
  avatarUrl: string | null;
  campusId: string | null;
  verificationStatus: VerificationStatus | null;
  trustScore: number;
  totalTasksCompleted: number;
  averageRating: number | null;
  memberSince: string;
}
