import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Observable, throwError } from 'rxjs';
import { map } from 'rxjs/operators';
import {
  AccountListFilter,
  AccountProfile,
  AccountStatus,
  AccountStatusUpdateResult,
  ApiResponse,
  AuthAccountSummary,
  CareRecipientItem,
  CaregiverCertificate,
  CaregiverProfileDetail,
  CreateCareRecipientPayload,
  DocumentVerificationUpdatePayload,
  DocumentVerificationUpdateResult,
  UpdateAccountProfilePayload,
  UpdateCareRecipientPayload,
  UpdateCaregiverProfilePayload,
  UserAddressItem,
  VerificationStatus,
} from '../../models';
import { assertAdminToken, getAccessToken } from '../admin-access.util';

export interface UserNameByIdResult {
  user_id: number;
  full_name: string | null;
}

@Injectable({ providedIn: 'root' })
export class AccountsService {
  private readonly http = inject(HttpClient);

  private readonly gatewayUrl = 'http://localhost:3000/api';
  private readonly authAdminUrl = `${this.gatewayUrl}/auth/admin/accounts`;
  private readonly accountUrl = `${this.gatewayUrl}/accounts`;
  private readonly caregiverAdminUrl = `${this.gatewayUrl}/caregivers/admin`;

  private withAdminAuth(): { ok: true; headers: HttpHeaders } | { ok: false; error: Error } {
    try {
      assertAdminToken();
      const token = getAccessToken()!;
      return {
        ok: true,
        headers: new HttpHeaders({ Authorization: `Bearer ${token}` }),
      };
    } catch (err) {
      return {
        ok: false,
        error: err instanceof Error ? err : new Error('Không đủ quyền ADMIN.'),
      };
    }
  }

  private unwrap<T>(res: ApiResponse<T> | T): T {
    if (res && typeof res === 'object' && 'data' in res) {
      return (res as ApiResponse<T>).data;
    }
    return res as T;
  }

  getAccountsByRole(filter: AccountListFilter): Observable<AuthAccountSummary[]> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    let params = new HttpParams().set('role', filter.role);
    if (filter.status && filter.status !== 'ALL') {
      params = params.set('status', filter.status);
    }

