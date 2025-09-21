import { CountryISO } from 'ngx-intl-tel-input';

export interface IContact {
  id: number;
  conid?: number | null;
  connom?: string | null;
  conprenom?: string | null;
  contelephone?: string | PhoneInput | null;
  statuttraitement?: number | null;
  groupe?: any; // ou IGroupe
  groupes?: any[] | null;
  user_login?: string | null;
  customFields?: string | null;
}
export interface PhoneInput {
  number: string;
  nationalNumber: string;
  internationalNumber: string;
  e164Number: string;
  dialCode: string;
  countryCode: CountryISO | null;
}
export interface ProgressStatus {
  total: number;
  inserted: number;
  percentage: number;
  insertionRate: number;
  estimatedTimeRemaining: number;
  completed: boolean;
}

export interface CustomFieldPayload {
  apiName: string;
  label: string;
  maxLength: number;
}

export interface ImportHistory {
  id: number;
  userLogin: string;
  bulkId: string;
  importDate: string;
  totalLines: number;
  insertedCount: number;
  rejectedCount: number;
  duplicateCount: number;
  status: string;
}

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

export type NewContact = Omit<IContact, 'id'> & { id: null };
