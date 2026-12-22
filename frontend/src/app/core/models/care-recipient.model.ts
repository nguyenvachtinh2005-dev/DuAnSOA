import { Gender } from './account.model';

export interface CareRecipientItem {
  id: number;
  customer_id: number;
  full_name: string;
  relationship: string;
  date_of_birth: string | null;
  gender: Gender | null;
  medical_notes: string | null;
  emergency_contact_name: string | null;
  emergency_contact_phone: string | null;
}

export type CreateCareRecipientPayload = Omit<CareRecipientItem, 'id'>;

export type UpdateCareRecipientPayload = Partial<
  Omit<CareRecipientItem, 'id' | 'customer_id'>
>;