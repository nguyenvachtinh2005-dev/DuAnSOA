import { Gender } from './account.model';
import { AccountStatus, UserRole } from './auth.model';

export type AccountRole = 'CUSTOMER' | 'CAREGIVER';
export type VerificationStatus = 'PENDING' | 'APPROVED' | 'REJECTED';

export interface AccountOverviewItem {
  id: number;
  email: string;
  role: UserRole;
  account_status: AccountStatus;
  email_verified: boolean;
  last_login_at: string | null;
  created_at: string;
  full_name: string;
  phone: string | null;
  date_of_birth?: string | null;
  gender?: Gender | null;
  avatar_url?: string | null;
  recipients_count?: number;
  qualification?: string | null;
  experience_years?: number | null;
  license_number?: string | null;
  verification_status?: VerificationStatus | null;
}

export interface AccountModeOption {
  role: AccountRole;
  label: string;
  shortLabel: string;
  description: string;
  badgeText: string;
}

export interface AccountListFilter {
  role: AccountRole;
  status?: AccountStatus | 'ALL';
}

export interface AccountQueryFilter extends AccountListFilter {
  search?: string;
}

export interface CustomerProfileUpdatePayload {
  full_name: string;
  email: string;
  phone: string | null;
}