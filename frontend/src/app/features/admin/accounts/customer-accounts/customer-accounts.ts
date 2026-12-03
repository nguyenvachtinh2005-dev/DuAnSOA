import { Component, effect, inject, input, output, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { catchError, of } from 'rxjs';
import {
  AccountOverviewItem,
  AccountProfile,
  AccountStatus,
  CareRecipientItem,
  Gender,
  UpdateAccountProfilePayload,
} from '../../../../core/models';
import { AccountsService } from '../../../../core/services/accounts.service/accounts.service';
import { CareRecipients } from '../care-recipients/care-recipients';
import { UserAddresses } from '../user-addresses/user-addresses';
import { ConfirmDialog, ConfirmDialogConfig } from '../../../../shared';

@Component({
  selector: 'app-customer-accounts',
  standalone: true,
  imports: [CommonModule, FormsModule, CareRecipients, UserAddresses, ConfirmDialog],
  templateUrl: './customer-accounts.html',
  styleUrl: './customer-accounts.scss',
})
export class CustomerAccounts {
  private readonly accountsService = inject(AccountsService);

  readonly customer = input<AccountOverviewItem | null>(null);
  readonly closed = output<void>();
  readonly accountUpdated = output<AccountOverviewItem>();
  readonly accountRemoved = output<number>();

  readonly profileDetail = signal<AccountProfile | null>(null);
  readonly editFullName = signal('');
  readonly editPhone = signal('');
  readonly editDateOfBirth = signal('');
  readonly editGender = signal<Gender | ''>('');
  readonly editAvatarUrl = signal('');

  readonly recipients = signal<CareRecipientItem[]>([]);
  readonly loadingRecipients = signal(false);
  readonly errorMessage = signal<string | null>(null);

  readonly confirmConfig = signal<ConfirmDialogConfig | null>(null);
  private pendingConfirmAction: (() => void) | null = null;

  constructor() {
    effect(() => {
      const current = this.customer();
      this.errorMessage.set(null);
      this.profileDetail.set(null);
      this.confirmConfig.set(null);
      this.pendingConfirmAction = null;

      if (!current) {
        this.recipients.set([]);
        return;
      }

      this.patchProfileForm(current);

      this.accountsService
        .getUserProfileById(current.id)
        .pipe(catchError(() => of(null)))
        .subscribe((profile) => {
          if (!profile) return;
          this.profileDetail.set(profile);
          this.patchProfileForm({
            ...current,
            full_name: profile.full_name ?? current.full_name,
            phone: profile.phone ?? current.phone,
            date_of_birth: profile.date_of_birth ?? current.date_of_birth,
            gender: profile.gender ?? current.gender,
            avatar_url: profile.avatar_url ?? current.avatar_url,
          });
        });

      this.loadingRecipients.set(true);
      this.accountsService.getCustomerRecipients(current.id).subscribe({
        next: (list) => {
          this.recipients.set(list);
          this.loadingRecipients.set(false);
        },
        error: (err: unknown) => {
          this.recipients.set([]);
          this.loadingRecipients.set(false);
          this.errorMessage.set(
            err instanceof Error ? err.message : 'Không thể tải danh sách người được chăm sóc.'
          );
        },
      });
    });
  }

  private patchProfileForm(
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

    const userId = this.profileDetail()?.user_id ?? item.id;
    const payload: UpdateAccountProfilePayload = {
      full_name: this.editFullName().trim(),
      phone: this.editPhone().trim() || null,
      date_of_birth: this.editDateOfBirth().trim() || null,
      gender: this.editGender() || null,
      avatar_url: this.editAvatarUrl().trim() || null,
    };

    this.accountsService.updateUserProfile(userId, payload).subscribe({
      next: (saved: AccountProfile) => {
        if (saved) {
          this.profileDetail.set(saved);
        }
        const merged: AccountOverviewItem = {
          ...item,
          ...payload,
          full_name: saved?.full_name ?? payload.full_name ?? item.full_name,
          phone: saved?.phone !== undefined ? saved.phone : (payload.phone ?? null),
          date_of_birth:
            saved?.date_of_birth !== undefined
              ? saved.date_of_birth
              : (payload.date_of_birth ?? null),
          gender: saved?.gender !== undefined ? saved.gender : (payload.gender ?? null),
          avatar_url:
            saved?.avatar_url !== undefined ? saved.avatar_url : (payload.avatar_url ?? null),
          id: item.id,
          email: item.email,
        };
        this.accountUpdated.emit(merged);
      },
      error: (err: unknown) => {
        this.errorMessage.set(
          err instanceof Error ? err.message : 'Cập nhật hồ sơ khách hàng thất bại.'
        );
      },
    });
  }

  toggleLock(item: AccountOverviewItem): void {
    this.errorMessage.set(null);
    const nextStatus: AccountStatus = item.account_status === 'LOCKED' ? 'ACTIVE' : 'LOCKED';

    const executeStatusChange = () => {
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
          message: `Bạn có chắc muốn khoá tài khoản "${item.full_name}" không?`,
          confirmText: 'Khoá tài khoản',
          cancelText: 'Huỷ',
          variant: 'danger',
        },
        executeStatusChange
      );
      return;
    }

    executeStatusChange();
  }

  onRecipientUpdated(updated: CareRecipientItem): void {
    this.errorMessage.set(null);

    const currentCustomer = this.customer();
    const targetCustomerId = updated.customer_id || currentCustomer?.id;
    if (!targetCustomerId) return;

    const { id: _ignoredId, customer_id: _ignoredCustomerId, ...payload } = updated;
    this.accountsService
      .updateCustomerRecipient(targetCustomerId, updated.id, payload)
      .subscribe({
        next: (saved) => {
          this.recipients.update((list) =>
            list.map((r) => (r.id === saved.id ? saved : r))
          );
        },
        error: (err: unknown) => {
          this.errorMessage.set(
            err instanceof Error ? err.message : 'Cập nhật người được chăm sóc thất bại.'
          );
        },
      });
  }

  onRecipientDeleted(recipientId: number): void {
    this.errorMessage.set(null);

    const currentCustomer = this.customer();
    const targetCustomerId = currentCustomer?.id;
    if (!targetCustomerId) return;

    this.accountsService.deleteCustomerRecipient(targetCustomerId, recipientId).subscribe({
      next: () => {
        this.recipients.update((list) => list.filter((r) => r.id !== recipientId));
      },
      error: (err: unknown) => {
        this.errorMessage.set(
          err instanceof Error ? err.message : 'Xoá người được chăm sóc thất bại.'
        );
      },
    });
  }

  onRecipientAdded(created: CareRecipientItem): void {
    this.errorMessage.set(null);

    const currentCustomer = this.customer();
    const targetCustomerId = created.customer_id || currentCustomer?.id;
    if (!targetCustomerId) return;

    const { id: _ignoredId, ...payload } = created;
    this.accountsService.addCustomerRecipient(targetCustomerId, payload).subscribe({
      next: (saved) => {
        this.recipients.update((list) => [...list, saved]);
      },
      error: (err: unknown) => {
        this.errorMessage.set(
          err instanceof Error ? err.message : 'Thêm người được chăm sóc thất bại.'
        );
      },
    });
  }

  deleteLocked(item: AccountOverviewItem): void {
    if (item.account_status !== 'LOCKED') return;
    this.errorMessage.set(null);

    this.openConfirm(
      {
        title: 'Xác nhận xoá tài khoản',
        message: `Xác nhận xoá tài khoản đang bị khoá "${item.full_name}"?`,
        confirmText: 'Xoá tài khoản',
        cancelText: 'Huỷ',
        variant: 'danger',
      },
      () => {
        this.accountsService.deleteAccount(item.id).subscribe({
          next: () => {
            this.accountRemoved.emit(item.id);
          },
          error: (err: unknown) => {
            this.errorMessage.set(
              err instanceof Error ? err.message : 'Xoá tài khoản thất bại.'
            );
          },
        });
      }
    );
  }
}