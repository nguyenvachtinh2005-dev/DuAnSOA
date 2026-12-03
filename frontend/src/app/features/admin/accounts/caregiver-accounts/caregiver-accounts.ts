import { Component, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import {
  AccountOverviewItem,
  AccountProfile,
  AccountStatus,
  CaregiverCertificate,
  CaregiverProfileDetail,
  Gender,
  UpdateAccountProfilePayload,
  UpdateCaregiverProfilePayload,
  VerificationStatus,
} from '../../../../core/models';
import { AccountsService } from '../../../../core/services/accounts.service/accounts.service';
import { UserAddresses } from '../user-addresses/user-addresses';
import { ConfirmDialog, ConfirmDialogConfig } from '../../../../shared';

type CertificateWithExpiry = CaregiverCertificate & {
  expires_at?: string | null;
  expired_at?: string | null;
  expiry_date?: string | null;
};

@Component({
  selector: 'app-caregiver-accounts',
  standalone: true,
  imports: [CommonModule, FormsModule, UserAddresses, ConfirmDialog],
  templateUrl: './caregiver-accounts.html',
  styleUrl: './caregiver-accounts.scss',
})
export class CaregiverAccounts {
  private readonly accountsService = inject(AccountsService);

  readonly caregiver = input<AccountOverviewItem | null>(null);
  readonly closed = output<void>();
  readonly accountUpdated = output<AccountOverviewItem>();
  readonly accountRemoved = output<number>();
  readonly pendingChanged = output<{ caregiverId: number; hasPending: boolean }>();

  readonly userProfile = signal<AccountProfile | null>(null);
  readonly profileDetail = signal<CaregiverProfileDetail | null>(null);
  readonly documents = signal<CaregiverCertificate[]>([]);
  readonly loadingDetail = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly editFullName = signal('');
  readonly editPhone = signal('');
  readonly editDateOfBirth = signal('');
  readonly editGender = signal<Gender | ''>('');
  readonly editAvatarUrl = signal('');

  readonly editIntroduction = signal('');
  readonly editQualification = signal('');
  readonly editLicenseNumber = signal('');
  readonly editExperienceYears = signal(0);
  readonly editVerificationStatus = signal<VerificationStatus>('PENDING');
  readonly editRejectionReason = signal('');

  readonly confirmConfig = signal<ConfirmDialogConfig | null>(null);
  private pendingConfirmAction: (() => void) | null = null;

  constructor() {
    effect(() => {
      const current = this.caregiver();
      this.errorMessage.set(null);
      this.userProfile.set(null);
      this.profileDetail.set(null);
      this.confirmConfig.set(null);
      this.pendingConfirmAction = null;

      if (!current) {
        this.documents.set([]);
        return;
      }

      this.patchBasicForm(current);

      this.editIntroduction.set('');
      this.editQualification.set(current.qualification ?? '');
      this.editLicenseNumber.set(current.license_number ?? '');
      this.editExperienceYears.set(current.experience_years ?? 0);
      this.editVerificationStatus.set(current.verification_status ?? 'PENDING');
      this.editRejectionReason.set('');

      this.loadingDetail.set(true);

      this.accountsService
        .getUserProfileById(current.id)
        .pipe(catchError(() => of(null)))
        .subscribe((profile) => {
          if (!profile) return;
          this.userProfile.set(profile);
          this.patchBasicForm({
            ...current,
            full_name: profile.full_name ?? current.full_name,
            phone: profile.phone ?? current.phone,
            date_of_birth: profile.date_of_birth ?? current.date_of_birth,
            gender: profile.gender ?? current.gender,
            avatar_url: profile.avatar_url ?? current.avatar_url,
          });
        });

      this.accountsService
        .getCaregiverProfile(current.id)
        .pipe(catchError(() => of(null)))
        .subscribe((detail) => {
          if (detail) {
            this.profileDetail.set(detail);
            this.editIntroduction.set(detail.introduction ?? '');
            this.editQualification.set(detail.qualification ?? current.qualification ?? '');
            this.editLicenseNumber.set(detail.license_number ?? current.license_number ?? '');
            this.editExperienceYears.set(detail.experience_years ?? current.experience_years ?? 0);
            this.editVerificationStatus.set(
              detail.verification_status ?? current.verification_status ?? 'PENDING'
            );
            this.editRejectionReason.set(detail.rejection_reason ?? '');
          }

          if (!detail?.id) {
            this.documents.set([]);
            this.loadingDetail.set(false);
            this.pendingChanged.emit({
              caregiverId: current.id,
              hasPending: false,
            });
            return;
          }

          this.accountsService.getCaregiverDocuments(detail.id).subscribe({
            next: (docs) => {
              this.documents.set(docs);
              this.loadingDetail.set(false);
              this.pendingChanged.emit({
                caregiverId: current.id,
                hasPending: docs.some((d) => this.isPendingReviewDoc(d)),
              });
            },
            error: (err: unknown) => {
              this.documents.set([]);
              this.loadingDetail.set(false);
              this.errorMessage.set(
                err instanceof Error ? err.message : 'Không thể tải danh sách giấy tờ nhân viên.'
              );
            },
          });
        });
    });
  }

  private patchBasicForm(
    source: Pick<
      AccountOverviewItem,
      'full_name' | 'phone' | 'date_of_birth' | 'gender' | 'avatar_url'
    >
  ): void {
    this.editFullName.set(source.full_name ?? '');
    this.editPhone.set(source.phone ?? '');
    this.editDateOfBirth.set(source.date_of_birth ? source.date_of_birth.slice(0, 10) : '');
    this.editGender.set(source.gender ?? '');
    this.editAvatarUrl.set(source.avatar_url ?? '');
  }

  private openConfirm(config: ConfirmDialogConfig, action: () => void): void {
    this.pendingConfirmAction = action;
    this.confirmConfig.set(config);
  }

  onConfirmDialog(): void {
    const action = this.pendingConfirmAction;
    this.confirmConfig.set(null);
    this.pendingConfirmAction = null;
    action?.();
  }

  onCancelDialog(): void {
    this.confirmConfig.set(null);
    this.pendingConfirmAction = null;
  }

  close(): void {
    this.errorMessage.set(null);
    this.confirmConfig.set(null);
    this.pendingConfirmAction = null;
    this.closed.emit();
  }

  saveProfile(item: AccountOverviewItem): void {
    this.errorMessage.set(null);

    const userId = this.userProfile()?.user_id ?? this.profileDetail()?.user_id ?? item.id;
    const caregiverId = this.profileDetail()?.id ?? item.id;

    const userPayload: UpdateAccountProfilePayload = {
      full_name: this.editFullName().trim(),
      phone: this.editPhone().trim() || null,
      date_of_birth: this.editDateOfBirth().trim() || null,
      gender: this.editGender() || null,
      avatar_url: this.editAvatarUrl().trim() || null,
    };

    const caregiverPayload: UpdateCaregiverProfilePayload = {
      introduction: this.editIntroduction().trim() || null,
      qualification: this.editQualification().trim() || null,
      license_number: this.editLicenseNumber().trim() || null,
      experience_years: Math.max(0, Number(this.editExperienceYears()) || 0),
      verification_status: this.editVerificationStatus(),
      rejection_reason: this.editRejectionReason().trim() || null,
    };

    forkJoin({
      updatedUser: this.accountsService
        .updateUserProfile(userId, userPayload)
        .pipe(catchError(() => of(null))),
      updatedCaregiver: this.accountsService.updateCaregiverProfile(caregiverId, caregiverPayload),
    }).subscribe({
      next: ({ updatedUser, updatedCaregiver }) => {
        if (updatedUser) {
          this.userProfile.set(updatedUser);
        }
        if (updatedCaregiver) {
          this.profileDetail.set(updatedCaregiver);
        }

        const merged: AccountOverviewItem = {
          ...item,
          ...userPayload,
          full_name: updatedUser?.full_name ?? userPayload.full_name ?? item.full_name,
          phone: updatedUser?.phone !== undefined ? updatedUser.phone : (userPayload.phone ?? null),
          date_of_birth:
            updatedUser?.date_of_birth !== undefined
              ? updatedUser.date_of_birth
              : (userPayload.date_of_birth ?? null),
          gender: updatedUser?.gender !== undefined ? updatedUser.gender : (userPayload.gender ?? null),
          avatar_url:
            updatedUser?.avatar_url !== undefined
              ? updatedUser.avatar_url
              : (userPayload.avatar_url ?? null),
          id: item.id,
          email: item.email,
          qualification: updatedCaregiver?.qualification ?? caregiverPayload.qualification ?? null,
          license_number:
            updatedCaregiver?.license_number ?? caregiverPayload.license_number ?? null,
          experience_years:
            updatedCaregiver?.experience_years ?? caregiverPayload.experience_years ?? 0,
          verification_status:
            updatedCaregiver?.verification_status ?? caregiverPayload.verification_status ?? null,
        };

        this.accountUpdated.emit(merged);
      },
      error: (err: unknown) => {
        this.errorMessage.set(
          err instanceof Error ? err.message : 'Cập nhật hồ sơ nhân viên chăm sóc thất bại.'
        );
      },
    });
  }

  changeStatus(item: AccountOverviewItem, nextStatus: AccountStatus): void {
    this.errorMessage.set(null);

    const runUpdate = () => {
      this.accountsService.updateAccountStatus(item.id, nextStatus).subscribe({
        next: (res) => {
          this.accountUpdated.emit({ ...item, account_status: res.account_status });
        },
        error: (err: unknown) => {
          this.errorMessage.set(
            err instanceof Error ? err.message : 'Cập nhật trạng thái tài khoản thất bại.'
          );
        },
      });
    };

    if (nextStatus === 'LOCKED') {
      this.openConfirm(
        {
          title: 'Xác nhận khoá tài khoản',
          message: `Xác nhận khoá tài khoản "${item.full_name}"?`,
          confirmText: 'Khoá tài khoản',
          cancelText: 'Huỷ',
          variant: 'danger',
        },
        runUpdate
      );
      return;
    }

    runUpdate();
  }

  cancelAccount(item: AccountOverviewItem): void {
    this.errorMessage.set(null);

    this.openConfirm(
      {
        title: 'Xác nhận huỷ tài khoản',
        message: `Xác nhận huỷ tài khoản "${item.full_name}"?`,
        confirmText: 'Huỷ tài khoản',
        cancelText: 'Quay lại',
        variant: 'danger',
      },
      () => {
        this.accountsService.deleteAccount(item.id).subscribe({
          next: () => {
            this.accountRemoved.emit(item.id);
          },
          error: (err: unknown) => {
            this.errorMessage.set(
              err instanceof Error ? err.message : 'Huỷ tài khoản thất bại.'
            );
          },
        });
      }
    );
  }

  approveDoc(item: AccountOverviewItem, doc: CaregiverCertificate): void {
    if (doc.verification_status !== 'PENDING') {
      return;
    }
    this.errorMessage.set(null);

    this.openConfirm(
      {
        title: 'Xác nhận duyệt chứng chỉ',
        message: `Xác nhận duyệt chứng chỉ "${doc.document_name}" của ${item.full_name}?`,
        confirmText: 'Duyệt',
        cancelText: 'Huỷ',
        variant: 'primary',
      },
      () => {
        const caregiverId = this.profileDetail()?.id ?? doc.caregiver_id ?? item.id;
        this.accountsService
          .updateDocumentVerificationStatus(caregiverId, doc.id, 'APPROVED', null)
          .subscribe({
            next: (res) => {
              const nextDocs = this.documents().map((d) =>
                d.id === doc.id
                  ? { ...d, verification_status: res.verification_status, rejection_reason: null }
                  : d
              );
              this.documents.set(nextDocs);
              this.pendingChanged.emit({
                caregiverId: item.id,
                hasPending: nextDocs.some((d) => this.isPendingReviewDoc(d)),
              });
            },
            error: (err: unknown) => {
              this.errorMessage.set(
                err instanceof Error ? err.message : 'Duyệt giấy tờ thất bại.'
              );
            },
          });
      }
    );
  }

  rejectDoc(item: AccountOverviewItem, doc: CaregiverCertificate): void {
    if (doc.verification_status !== 'PENDING') {
      return;
    }
    this.errorMessage.set(null);

    const reason = window.prompt(
      `Nhập lý do từ chối chứng chỉ "${doc.document_name}" của ${item.full_name}:`,
      doc.rejection_reason ?? ''
    );
    if (reason === null) {
      return;
    }

    const trimmedReason = reason.trim() || 'Không đạt yêu cầu xác minh';
    const caregiverId = this.profileDetail()?.id ?? doc.caregiver_id ?? item.id;

    this.accountsService
      .updateDocumentVerificationStatus(caregiverId, doc.id, 'REJECTED', trimmedReason)
      .subscribe({
        next: (res) => {
          const nextDocs = this.documents().map((d) =>
            d.id === doc.id
              ? {
                  ...d,
                  verification_status: res.verification_status,
                  rejection_reason: trimmedReason,
                }
              : d
          );
          this.documents.set(nextDocs);
          this.pendingChanged.emit({
            caregiverId: item.id,
            hasPending: nextDocs.some((d) => this.isPendingReviewDoc(d)),
          });
        },
        error: (err: unknown) => {
          this.errorMessage.set(
            err instanceof Error ? err.message : 'Từ chối giấy tờ thất bại.'
          );
        },
      });
  }

  private isPendingReviewDoc(doc: CertificateWithExpiry): boolean {
    if (doc.verification_status !== 'PENDING') {
      return false;
    }

    const rawExpiry = doc.expires_at ?? doc.expired_at ?? doc.expiry_date ?? null;
    if (rawExpiry) {
      const expiryTime = Date.parse(rawExpiry);
      if (!Number.isNaN(expiryTime) && expiryTime < Date.now()) {
        return false;
      }
    }

    return true;
  }
}