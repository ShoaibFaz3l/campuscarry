export interface GenerateOtpResult {
  otpId: string;
  otpCode: string;
  expiresAt: string;
  maxAttempts: number;
}
