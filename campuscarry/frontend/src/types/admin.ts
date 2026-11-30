import type { AccountStatus } from "./user";

export interface AdminMetrics {
  totalUsers: number;
  activeRequests: number;
  completedTasksCount: number;
  completedVolume: number;
  openDisputes: number;
  pendingVerifications: number;
}

export interface AdminUserSummary {
  id: string;
  email: string;
  fullName: string;
  roles: string[];
  accountStatus: AccountStatus;
  active: boolean;
  trustScore: number;
  walletBalance: number;
  createdAt: string;
}