    return this.http
      .get<ApiResponse<AuthAccountSummary[]> | AuthAccountSummary[]>(this.authAdminUrl, {
        params,
        headers: auth.headers,
      })
      .pipe(map((res) => this.unwrap(res) ?? []));
  }

  getUserNameById(userId: number): Observable<string | null> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    return this.http
      .get<ApiResponse<UserNameByIdResult> | UserNameByIdResult>(
        `${this.accountUrl}/users/${userId}/name`,
        { headers: auth.headers }
      )
      .pipe(map((res) => this.unwrap(res)?.full_name ?? null));
  }

  getUserProfileById(userId: number): Observable<AccountProfile> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    const params = new HttpParams().set('userId', String(userId));

    return this.http
      .get<ApiResponse<AccountProfile> | AccountProfile>(`${this.accountUrl}/profile`, {
        params,
        headers: auth.headers,
      })
      .pipe(map((res) => this.unwrap(res)));
  }

  updateAccountStatus(
    accountId: number,
    accountStatus: AccountStatus
  ): Observable<AccountStatusUpdateResult> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    return this.http
      .patch<ApiResponse<AccountStatusUpdateResult> | AccountStatusUpdateResult>(
        `${this.authAdminUrl}/${accountId}/status`,
        { account_status: accountStatus },
        { headers: auth.headers }
      )
      .pipe(map((res) => this.unwrap(res)));
  }

  deleteAccount(accountId: number): Observable<void> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    return this.http
      .delete<ApiResponse<void> | void>(`${this.authAdminUrl}/${accountId}`, {
        headers: auth.headers,
      })
      .pipe(map(() => void 0));
  }

  updateUserProfile(
    userId: number,
    payload: UpdateAccountProfilePayload
  ): Observable<AccountProfile> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    const params = new HttpParams().set('userId', String(userId));

    return this.http
      .put<ApiResponse<AccountProfile> | AccountProfile>(`${this.accountUrl}/profile`, payload, {
        params,
        headers: auth.headers,
      })
      .pipe(map((res) => this.unwrap(res)));
  }

  getCustomerRecipients(customerId: number): Observable<CareRecipientItem[]> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    const params = new HttpParams().set('customerId', String(customerId));

    return this.http
      .get<ApiResponse<CareRecipientItem[]> | CareRecipientItem[]>(
        `${this.accountUrl}/recipients`,
        { params, headers: auth.headers }
      )
      .pipe(map((res) => this.unwrap(res) ?? []));
  }

  addCustomerRecipient(
    customerId: number,
    payload: CreateCareRecipientPayload
  ): Observable<CareRecipientItem> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    const params = new HttpParams().set('customerId', String(customerId));
    const body: CreateCareRecipientPayload = {
      ...payload,
      customer_id: customerId,
    };

    return this.http
      .post<ApiResponse<CareRecipientItem> | CareRecipientItem>(
        `${this.accountUrl}/recipients`,
        body,
        { params, headers: auth.headers }
      )
      .pipe(map((res) => this.unwrap(res)));
  }

  updateCustomerRecipient(
    customerId: number,
    recipientId: number,
    payload: UpdateCareRecipientPayload
  ): Observable<CareRecipientItem> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    const params = new HttpParams().set('customerId', String(customerId));

    return this.http
      .put<ApiResponse<CareRecipientItem> | CareRecipientItem>(
        `${this.accountUrl}/recipients/${recipientId}`,
        payload,
        { params, headers: auth.headers }
      )
      .pipe(map((res) => this.unwrap(res)));
  }

  deleteCustomerRecipient(customerId: number, recipientId: number): Observable<void> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    const params = new HttpParams().set('customerId', String(customerId));

    return this.http
      .delete<ApiResponse<void> | void>(`${this.accountUrl}/recipients/${recipientId}`, {
        params,
        headers: auth.headers,
      })
      .pipe(map(() => void 0));
  }

  getUserAddresses(userId: number): Observable<UserAddressItem[]> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    const params = new HttpParams().set('userId', String(userId));

    return this.http
      .get<ApiResponse<UserAddressItem[]> | UserAddressItem[]>(`${this.accountUrl}/addresses`, {
        params,
        headers: auth.headers,
      })
      .pipe(map((res) => this.unwrap(res) ?? []));
  }

  updateUserAddress(
    userId: number,
    addressId: number,
    payload: Partial<UserAddressItem>,
    role?: string
  ): Observable<UserAddressItem> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    let params = new HttpParams().set('userId', String(userId));
    if (role) {
      params = params.set('role', role);
    }

    return this.http
      .put<ApiResponse<UserAddressItem> | UserAddressItem>(
        `${this.accountUrl}/addresses/${addressId}`,
        payload,
        { params, headers: auth.headers }
      )
      .pipe(map((res) => this.unwrap(res)));
  }

  addUserAddress(
    userId: number,
    payload: Partial<UserAddressItem>,
    role?: string
  ): Observable<UserAddressItem> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    let params = new HttpParams().set('userId', String(userId));
    if (role) {
      params = params.set('role', role);
    }

    const body = role ? { ...payload, role } : payload;

    return this.http
      .post<ApiResponse<UserAddressItem> | UserAddressItem>(
        `${this.accountUrl}/addresses`,
        body,
        { params, headers: auth.headers }
      )
      .pipe(map((res) => this.unwrap(res)));
  }

  deleteUserAddress(userId: number, addressId: number): Observable<void> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    const params = new HttpParams().set('userId', String(userId));

    return this.http
      .delete<ApiResponse<void> | void>(`${this.accountUrl}/addresses/${addressId}`, {
        params,
        headers: auth.headers,
      })
      .pipe(map(() => void 0));
  }

  getCaregiverProfile(userId: number): Observable<CaregiverProfileDetail | null> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    return this.http
      .get<ApiResponse<CaregiverProfileDetail[]> | CaregiverProfileDetail[]>(
        `${this.gatewayUrl}/caregivers/profiles`,
        { headers: auth.headers }
      )
      .pipe(
        map((res) => {
          const list = this.unwrap(res) ?? [];
          return list.find((p) => Number(p.user_id) === Number(userId)) ?? null;
        })
      );
  }

  updateCaregiverProfile(
    caregiverId: number,
    payload: UpdateCaregiverProfilePayload
  ): Observable<CaregiverProfileDetail> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    return this.http
      .put<ApiResponse<CaregiverProfileDetail> | CaregiverProfileDetail>(
        `${this.gatewayUrl}/caregivers/profiles/${caregiverId}`,
        payload,
        { headers: auth.headers }
      )
      .pipe(map((res) => this.unwrap(res)));
  }

  getCaregiverDocuments(caregiverId: number): Observable<CaregiverCertificate[]> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    return this.http
      .get<ApiResponse<CaregiverCertificate[]> | CaregiverCertificate[]>(
        `${this.gatewayUrl}/caregivers/profiles/${caregiverId}/documents`,
        { headers: auth.headers }
      )
      .pipe(map((res) => this.unwrap(res) ?? []));
  }

  updateDocumentVerificationStatus(
    _caregiverId: number,
    documentId: number,
    verificationStatus: VerificationStatus,
    rejectionReason?: string | null
  ): Observable<DocumentVerificationUpdateResult> {
    const auth = this.withAdminAuth();
    if (!auth.ok) return throwError(() => auth.error);

    const payload: DocumentVerificationUpdatePayload = {
      verification_status: verificationStatus,
      rejection_reason: rejectionReason ?? null,
    };

    return this.http
      .patch<ApiResponse<DocumentVerificationUpdateResult> | DocumentVerificationUpdateResult>(
        `${this.gatewayUrl}/caregivers/documents/${documentId}/verify`,
        payload,
        { headers: auth.headers }
      )
      .pipe(map((res) => this.unwrap(res)));
  }
}